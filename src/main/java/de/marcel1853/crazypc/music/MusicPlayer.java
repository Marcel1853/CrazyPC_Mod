package de.marcel1853.crazypc.music;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.block.SpeakerBlockEntity;
import de.marcel1853.crazypc.block.SubwooferBlockEntity;
import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.Hardware;
import de.marcel1853.crazypc.computer.PartKind;
import de.marcel1853.crazypc.config.CrazyConfig;
import de.marcel1853.crazypc.enet.EnetNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jspecify.annotations.Nullable;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Musik eines Computers: spielt eine Datei über die angeschlossenen Boxen (Seite oder Kabel) und Subwoofer.
 * Wie viele, bestimmt die Soundkarte. Alles hier läuft auf dem Server-Thread; Lua kommt über {@code MusicApi}.
 */
public final class MusicPlayer {
    /** Belastung des Prozessors (Befehle pro Tick) und Puffer im RAM, solange Musik läuft. */
    private static final int STEPS_BASE = 100, STEPS_PER_BOX = 25, STEPS_SEND = 200, STEPS_TUNED = 50;
    private static final long RAM_BUFFER = 256 * 1024;
    /** Welche Box gehört gerade wem? So spielen nicht zwei Computer auf derselben Box. */
    private static final Map<GlobalPos, MusicPlayer> BUSY = new ConcurrentHashMap<>();

    /** Momentaufnahme für Lua. */
    public record State(boolean playing, boolean paused, String file, String title, double position, double length,
                        int speakers, int subwoofers, int broadcast, int tuned, boolean loading) {
    }

    private final Computer computer;
    private final Tone tone = new Tone();
    private final SoundGroup sound = new SoundGroup(tone);
    private final BoxMotion motion = new BoxMotion();
    private int subwoofers;
    private final Set<GlobalPos> claimed = new HashSet<>();
    private MusicFiles.@Nullable Track track;
    private PlayerMusic.@Nullable Song pending;   // Lied vom PC eines Spielers, noch unterwegs
    private String file = "";
    private long start, pausedAt;
    private boolean paused;
    /** Sendefrequenz (0 = aus; bleibt für das nächste Lied) und Empfangsfrequenz (0 = kein Empfang). */
    private volatile int broadcast, tuned;
    private volatile boolean onAir;
    private int tuneTicks;
    private volatile int boxes;   // spielende Boxen + Subwoofer; auch vom Lua-Thread gelesen

    public MusicPlayer(Computer computer) {
        this.computer = computer;
    }

    // ---------------- Verbrauch ----------------

    /** Boxen und Subwoofer, die gerade spielen (0 = still). */
    public int activeBoxes() {
        return boxes;
    }

    public int cpuSteps() {
        return (boxes == 0 ? 0 : STEPS_BASE + STEPS_PER_BOX * boxes) + (onAir ? STEPS_SEND : 0) + (tuned != 0 ? STEPS_TUNED : 0);
    }

    public long ramBytes() {
        return (boxes == 0 ? 0 : RAM_BUFFER) + (onAir ? RAM_BUFFER : 0);
    }

    // ---------------- Steuerung ----------------

    /** Startet das Lied; null = läuft, sonst eine Fehlermeldung. */
    public @Nullable String play(MusicFiles.Track t, String luaPath) {
        stop();
        if (card() == null) return tr("Keine Soundkarte eingebaut");
        track = t;
        file = luaPath;
        start = now();
        refresh();
        air();
        if (sound.spots().isEmpty() && !onAir) {
            stop();
            return tr("Keine freie Box angeschlossen");
        }
        return null;
    }

    /** Lied vom PC eines Spielers holen; sobald es da ist, spielt es. null = unterwegs, sonst eine Fehlermeldung. */
    public @Nullable String fetch(PlayerMusic.Song song, String luaPath) {
        stop();
        if (card() == null) return tr("Keine Soundkarte eingebaut");
        pending = song;
        file = luaPath;
        if (computer.host.getLevel() instanceof ServerLevel l) PlayerMusic.request(l.getServer(), song);
        return null;
    }

    private void awaitPending(PlayerMusic.Song song) {
        String path = file;
        MusicFiles.Track t = PlayerMusic.ready(song);
        if (t == null && !PlayerMusic.failed(song)) return;
        if (t == null) stop();
        if (t == null || play(t, path) != null) computer.queueEvent("music_end", path);
    }

    public void stop() {
        tuned = 0;
        pending = null;
        track = null;
        paused = false;
        file = "";
        silence();
    }

    public Tone tone() {
        return tone;
    }

    /** Nach dem Drehen an {@link #tone()}: an alle Hörer weitergeben. */
    public void toneChanged() {
        if (track != null && !paused) refresh();
    }

    /** Jemand hat an der Box pos (Ursprung) etwas verstellt: sofort übernehmen, wenn gerade Musik darüber läuft. */
    public static void boxChanged(ServerLevel level, BlockPos pos) {
        MusicPlayer m = BUSY.get(GlobalPos.of(level.dimension(), pos));
        if (m != null) m.toneChanged();
    }

    /** Beim Ausschalten: auch Sendefrequenz und Klangregler vergessen. */
    public void reset() {
        tone.reset();
        broadcast = 0;
        stop();
    }

    /** Alles, was hier läuft, auch senden (0 = nicht mehr); null = geht, sonst eine Fehlermeldung. */
    public @Nullable String broadcast(int frequency) {
        if (frequency != 0) {
            String err = radioError();
            if (err != null) return err;
            if (tuned != 0) stop();
        }
        broadcast = frequency;
        air();
        return null;
    }

    /** Eine Frequenz empfangen (0 = nicht mehr); null = geht, sonst eine Fehlermeldung. */
    public @Nullable String tune(int frequency) {
        if (frequency == 0) {
            if (tuned != 0) stop();
            return null;
        }
        String err = radioError();
        if (err != null) return err;
        stop();
        tuned = frequency;
        receive();
        return null;
    }

    private @Nullable String radioError() {
        if (card() == null) return tr("Keine Soundkarte eingebaut");
        return EnetNetwork.radiosOf(computer).isEmpty() ? tr("Kein Funkgerät mit Strom angeschlossen") : null;
    }

    private void air() {
        onAir = broadcast != 0 && tuned == 0 && track != null && !paused && MusicBroadcast.send(computer, this, broadcast, track, start);
        if (!onAir) MusicBroadcast.end(this);
    }

    /** Empfang: dasselbe Lied an derselben Stelle spielen wie die Sendung; meldet Wechsel als music_signal. */
    private void receive() {
        MusicBroadcast.Station s = card() == null ? null : MusicBroadcast.of(computer, tuned);
        if (s == null) {
            if (track == null) return;
            track = null;
            silence();
            computer.queueEvent("music_signal", (double) tuned, null);
            return;
        }
        if (track == null || start != s.start() || !track.key().equals(s.track().key())) {
            silence();
            track = s.track();
            start = s.start();
            computer.queueEvent("music_signal", (double) tuned, track.title());
        }
        refresh();
        sound.update();
    }

    public boolean pause() {
        if (track == null || paused || tuned != 0) return false;
        paused = true;
        pausedAt = now() - start;
        silence();
        return true;
    }

    public boolean resume() {
        if (track == null || !paused) return false;
        paused = false;
        start = now() - pausedAt;
        refresh();
        air();
        return true;
    }

    public State state() {
        if (pending != null) return new State(true, false, file, pending.title(), 0, 0, 0, 0, broadcast, tuned, true);
        if (track == null) return new State(false, false, "", "", 0, 0, 0, 0, broadcast, tuned, false);
        return new State(!paused, paused, file, track.title(), (paused ? pausedAt : now() - start) / 20.0,
                track.durationMs() / 1000.0, sound.spots().size(), subwoofers, broadcast, tuned, false);
    }

    /** Einmal pro Tick: jede Sekunde Boxen und Hörer prüfen, am Ende das Ereignis music_end. */
    public void tick() {
        if (tuned != 0) {
            if (++tuneTicks % 20 == 0) receive();
            return;
        }
        if (pending != null) {
            awaitPending(pending);
            return;
        }
        if (track == null || paused || (now() - start) % 20 != 0) return;
        if ((now() - start) * 50 > track.durationMs() || card() == null || !fileThere()) {
            String done = file;
            stop();
            computer.queueEvent("music_end", done);
            return;
        }
        refresh();
        air();
        sound.update();
    }

    // ---------------- Mikrofone ----------------

    /** Mikrofone, in die gerade jemand spricht: solange spielt die Musik leiser. */
    private final Set<Object> talking = new HashSet<>();
    private static final float QUIET = 0.5f;

    public void quieter(Object microphone, boolean yes) {
        boolean before = talking.isEmpty();
        if (yes) talking.add(microphone);
        else talking.remove(microphone);
        if (before != talking.isEmpty()) toneChanged();
    }

    public boolean isQuiet() {
        return !talking.isEmpty();
    }

    /** Angeschlossene Boxen für eine Durchsage, die nächsten zuerst und so viele, wie die Soundkarten schaffen. */
    public List<SpeakerBlockEntity> speakers() {
        return computer.attachedPeripherals().stream().filter(SpeakerBlockEntity.class::isInstance).map(SpeakerBlockEntity.class::cast)
                .filter(b -> !b.isRemoved()).distinct().sorted(Comparator.<BlockEntity>comparingDouble(b -> b.getBlockPos().distSqr(computer.host.getBlockPos()))
                        .thenComparing(BlockEntity::getBlockPos)).limit(computer.hardware().maxSpeakers()).toList();
    }

    // ---------------- Boxen ----------------

    private void silence() {
        sound.stop();
        motion.stop();
        subwoofers = 0;
        claimed.forEach(p -> BUSY.remove(p, this));
        claimed.clear();
        boxes = 0;
        onAir = false;
        MusicBroadcast.end(this);
    }

    /** Boxen und Subwoofer neu bestimmen. Subwoofer sind kein eigener Ton, sie heben den Bass im Lied an (der stärkste zählt). */
    private void refresh() {
        Hardware hw = computer.hardware();
        if (card() == null || track == null || !(computer.host.getLevel() instanceof ServerLevel level)) return;
        List<SpeakerBlockEntity> boxesNow = new ArrayList<>();
        List<SubwooferBlockEntity> subsNow = new ArrayList<>();
        List<BlockEntity> near = computer.attachedPeripherals().stream().filter(BlockEntity.class::isInstance).map(BlockEntity.class::cast)
                .filter(b -> !b.isRemoved() && free(level, b.getBlockPos())).distinct()
                .sorted(Comparator.<BlockEntity>comparingDouble(b -> b.getBlockPos().distSqr(computer.host.getBlockPos()))
                        .thenComparing(BlockEntity::getBlockPos)).toList();
        int stage = 0;
        for (BlockEntity b : near) {
            if (b instanceof SpeakerBlockEntity s && boxesNow.size() < hw.maxSpeakers()) boxesNow.add(s);
            else if (b instanceof SubwooferBlockEntity s && s.bass() > 0 && subsNow.size() < hw.maxSubwoofers()) {
                subsNow.add(s);
                stage = Math.max(stage, s.bass());
            }
        }
        // Subwoofer ohne Kabel spielen mit, wenn sie nah genug an einer Box stehen
        for (SubwooferBlockEntity s : SubwooferBlockEntity.near(level, boxesNow.stream().map(BlockEntity::getBlockPos).toList())) {
            if (subsNow.size() >= hw.maxSubwoofers() || s.bass() == 0 || subsNow.contains(s) || !free(level, s.getBlockPos())) continue;
            subsNow.add(s);
            stage = Math.max(stage, s.bass());
        }
        Set<GlobalPos> now = new HashSet<>();
        boxesNow.forEach(b -> now.add(GlobalPos.of(level.dimension(), b.getBlockPos())));
        subsNow.forEach(b -> now.add(GlobalPos.of(level.dimension(), b.getBlockPos())));
        claimed.stream().filter(p -> !now.contains(p)).forEach(p -> BUSY.remove(p, this));
        now.forEach(p -> BUSY.put(p, this));
        claimed.clear();
        claimed.addAll(now);
        subwoofers = subsNow.size();
        tone.sub = stage;
        List<SoundGroup.Out> outs = new ArrayList<>();
        List<BoxMotion.Cone> cones = new ArrayList<>();
        for (SpeakerBlockEntity s : boxesNow) {   // ein Verbund klingt als Ganzes, aus seiner Mitte
            List<BlockPos> all = s.members();
            Tone t = s.mix(tone);
            if (!talking.isEmpty()) t.volume = Math.round(t.volume * QUIET);
            outs.add(new SoundGroup.Out(all.get(all.size() / 2), CrazyConfig.hearing(s.kind().range(all.size())), t));
            all.forEach(p -> cones.add(new BoxMotion.Cone(p, t.volume)));
        }
        for (SubwooferBlockEntity s : subsNow) s.members().forEach(p -> cones.add(new BoxMotion.Cone(p, tone.volume * s.bass() / SubwooferBlockEntity.MAX_BASS)));
        sound.playOrTune(level, outs, track, start);
        if (!outs.isEmpty()) motion.update(level, cones, track, sound.song(), sound.heardMs());
        boxes = now.size();
    }

    private boolean free(ServerLevel level, BlockPos p) {
        MusicPlayer other = BUSY.get(GlobalPos.of(level.dimension(), p));
        return other == null || other == this;
    }

    private @Nullable PartKind card() {
        return computer.hardware() == null ? null : computer.hardware().sound();
    }

    /** Stick gezogen oder Datei gelöscht? Dann ist Schluss. */
    private boolean fileThere() {
        try {
            Path p = computer.fileSystem().realPath(file);
            return p != null && p.equals(track.path()) && java.nio.file.Files.exists(p);
        } catch (RuntimeException e) {
            return false;
        }
    }

    private long now() {
        return computer.host.getLevel() == null ? 0 : computer.host.getLevel().getGameTime();
    }

    /** Welt geschlossen, siehe {@link de.marcel1853.crazypc.core.WorldMemory}. */
    public static void forgetAll() {
        BUSY.clear();
    }
}
