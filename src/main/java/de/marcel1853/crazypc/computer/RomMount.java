package de.marcel1853.crazypc.computer;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.lua.LuaError;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentSkipListMap;

/** Betriebssystem-Dateien aus der Mod-Jar (Liste in index.txt). */
public final class RomMount implements FileSystem.Mount {
    private static final String BASE = "/data/crazypc/lua/rom/";
    private static volatile RomMount instance;
    private final ConcurrentSkipListMap<String, String> files = new ConcurrentSkipListMap<>();

    private RomMount() {
        try (InputStream in = RomMount.class.getResourceAsStream(BASE + "index.txt")) {
            if (in == null) return;
            for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                line = line.trim();
                if (line.isEmpty()) continue;
                try (InputStream f = RomMount.class.getResourceAsStream(BASE + line)) {
                    if (f != null) files.put(line, new String(f.readAllBytes(), StandardCharsets.UTF_8));
                }
            }
        } catch (IOException ignored) {
        }
    }

    /** Zusätzliche Datei einer anderen Mod; false, wenn es sie schon gibt. */
    public boolean add(String path, String text) {
        return files.putIfAbsent(path, text) == null;
    }

    /** Neue Fassung einer Datei, die eine andere Mod angemeldet hat. */
    public void replace(String path, String text) {
        files.put(path, text);
    }

    public static RomMount get() {
        if (instance == null) {
            synchronized (RomMount.class) {
                if (instance == null) instance = new RomMount();
            }
        }
        return instance;
    }

    @Override
    public boolean exists(String path) {
        return path.isEmpty() || files.containsKey(path) || isDir(path);
    }

    @Override
    public boolean isDir(String path) {
        if (path.isEmpty()) return true;
        String prefix = path + "/";
        String k = files.ceilingKey(prefix);
        return k != null && k.startsWith(prefix);
    }

    @Override
    public List<String> list(String path) {
        String prefix = path.isEmpty() ? "" : path + "/";
        List<String> out = new ArrayList<>();
        for (String k : files.tailMap(prefix).keySet()) {
            if (!k.startsWith(prefix)) break;
            String rest = k.substring(prefix.length());
            int slash = rest.indexOf('/');
            String name = slash < 0 ? rest : rest.substring(0, slash);
            if (!out.contains(name)) out.add(name);
        }
        return out;
    }

    @Override
    public String read(String path) {
        String s = files.get(path);
        if (s == null) throw new LuaError("/rom/" + path + tr(": Datei nicht gefunden"));
        return s;
    }

    @Override
    public long size(String path) {
        String s = files.get(path);
        return s == null ? 0 : s.length();
    }

    @Override
    public boolean isReadOnly() {
        return true;
    }
}
