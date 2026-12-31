package de.marcel1853.crazypc.music;

import javazoom.jl.decoder.Bitstream;
import javazoom.jl.decoder.Header;

import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioSystem;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

/**
 * Eigene Musik (Server-Seite): MP3-, OGG- und WAV-Dateien aus dem Musikordner der Welt bzw. von einem USB-Stick.
 * Jede Datei bekommt einen Schlüssel (SHA-1 aus Pfad, Größe und Datum), unter dem Spieler sie abrufen.
 * Die Länge wird erst beim Abspielen bestimmt und dann gemerkt.
 */
public final class MusicFiles {
    private MusicFiles() {
    }

    public static final long MAX_BYTES = 40L << 20;   // größere Dateien werden übersprungen
    public static final int MAX_TRACKS = 500;

    public record Track(String key, String title, Path path) {
        /** Länge in Millisekunden (0 = unbekannt). */
        public long durationMs() {
            return LENGTHS.computeIfAbsent(key, k -> {
                try {
                    return duration(path);
                } catch (Exception e) {
                    return 0L;
                }
            });
        }
    }

    private record Stamp(long size, long modified) {
    }

    private static final Map<Path, Track> CACHE = new ConcurrentHashMap<>();
    private static final Map<Path, Stamp> STAMPS = new ConcurrentHashMap<>();
    private static final Map<String, Long> LENGTHS = new ConcurrentHashMap<>();

    public static boolean isAudio(String name) {
        String n = name.toLowerCase(Locale.ROOT);
        return n.endsWith(".mp3") || n.endsWith(".ogg") || n.endsWith(".wav");
    }

    /** Alle Lieder in dir (auch Unterordner, alphabetisch). Fehlt der Ordner: leere Liste. */
    public static List<Track> list(Path dir) {
        List<Track> out = new ArrayList<>();
        if (!Files.isDirectory(dir)) return out;
        try (Stream<Path> files = Files.walk(dir, 4)) {
            for (Path p : files.filter(f -> Files.isRegularFile(f) && isAudio(f.getFileName().toString())).sorted().toList()) {
                Track t = track(p);
                if (t != null) out.add(t);
                if (out.size() >= MAX_TRACKS) break;
            }
        } catch (IOException | java.io.UncheckedIOException ignored) {
        }
        return out;
    }

    /** Lied zu einer Datei (zwischengespeichert, solange sich Größe und Datum nicht ändern); null = unbrauchbar. */
    public static Track track(Path p) {
        try {
            Stamp now = new Stamp(Files.size(p), Files.getLastModifiedTime(p).toMillis());
            Track known = CACHE.get(p);
            if (known != null && now.equals(STAMPS.get(p))) return known;
            if (now.size() <= 0 || now.size() > MAX_BYTES) return null;
            String name = p.getFileName().toString();
            Track t = new Track(key(p, now), name.substring(0, name.lastIndexOf('.')), p);
            CACHE.put(p, t);
            STAMPS.put(p, now);
            return t;
        } catch (Exception e) {
            return null;
        }
    }

    private static String key(Path p, Stamp st) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-1");
        md.update((p.toAbsolutePath() + "|" + st.size() + "|" + st.modified()).getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(md.digest());
    }

    /** Länge in Millisekunden (0 = unbekannt). */
    public static long duration(Path p) throws Exception {
        String n = p.getFileName().toString().toLowerCase(Locale.ROOT);
        if (n.endsWith(".mp3")) return mp3Duration(p);
        if (n.endsWith(".ogg")) return oggDuration(p);
        AudioFileFormat f = AudioSystem.getAudioFileFormat(p.toFile());
        return f.getFrameLength() <= 0 ? 0 : (long) (f.getFrameLength() * 1000.0 / f.getFormat().getFrameRate());
    }

    private static long mp3Duration(Path p) throws Exception {
        double ms = 0;
        try (InputStream in = new BufferedInputStream(Files.newInputStream(p))) {
            Bitstream bs = new Bitstream(in);
            Header h;
            while ((h = bs.readFrame()) != null) {
                ms += h.ms_per_frame();
                bs.closeFrame();
            }
            bs.close();
        }
        return (long) ms;
    }

    /** OGG: Abtastrate aus dem Kopf, Gesamtzahl der Samples aus der letzten Seite ("granule position"). */
    private static long oggDuration(Path p) throws IOException {
        try (RandomAccessFile f = new RandomAccessFile(p.toFile(), "r")) {
            byte[] head = new byte[64];
            f.readFully(head);
            int rate = (head[40] & 0xFF) | (head[41] & 0xFF) << 8 | (head[42] & 0xFF) << 16 | (head[43] & 0xFF) << 24;
            long len = f.length();
            int tail = (int) Math.min(len, 65536);
            byte[] end = new byte[tail];
            f.seek(len - tail);
            f.readFully(end);
            for (int i = tail - 14; i >= 0; i--) {
                if (end[i] == 'O' && end[i + 1] == 'g' && end[i + 2] == 'g' && end[i + 3] == 'S') {
                    long g = 0;
                    for (int b = 7; b >= 0; b--) g = g << 8 | (end[i + 6 + b] & 0xFF);
                    return rate <= 0 ? 0 : g * 1000 / rate;
                }
            }
        }
        return 0;
    }
}
