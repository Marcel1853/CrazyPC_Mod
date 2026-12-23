package de.marcel1853.crazypc.music;

import de.marcel1853.crazypc.network.TrackDataPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Liefert Musikdateien an die Spieler: Ein Spieler, der ein Lied noch nicht hat, fragt mit dem Schlüssel danach.
 * Nur Lieder, die gerade irgendwo laufen, sind abrufbar. Pro Tick und Spieler geht ein Stück von 256 KB hinaus.
 */
public final class TrackServer {
    private TrackServer() {
    }

    public static final int CHUNK = 256 * 1024;
    private static final Map<String, Path> KNOWN = new ConcurrentHashMap<>();
    private static final Map<UUID, ArrayDeque<TrackDataPayload>> QUEUE = new ConcurrentHashMap<>();

    public static void offer(MusicFiles.Track t) {
        KNOWN.put(t.key(), t.path());
    }

    public static void request(ServerPlayer player, String key) {
        Path p = KNOWN.get(key);
        if (p == null) return;
        ArrayDeque<TrackDataPayload> q = QUEUE.computeIfAbsent(player.getUUID(), k -> new ArrayDeque<>());
        for (TrackDataPayload d : q) if (d.key().equals(key)) return;   // schon unterwegs
        try {
            byte[] all = Files.readAllBytes(p);
            if (all.length > MusicFiles.MAX_BYTES) return;
            int total = Math.max(1, (all.length + CHUNK - 1) / CHUNK);
            for (int i = 0; i < total; i++) {
                q.add(new TrackDataPayload(key, i, total, Arrays.copyOfRange(all, i * CHUNK, Math.min(all.length, (i + 1) * CHUNK))));
            }
        } catch (Exception ignored) {
        }
    }

    public static void tick(ServerTickEvent.Post e) {
        if (QUEUE.isEmpty()) return;
        QUEUE.entrySet().removeIf(en -> {
            ServerPlayer p = e.getServer().getPlayerList().getPlayer(en.getKey());
            if (p == null) return true;
            TrackDataPayload next = en.getValue().poll();
            if (next != null) PacketDistributor.sendToPlayer(p, next);
            return en.getValue().isEmpty();
        });
    }
}
