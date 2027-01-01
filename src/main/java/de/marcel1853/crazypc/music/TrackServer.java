package de.marcel1853.crazypc.music;

import de.marcel1853.crazypc.network.TrackDataPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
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
    private static final Map<UUID, ArrayDeque<Job>> QUEUE = new ConcurrentHashMap<>();

    /** Ein Lied auf dem Weg zu einem Spieler; jedes Stück wird erst gelesen, wenn es an der Reihe ist. */
    private static final class Job {
        final String key;
        final Path path;
        final long size;
        final int total;
        int next;

        Job(String key, Path path, long size) {
            this.key = key;
            this.path = path;
            this.size = size;
            this.total = (int) Math.max(1, (size + CHUNK - 1) / CHUNK);
        }

        TrackDataPayload read() throws IOException {
            long at = (long) next * CHUNK;
            byte[] part = new byte[(int) Math.min(CHUNK, size - at)];
            try (RandomAccessFile f = new RandomAccessFile(path.toFile(), "r")) {
                f.seek(at);
                f.readFully(part);
            }
            return new TrackDataPayload(key, next++, total, part);
        }
    }

    public static void offer(MusicFiles.Track t) {
        KNOWN.put(t.key(), t.path());
    }

    public static void request(ServerPlayer player, String key) {
        Path p = KNOWN.get(key);
        if (p == null) return;
        ArrayDeque<Job> q = QUEUE.computeIfAbsent(player.getUUID(), k -> new ArrayDeque<>());
        for (Job j : q) if (j.key.equals(key)) return;   // schon unterwegs
        try {
            long size = Files.size(p);
            if (size <= MusicFiles.MAX_BYTES) q.add(new Job(key, p, size));
        } catch (IOException ignored) {
        }
    }

    public static void tick(ServerTickEvent.Post e) {
        if (QUEUE.isEmpty()) return;
        QUEUE.entrySet().removeIf(en -> {
            ServerPlayer p = e.getServer().getPlayerList().getPlayer(en.getKey());
            Job job = en.getValue().peek();
            if (p == null || job == null) return true;
            try {
                PacketDistributor.sendToPlayer(p, job.read());
            } catch (IOException gone) {   // Datei inzwischen gelöscht oder gekürzt
                job.next = job.total;
            }
            if (job.next >= job.total) en.getValue().poll();
            return en.getValue().isEmpty();
        });
    }
}
