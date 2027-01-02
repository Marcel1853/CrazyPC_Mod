package de.marcel1853.crazypc.computer;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.security.PlayerRef;
import org.jspecify.annotations.Nullable;

import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Wer die Dateien eines Laufwerks zuletzt geschrieben hat. Liegt neben den Laufwerken, damit kein Programm herankommt.
 * Ohne Eintrag gilt eine Datei als eigene, z. B. mitgelieferte Programme oder Dateien von früher.
 */
public final class FileAuthors {
    private static final Map<Path, FileAuthors> ALL = new ConcurrentHashMap<>();
    private static final String WEB = "web";

    private final Path file;
    private final Map<String, PlayerRef> authors = new HashMap<>();
    private boolean web;

    private FileAuthors(Path file) {
        this.file = file;
        load();
    }

    static FileAuthors of(Path drive) {
        Path parent = drive.getParent();
        return ALL.computeIfAbsent(parent.resolveSibling("authors").resolve(drive.getFileName() + ".txt"), FileAuthors::new);
    }

    public static void forgetAll() {
        ALL.clear();
    }

    /** Unter Windows sind „A.lua“, „a.lua“ und „a.lua.“ dieselbe Datei. */
    public static String key(String path) {
        return path.toLowerCase(Locale.ROOT).replaceAll("[. ]+(?=/|$)", "");
    }

    synchronized @Nullable PlayerRef get(String path) {
        return authors.get(key(path));
    }

    synchronized void set(String path, PlayerRef who) {
        String k = key(path);
        if (!who.equals(authors.put(k, who))) append(line(k, who));
    }

    synchronized void remove(String path) {
        String k = key(path);
        if (authors.keySet().removeIf(f -> f.equals(k) || f.startsWith(k + "/"))) append("-\t" + k + "\n");
    }

    synchronized void move(String from, String to) {
        String a = key(from), b = key(to);
        Map<String, PlayerRef> moved = new HashMap<>();
        authors.forEach((f, who) -> {
            if (f.equals(a) || f.startsWith(a + "/")) moved.put(b + f.substring(a.length()), who);
        });
        remove(from);
        moved.forEach(this::set);
    }

    /** Auf diesem Laufwerk nutzt ein Programm das Internet; Gäste dürfen die Programme dann nicht ändern. */
    public synchronized boolean web() {
        return web;
    }

    public synchronized void setWeb() {
        if (web) return;
        web = true;
        append(WEB + "\n");
    }

    private static String line(String path, PlayerRef who) {
        return who.id() + " " + who.name() + "\t" + path + "\n";
    }

    private void load() {
        if (!Files.exists(file)) return;
        int lines = 0;
        try {
            for (String l : Files.readAllLines(file)) {
                lines++;
                int tab = l.indexOf('\t');
                if (l.equals(WEB)) web = true;
                if (tab < 0) continue;
                String who = l.substring(0, tab), path = l.substring(tab + 1);
                if (who.equals("-")) authors.keySet().removeIf(f -> f.equals(path) || f.startsWith(path + "/"));
                else if (who.length() > 36) authors.put(path, new PlayerRef(UUID.fromString(who.substring(0, 36)), who.substring(37)));
            }
        } catch (IOException | IllegalArgumentException e) {
            CrazyPC.LOGGER.warn("CrazyPC: {} ist nicht lesbar", file, e);
            return;
        }
        if (lines <= 2 * authors.size() + 50) return;
        StringBuilder all = new StringBuilder(web ? WEB + "\n" : "");
        authors.forEach((path, who) -> all.append(line(path, who)));
        write(all.toString(), false);
    }

    private void append(String line) {
        write(line, true);
    }

    /** Kein Files.write: Das bricht ab, wenn der Computer gerade ausgeschaltet wird. */
    private void write(String text, boolean append) {
        try {
            Files.createDirectories(file.getParent());
            try (FileOutputStream out = new FileOutputStream(file.toFile(), append)) {
                out.write(text.getBytes(StandardCharsets.UTF_8));
            }
        } catch (IOException e) {
            CrazyPC.LOGGER.warn("CrazyPC: {} ließ sich nicht schreiben", file, e);
        }
    }
}
