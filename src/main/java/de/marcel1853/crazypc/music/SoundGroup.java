package de.marcel1853.crazypc.music;

import de.marcel1853.crazypc.network.RadioPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static de.marcel1853.crazypc.music.MusicRadioBlockEntity.HEAR;

/**
 * Ein Lied, das gleichzeitig an mehreren Stellen (Radio, Boxen, Subwoofer) läuft. Zwei Wege:
 * mit Simple Voice Chat als Sprachkanäle ({@link VoiceBridge}); wer den nicht hat, bekommt die Datei und spielt sie selbst ab.
 */
public final class SoundGroup {
    /** So viele Boxen spielt ein Client ohne Voice-Chat höchstens (Minecraft kann nur 8 Ströme gleichzeitig). */
    static final int CLIENT_SPEAKERS = 4, CLIENT_SUBWOOFERS = 2;

    /** 0 = normale Box, 1–3 = Subwoofer mit dieser Bassstufe (nur Tiefen). */
    private final int bass;
    private @Nullable ServerLevel level;
    private List<BlockPos> spots = List.of();
    private MusicFiles.@Nullable Track track;
    private long start;
    /** voice: läuft gerade als Sprachkanal; voiceFailed: dieses Lied kann der Server nicht umrechnen; voiceWaiting: startet gleich. */
    private boolean voice, voiceFailed, voiceWaiting;
    /** Lied vom PC eines Spielers: nie als Datei an andere weitergeben. */
    private boolean voiceOnly;
    private Map<UUID, Set<BlockPos>> heard = new HashMap<>();

    private final Tone tone;

    public SoundGroup(int bass, Tone tone) {
        this.bass = bass;
        this.tone = tone;
    }

    public List<BlockPos> spots() {
        return spots;
    }

    /** Lied t (Beginn: Spielzeit start) an allen spots neu starten, ab der Stelle, an der es jetzt ist. */
    public void play(ServerLevel level, List<BlockPos> spots, MusicFiles.Track t, long start) {
        stop();
        if (spots.isEmpty()) return;
        this.level = level;
        this.spots = List.copyOf(spots);
        this.track = t;
        this.start = start;
        voiceOnly = PlayerMusic.isTemp(t.path());
        if (!voiceOnly) TrackServer.offer(t);
        voiceFailed = false;
        update();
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
        boolean near = VoiceBridge.near(level, spots, voice ? HEAR + 16 : HEAR + 8);
        voiceWaiting = near && !voice && !voiceFailed && !mayStart(level.getServer().getTickCount());
        if (near && !voice && !voiceFailed && !voiceWaiting) {
            voice = VoiceBridge.start(this, level, spots, track, offsetMs(), bass);
            voiceFailed = !voice;
        } else if (!near && voice) {
            VoiceBridge.stop(this);
            voice = false;
        }
    }

    public void stop() {
        if (voice) VoiceBridge.stop(this);
        voice = voiceWaiting = false;
        track = null;
        spots = List.of();
        update();
    }

    private long offsetMs() {
        return level == null ? 0 : Math.max(0, (level.getGameTime() - start) * 50);
    }

    public Tone tone() {
        return tone;
    }

    /** Regler geändert: Voice-Chat liest sie selbst, die anderen Spieler bekommen Bescheid. */
    public void toneChanged() {
        if (level == null) return;
        var players = level.getServer().getPlayerList();
        heard.forEach((id, set) -> {
            ServerPlayer p = players.getPlayer(id);
            if (p != null) set.forEach(pos -> PacketDistributor.sendToPlayer(p, RadioPayload.tone(pos, tone.pack())));
        });
    }

    /** Wer kommt in Hörweite, wer geht? Etwa jede Sekunde aufrufen. */
    public void update() {
        if (level == null) return;
        updateVoice();
        Map<UUID, Set<BlockPos>> now = new HashMap<>();
        if (track != null && !voiceOnly) {
            for (ServerPlayer p : level.players()) {
                if ((voice || voiceWaiting) && VoiceBridge.hears(p)) continue;
                if (!p.connection.hasChannel(RadioPayload.TYPE)) continue;   // sonst stürzt der Server beim Senden ab
                Set<BlockPos> set = pick(p, heard.getOrDefault(p.getUUID(), Set.of()));
                if (!set.isEmpty()) now.put(p.getUUID(), set);
            }
        }
        var players = level.getServer().getPlayerList();
        heard.forEach((id, old) -> {
            ServerPlayer p = players.getPlayer(id);
            if (p == null) return;
            for (BlockPos pos : old) if (!now.getOrDefault(id, Set.of()).contains(pos)) PacketDistributor.sendToPlayer(p, RadioPayload.stop(pos));
        });
        now.forEach((id, set) -> {
            ServerPlayer p = players.getPlayer(id);
            if (p == null) return;
            for (BlockPos pos : set) {
                if (heard.getOrDefault(id, Set.of()).contains(pos)) continue;
                PacketDistributor.sendToPlayer(p, new RadioPayload(pos, track.key(), cut(track.title()), offsetMs(), bass, tone.pack()));
            }
        });
        heard = now;
    }

    /** Boxen für einen Spieler: was er schon hört, bleibt (kein Springen beim Laufen), dann die nächsten. */
    private Set<BlockPos> pick(ServerPlayer p, Set<BlockPos> old) {
        int max = bass == 0 ? CLIENT_SPEAKERS : CLIENT_SUBWOOFERS;
        Set<BlockPos> out = new HashSet<>();
        List<BlockPos> near = spots.stream().filter(s -> dist(p, s) <= (double) HEAR * HEAR)
                .sorted(Comparator.comparingDouble(s -> dist(p, s))).toList();
        for (BlockPos s : near) if (old.contains(s) && out.size() < max) out.add(s);
        for (BlockPos s : near) if (out.size() < max) out.add(s);
        return out;
    }

    private static double dist(ServerPlayer p, BlockPos s) {
        return p.distanceToSqr(s.getX() + 0.5, s.getY() + 0.5, s.getZ() + 0.5);
    }

    private static String cut(String s) {
        return s.length() > 128 ? s.substring(0, 128) : s;
    }
}
