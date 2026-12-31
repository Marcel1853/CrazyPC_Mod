package de.marcel1853.crazypc.music;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.computer.FileSystem;
import de.marcel1853.crazypc.computer.Ids;
import de.marcel1853.crazypc.config.CrazyConfig;
import de.marcel1853.crazypc.network.PlayerMusicPayloads;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

/**
 * Lieder vom PC der Spieler (Ordner crazypc_musik im Minecraft-Profil), nur mit Simple Voice Chat. Der Server kennt zunächst nur
 * die Namen. Beim Abspielen holt er die Datei in einen Zwischenspeicher, der beim nächsten Start geleert wird.
 */
public final class PlayerMusic {
    private PlayerMusic() {
    }

    public static final int MAX_SONGS = 300, MAX_NAME = 100, CHUNK = 30_000;
    private static final long MAX_TEMP = 512L << 20;
    private static final int TIMEOUT = 20 * 20;

    public record Song(UUID owner, String name, long size, long modified) {
        public String key() {
            return UUID.nameUUIDFromBytes((owner + "|" + name + "|" + size + "|" + modified).getBytes(StandardCharsets.UTF_8)).toString();
        }

        public String title() {
            return name.substring(0, name.lastIndexOf('.'));
        }
    }

    /** Was ein Spieler anbietet; visible = er hört gerade über den Voice-Chat. */
    private static final class Shelf {
        final String player;
        final Map<String, Song> songs;
        volatile boolean visible;

        Shelf(String player, Map<String, Song> songs, boolean visible) {
            this.player = player;
            this.songs = songs;
            this.visible = visible;
        }
    }

    private static final class Upload {
        final Song song;
        int next, idle;
        long bytes;
        boolean checking;   // vollständig, die Länge wird noch bestimmt

        Upload(Song song) {
            this.song = song;
        }
    }

    private static final Map<UUID, Shelf> SHELVES = new ConcurrentHashMap<>();
    private static final Map<String, Upload> UPLOADS = new ConcurrentHashMap<>();
    private static final Map<String, MusicFiles.Track> READY = new ConcurrentHashMap<>();
    private static volatile @Nullable Path temp;

    public static void register(IEventBus bus) {
        bus.addListener((ServerAboutToStartEvent e) -> open(Ids.baseDir(e.getServer()).resolve("spielermusik_temp")));
        bus.addListener((ServerStoppedEvent e) -> clear());
        bus.addListener((ServerTickEvent.Post e) -> tick(e.getServer()));
    }

    private static void open(Path dir) {
        clear();
        temp = dir;
        clear();
    }

    private static void clear() {
        SHELVES.clear();
        UPLOADS.clear();
        READY.clear();
        Path dir = temp;
        if (dir != null) delete(dir);
    }

    private static void delete(Path dir) {
        if (!Files.exists(dir)) return;
        try (Stream<Path> s = Files.walk(dir)) {
            for (Path p : s.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(p);
        } catch (IOException | java.io.UncheckedIOException e) {
            CrazyPC.LOGGER.warn("Zwischenspeicher für Spielermusik nicht geleert", e);
        }
    }

    /** Geht Musik vom PC auf diesem Server überhaupt? */
    public static boolean available() {
        return VoiceBridge.installed() && CrazyConfig.voiceEnabled() && CrazyConfig.playerMusic();
    }

    /** Ist Simple Voice Chat da? Nur dann haben Computer den Ordner /spieler. */
    public static boolean installed() {
        return VoiceBridge.installed() || ModList.get().isLoaded("voicechat");
    }

    /** Liegt die Datei im Zwischenspeicher? Solche Lieder laufen nur über den Voice-Chat. */
    public static boolean isTemp(Path file) {
        Path dir = temp;
        return dir != null && file.startsWith(dir);
    }

    // ---------------- Angebot der Spieler ----------------

    /** Neue Liste eines Spielers; unbrauchbare Einträge fallen weg. */
    public static void announce(UUID player, String name, List<PlayerMusicPayloads.Entry> list) {
        Map<String, Song> songs = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (PlayerMusicPayloads.Entry e : list) {
            String n = e.name();
            boolean ok = MusicFiles.isAudio(n) && !n.startsWith(".") && n.equals(FileSystem.sanitize(n)) && !n.contains("/") && e.size() > 0 && e.size() <= MusicFiles.MAX_BYTES;
            if (ok && (PcmSources.OGG || PcmSources.canDecode(Path.of(n)))) songs.put(n, new Song(player, n, e.size(), e.modified()));
        }
        Shelf old = SHELVES.get(player);
        SHELVES.put(player, new Shelf(name, Collections.unmodifiableMap(songs), old != null && old.visible));
    }

    /** Spieler, die gerade Lieder anbieten. */
    public static List<String> players() {
        return SHELVES.values().stream().filter(s -> s.visible && !s.songs.isEmpty()).map(s -> s.player).sorted().toList();
    }

    public static List<Song> songs(UUID player) {
        Shelf s = SHELVES.get(player);
        return s == null || !s.visible ? List.of() : List.copyOf(s.songs.values());
    }

    public static Collection<Song> songs(String player) {
        for (Shelf s : SHELVES.values()) if (s.visible && s.player.equals(player)) return s.songs.values();
        return List.of();
    }

    public static @Nullable Song find(String player, String name) {
        for (Song s : songs(player)) if (s.name.equals(name)) return s;
        return null;
    }

    // ---------------- Übertragung ----------------

    /** Das fertig übertragene Lied oder null. */
    public static MusicFiles.@Nullable Track ready(Song song) {
        MusicFiles.Track t = READY.get(song.key());
        return t != null && Files.exists(t.path()) ? t : null;
    }

    /** Ist die Übertragung nach {@link #request} gescheitert? */
    public static boolean failed(Song song) {
        return ready(song) == null && !UPLOADS.containsKey(song.key());
    }

    /** Holt das Lied vom Spieler, wenn es noch nicht da oder unterwegs ist. */
    public static void request(MinecraftServer server, Song song) {
        if (ready(song) != null || UPLOADS.containsKey(song.key())) return;
        ServerPlayer p = server.getPlayerList().getPlayer(song.owner);
        if (p == null || !p.connection.hasChannel(PlayerMusicPayloads.Request.TYPE)) return;
        if (begin(song) != null) PacketDistributor.sendToPlayer(p, new PlayerMusicPayloads.Request(song.key(), song.name));
    }

    /** Macht Platz und erwartet ab jetzt die Stücke des Liedes; liefert den Schlüssel, null = geht nicht. */
    public static @Nullable String begin(Song song) {
        Path dir = temp;
        if (dir == null) return null;
        try {
            makeRoom(song.size);
            Files.createDirectories(dir.resolve(song.key()));
            Files.deleteIfExists(file(song));
        } catch (IOException e) {
            CrazyPC.LOGGER.warn("Spielermusik kann nicht gespeichert werden", e);
            return null;
        }
        UPLOADS.put(song.key(), new Upload(song));
        return song.key();
    }

    private static Path file(Song song) {
        return temp.resolve(song.key()).resolve(song.name);
    }

    /** Älteste Lieder löschen, bis need Bytes hineinpassen. */
    private static void makeRoom(long need) throws IOException {
        List<MusicFiles.Track> old = new ArrayList<>(READY.values());
        old.removeIf(t -> !Files.exists(t.path()));
        old.sort(Comparator.comparingLong(t -> t.path().toFile().lastModified()));
        long used = need;
        for (MusicFiles.Track t : old) used += Files.size(t.path());
        for (MusicFiles.Track t : old) {
            if (used <= MAX_TEMP) return;
            used -= Files.size(t.path());
            READY.values().remove(t);
            Files.deleteIfExists(t.path());
        }
    }

    /** Ein Stück vom Spieler. Nur was angefordert wurde, in der richtigen Reihenfolge und nicht mehr als angekündigt. */
    public static void receive(UUID player, String key, int index, byte[] data) {
        Upload u = UPLOADS.get(key);
        if (u == null || u.checking || !u.song.owner.equals(player)) return;
        if (data.length == 0 || index != u.next || u.bytes + data.length > u.song.size) {
            UPLOADS.remove(key);
            return;
        }
        try {
            Files.write(file(u.song), data, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            UPLOADS.remove(key);
            return;
        }
        u.next++;
        u.idle = 0;
        u.bytes += data.length;
        if (u.bytes < u.song.size) return;
        u.checking = true;
        Path f = file(u.song);
        CompletableFuture.runAsync(() -> {   // Länge bestimmen liest die ganze Datei
            MusicFiles.Track t = MusicFiles.track(f);
            if (t != null && t.durationMs() > 0 && UPLOADS.get(key) == u) READY.put(key, t);
        }).whenComplete((v, e) -> UPLOADS.remove(key, u));
    }

    private static void tick(MinecraftServer server) {
        UPLOADS.values().removeIf(u -> !u.checking && ++u.idle > TIMEOUT);
        if (server.getTickCount() % 20 == 0 && !SHELVES.isEmpty()) refresh(server);
    }

    /** Wer ist noch da und hört über den Voice-Chat? */
    public static void refresh(MinecraftServer server) {
        boolean on = available();
        SHELVES.entrySet().removeIf(e -> {
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            if (p == null) return true;
            e.getValue().visible = on && VoiceBridge.hears(p);
            return false;
        });
    }
}
