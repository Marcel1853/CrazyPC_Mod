package de.marcel1853.crazypc.music;

import de.marcel1853.crazypc.network.BoxMotionPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Bewegte Membranen der Boxen eines Computers: Wer in die Nähe kommt, erhält einmal die Takte des Lieds, danach gibt es
 * nur noch Nachricht, wenn sich etwas ändert.
 */
final class BoxMotion {
    /** So nah muss ein Spieler sein; gezeichnet wird ab 32 Blöcken. */
    private static final int NEAR = 48;
    private static final AtomicInteger IDS = new AtomicInteger();

    /** Ein Block mit Membranen und sein Hub 0–100. */
    record Cone(BlockPos pos, int strength) {
    }

    private final int id = IDS.incrementAndGet();
    private final Set<UUID> told = new HashSet<>();
    private @Nullable ServerLevel level;
    private List<Cone> cones = List.of();
    private String song = "";

    /** Einmal pro Sekunde und bei jeder Änderung. */
    void update(ServerLevel level, List<Cone> now, MusicFiles.Track track, String song, long offsetMs) {
        byte[] beats = BeatMap.get(track);
        if (beats == null) return;   // wird noch gerechnet
        if (!song.equals(this.song) || this.level != level) stop();
        boolean changed = !now.equals(cones);
        this.level = level;
        this.song = song;
        cones = List.copyOf(now);
        Set<UUID> here = new HashSet<>();
        for (ServerPlayer p : level.players()) {
            if (cones.stream().noneMatch(c -> p.blockPosition().closerThan(c.pos(), NEAR)) || !p.connection.hasChannel(BoxMotionPayload.TYPE)) continue;
            here.add(p.getUUID());
            boolean fresh = !told.contains(p.getUUID());
            if (fresh || changed) PacketDistributor.sendToPlayer(p, payload(offsetMs, fresh ? beats : new byte[0]));
        }
        told.removeAll(here);
        tellStop();
        told.addAll(here);
    }

    private BoxMotionPayload payload(long offsetMs, byte[] beats) {
        List<Cone> c = cones.size() > BoxMotionPayload.MAX_BOXES ? cones.subList(0, BoxMotionPayload.MAX_BOXES) : cones;
        byte[] strength = new byte[c.size()];
        for (int i = 0; i < strength.length; i++) strength[i] = (byte) c.get(i).strength();
        return new BoxMotionPayload(id, c.stream().map(Cone::pos).toList(), strength, offsetMs, beats);
    }

    void stop() {
        tellStop();
        cones = List.of();
        song = "";
    }

    /** Alle in {@link #told} abmelden. */
    private void tellStop() {
        if (level != null) {
            for (UUID u : told) {
                ServerPlayer p = level.getServer().getPlayerList().getPlayer(u);
                if (p != null) PacketDistributor.sendToPlayer(p, new BoxMotionPayload(id, List.of(), new byte[0], 0, new byte[0]));
            }
        }
        told.clear();
    }
}
