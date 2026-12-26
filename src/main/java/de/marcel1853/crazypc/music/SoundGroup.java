package de.marcel1853.crazypc.music;

import de.marcel1853.crazypc.config.CrazyConfig;
import de.marcel1853.crazypc.network.RadioPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static de.marcel1853.crazypc.music.MusicRadioBlockEntity.HEAR;

/**
 * Ein Lied, das gleichzeitig an mehreren Stellen (Radio, Boxen) läuft; von welcher ein Spieler es hört, sagt {@link SoundMix}.
 * Zwei Wege: mit Simple Voice Chat als Sprachkanäle ({@link VoiceBridge}); wer den nicht hat, bekommt die Datei und spielt sie selbst ab.
 */
public final class SoundGroup {
    private @Nullable ServerLevel level;
    /** Eine Stelle, an der das Lied zu hören ist, mit eigener Hörweite und eigenem Klang. */
    public record Out(BlockPos pos, int range, Tone tone) {
    }

    private volatile List<Out> outs = List.of();
    private MusicFiles.@Nullable Track track;
    private long start, clock;
    /** voice: läuft gerade als Sprachkanal; voiceFailed: dieses Lied kann der Server nicht umrechnen; voiceWaiting: startet gleich. */
    private boolean voice, voiceFailed, voiceWaiting;
    /** Lied vom PC eines Spielers: nie als Datei an andere weitergeben. */
    private boolean voiceOnly;
    private Map<UUID, BlockPos> heard = new HashMap<>();
    /** Kennung des Lieds samt Beginn: Gruppen mit derselben spielen genau dasselbe. */
    private volatile String song = "";

    private final Tone tone;

    public SoundGroup(Tone tone) {
        this.tone = tone;
    }

    String song() {
        return song;
    }

    @Nullable ServerLevel level() {
        return level;
    }

    public List<BlockPos> spots() {
        return outs.stream().map(Out::pos).toList();
    }

    public List<Out> outs() {
        return outs;
    }

    /** Lied t (Beginn: Spielzeit start) an allen spots neu starten, ab der Stelle, an der es jetzt ist. */
    public void play(ServerLevel level, List<BlockPos> spots, MusicFiles.Track t, long start) {
        near = CrazyConfig.hearing(HEAR);
        playAt(level, spots.stream().map(p -> new Out(p, near, tone)).toList(), t, start);
    }

    /** Hörweite, mit der {@link #play} gestartet hat (0 = Boxen, die bestimmt der Computer). */
    private int near;
    /** Boxen in diesem Abstand zählen als eine Wand und spielen zusammen lauter. */
    private static final int WALL = 12;

    /**
     * Jeder hört das Lied nur von einer Stelle, viele Boxen wären so nicht lauter als eine. Darum bekommt jede Box je
     * Verdopplung ihrer Nachbarn 2 dB dazu (höchstens 6), und alle die Lautheit, die der Server vorgibt.
     */
    private static boolean loudness(List<Out> outs) {
        boolean changed = false;
        for (Out o : outs) {
            int n = 0;
            for (Out x : outs) if (n < 8 && x.pos().closerThan(o.pos(), WALL)) n++;
            int want = Math.min(Tone.MAX_BOOST, CrazyConfig.loudness() + 2 * (31 - Integer.numberOfLeadingZeros(Math.max(1, n))));
            changed |= o.tone().boost != want;
            o.tone().boost = want;
        }
        return changed;
    }

    /** Dasselbe Lied ist schon an denselben Stellen zu hören? Dann nur den Klang nachstellen, sonst neu starten. */
    void playOrTune(ServerLevel level, List<Out> now, MusicFiles.Track t, long start) {
        loudness(now);
        List<Out> old = outs;
        boolean same = track != null && now.size() == old.size();
        for (int i = 0; same && i < now.size(); i++) same = now.get(i).pos().equals(old.get(i).pos()) && now.get(i).range() == old.get(i).range();
        if (!same) {
            playAt(level, now, t, start);
            return;
        }
        for (int i = 0; i < now.size(); i++) {
            int want = now.get(i).tone().pack();
            if (old.get(i).tone().pack() == want) continue;
            old.get(i).tone().unpack(want);
            sendTone(old.get(i));
        }
    }

    private void playAt(ServerLevel level, List<Out> now, MusicFiles.Track t, long start) {
        stop();
        if (now.isEmpty()) return;
        this.level = level;
        loudness(now);
        outs = List.copyOf(now);
        this.track = t;
        this.start = start;
        clock = System.currentTimeMillis() - offsetMs();
        voiceOnly = PlayerMusic.isTemp(t.path());
        if (!voiceOnly) TrackServer.offer(t);
        voiceFailed = false;
        song = level.dimension() + "|" + t.key() + "|" + start;
        updateVoice();
        SoundMix.add(this);
        updateListeners();
    }

    /** Höchstens so viele Lieder je Tick starten: Datei und Kodierer öffnen dauert, viele auf einmal ließen den Server ruckeln. */
    private static final int STARTS_PER_TICK = 8;
    private static int startTick = -1, starts;

    private static boolean mayStart(int tick) {
        if (tick != startTick) {
            startTick = tick;
            starts = 0;
        }
        return starts++ < STARTS_PER_TICK;
    }

    /** Umrechnen für den Voice-Chat kostet den Server Zeit: nur solange jemand in Hörweite ist (mit etwas Vorlauf). */
    private void updateVoice() {
        if (track == null || level == null) return;
        boolean near = VoiceBridge.near(level, this, voice ? 16 : 8);
        voiceWaiting = near && !voice && !voiceFailed && !mayStart(level.getServer().getTickCount());
        if (near && !voice && !voiceFailed && !voiceWaiting) {
            voice = VoiceBridge.start(this, level, spots(), track, offsetMs());
            voiceFailed = !voice;
            clock = System.currentTimeMillis() - offsetMs();
        } else if (!near && voice) {
            VoiceBridge.stop(this);
            voice = false;
        }
    }

    public void stop() {
        if (voice) VoiceBridge.stop(this);
        voice = voiceWaiting = false;
        track = null;
        outs = List.of();
        SoundMix.remove(this, song);
        updateListeners();
    }

    /** Stelle im Lied nach der echten Uhr, denn so läuft der Ton, auch wenn der Server mal hängt. */
    long heardMs() {
        return System.currentTimeMillis() - clock;
    }

    private long offsetMs() {
        return level == null ? 0 : Math.max(0, (level.getGameTime() - start) * 50);
    }

    public Tone tone() {
        return tone;
    }

    /** Regler geändert: Voice-Chat liest sie selbst, die anderen Spieler bekommen Bescheid. */
    public void toneChanged() {
        outs.forEach(this::sendTone);
    }

    private void sendTone(Out o) {
        if (level == null) return;
        var players = level.getServer().getPlayerList();
        heard.forEach((id, pos) -> {
            ServerPlayer p = pos.equals(o.pos()) ? players.getPlayer(id) : null;
            if (p != null) PacketDistributor.sendToPlayer(p, RadioPayload.tone(pos, o.tone().pack()));
        });
    }

    private Out out(BlockPos pos) {
        for (Out o : outs) if (o.pos().equals(pos)) return o;
        return new Out(pos, HEAR, tone);
    }

    /** Etwa jede Sekunde aufrufen: Ist noch jemand in der Nähe, und wer hört zu? */
    public void update() {
        if (level == null) return;
        if (near != 0 && track != null && near != CrazyConfig.hearing(HEAR)) {   // der Server hat die Hörweite geändert
            play(level, spots(), track, start);
            return;
        }
        if (near != 0 && loudness(outs)) toneChanged();
        updateVoice();
        updateListeners();
    }

    /** Spieler ohne Voice-Chat: wer das Lied ab jetzt von hier hört, bekommt es, wer nicht mehr, dem wird es abgestellt. */
    void updateListeners() {
        if (level == null) return;
        Map<UUID, BlockPos> now = new HashMap<>();
        if (track != null && !voiceOnly) {
            for (ServerPlayer p : level.players()) {
                if ((voice || voiceWaiting) && VoiceBridge.hears(p)) continue;
                if (!p.connection.hasChannel(RadioPayload.TYPE)) continue;   // sonst stürzt der Server beim Senden ab
                BlockPos pos = SoundMix.spot(p.getUUID(), this);
                if (pos != null) now.put(p.getUUID(), pos);
            }
        }
        var players = level.getServer().getPlayerList();
        heard.forEach((id, pos) -> {
            ServerPlayer p = players.getPlayer(id);
            if (p != null && !pos.equals(now.get(id))) PacketDistributor.sendToPlayer(p, RadioPayload.stop(pos));
        });
        now.forEach((id, pos) -> {
            ServerPlayer p = players.getPlayer(id);
            if (p != null && !pos.equals(heard.get(id))) {
                PacketDistributor.sendToPlayer(p, new RadioPayload(pos, track.key(), cut(track.title()), offsetMs(), out(pos).tone().pack(), out(pos).range()));
            }
        });
        heard = now;
    }

    private static String cut(String s) {
        return s.length() > 128 ? s.substring(0, 128) : s;
    }
}
