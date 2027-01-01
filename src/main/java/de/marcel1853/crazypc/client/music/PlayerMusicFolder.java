package de.marcel1853.crazypc.client.music;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.music.MusicFiles;
import de.marcel1853.crazypc.music.PlayerMusic;
import de.marcel1853.crazypc.network.PlayerMusicPayloads;
import net.minecraft.client.Minecraft;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Eigene Lieder im Ordner crazypc_musik des Minecraft-Profils (nur mit Simple Voice Chat). Der Server erfährt die Namen;
 * eine Datei geht erst hinaus, wenn jemand sie abspielt – 30 KB je Tick, eine nach der anderen.
 */
public final class PlayerMusicFolder {
    private PlayerMusicFolder() {
    }

    public static final String NAME = "crazypc_musik";
    private static final int MAX_LIST_BYTES = 28_000;   // so viel passt in ein Paket
    private static @Nullable List<PlayerMusicPayloads.Entry> sent;
    private static final ArrayDeque<PlayerMusicPayloads.Request> QUEUE = new ArrayDeque<>();
    private static @Nullable InputStream open;
    private static int index, tick;

    private static Path dir() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve(NAME);
    }

    public static void tick() {
        var connection = Minecraft.getInstance().getConnection();
        if (connection == null) {
            if (sent != null) reset();
            return;
        }
        if (!ModList.get().isLoaded("voicechat") || !connection.hasChannel(PlayerMusicPayloads.Songs.TYPE)) return;
        if (tick++ % 100 == 0) {
            List<PlayerMusicPayloads.Entry> now = scan();
            if (!now.equals(sent)) ClientPacketDistributor.sendToServer(new PlayerMusicPayloads.Songs(now));
            sent = now;
        }
        if (!QUEUE.isEmpty()) send(QUEUE.peek());
    }

    private static List<PlayerMusicPayloads.Entry> scan() {
        List<PlayerMusicPayloads.Entry> out = new ArrayList<>();
        int bytes = 0;
        try {
            Files.createDirectories(dir());
            List<Path> files;
            try (Stream<Path> s = Files.list(dir())) {
                files = s.filter(f -> Files.isRegularFile(f) && MusicFiles.isAudio(f.getFileName().toString())).sorted().toList();
            }
            for (Path f : files) {
                String name = f.getFileName().toString();
                int len = name.getBytes(StandardCharsets.UTF_8).length + 20;
                if (name.length() > PlayerMusic.MAX_NAME || Files.size(f) > MusicFiles.MAX_BYTES) continue;
                if (out.size() >= PlayerMusic.MAX_SONGS || (bytes += len) > MAX_LIST_BYTES) break;
                out.add(new PlayerMusicPayloads.Entry(name, Files.size(f), Files.getLastModifiedTime(f).toMillis()));
            }
        } catch (IOException | java.io.UncheckedIOException e) {
            CrazyPC.LOGGER.warn("Musikordner {} ist nicht lesbar", NAME, e);
        }
        return out;
    }

    /** Der Server will ein Lied; er bekommt nur, was in der Liste steht. */
    public static void request(PlayerMusicPayloads.Request r) {
        if (sent != null && sent.stream().anyMatch(e -> e.name().equals(r.name()))) QUEUE.add(r);
        else ClientPacketDistributor.sendToServer(new PlayerMusicPayloads.Data(r.key(), 0, new byte[0]));
    }

    private static void send(PlayerMusicPayloads.Request r) {
        byte[] part = new byte[0];
        try {
            if (open == null) {
                open = Files.newInputStream(dir().resolve(r.name()));
                index = 0;
            }
            part = open.readNBytes(PlayerMusic.CHUNK);
        } catch (IOException e) {
            CrazyPC.LOGGER.warn("Lied {} ist nicht lesbar", r.name(), e);
        }
        ClientPacketDistributor.sendToServer(new PlayerMusicPayloads.Data(r.key(), index++, part));
        if (part.length < PlayerMusic.CHUNK) finish();
    }

    private static void finish() {
        QUEUE.poll();
        try {
            if (open != null) open.close();
        } catch (IOException ignored) {
        }
        open = null;
    }

    private static void reset() {
        QUEUE.clear();
        finish();
        sent = null;
        tick = 0;
    }
}
