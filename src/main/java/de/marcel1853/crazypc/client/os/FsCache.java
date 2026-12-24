package de.marcel1853.crazypc.client.os;

import de.marcel1853.crazypc.network.FsRequestPayload;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Zwischenspeicher für Ordnerinhalte des Computers; gemeinsam für Explorer und Dateimanager. */
public final class FsCache {
    public record Entry(String name, String path, boolean dir, long size, boolean readOnly) {
    }

    private final DesktopScreen os;
    private final Map<String, List<Entry>> listings = new HashMap<>();
    private final Set<String> pending = new HashSet<>();

    FsCache(DesktopScreen os) {
        this.os = os;
    }

    /** Inhalt eines Ordners oder null, solange er noch geladen wird. */
    public List<Entry> get(String path) {
        List<Entry> l = listings.get(path);
        if (l == null) load(path);
        return l;
    }

    /** Alle schon geladenen Dateien (für die Suche der Startseite). */
    List<Entry> loadedFiles() {
        List<Entry> out = new ArrayList<>();
        for (List<Entry> l : listings.values()) for (Entry e : l) if (!e.dir() && !e.readOnly()) out.add(e);
        out.sort(Comparator.comparing(Entry::path));
        return out;
    }

    public void load(String path) {
        if (!pending.add(path)) return;
        os.request(FsRequestPayload.LIST, path, "", r -> {
            pending.remove(path);
            if (!r.ok()) {
                listings.put(path, List.of());
                return;
            }
            List<Entry> list = new ArrayList<>();
            for (String s : r.entries()) {
                boolean ro = s.startsWith("r");
                String t = ro ? s.substring(1) : s;
                if (t.startsWith("d:")) {
                    String name = t.substring(2);
                    list.add(new Entry(name, join(path, name), true, 0, ro));
                } else if (t.startsWith("f:")) {
                    int i = t.lastIndexOf(':');
                    String name = t.substring(2, i);
                    long size = 0;
                    try {
                        size = Long.parseLong(t.substring(i + 1));
                    } catch (NumberFormatException ignored) {
                    }
                    list.add(new Entry(name, join(path, name), false, size, ro));
                }
            }
            list.sort(Comparator.comparing((Entry e) -> !e.dir()).thenComparing(e -> e.name().toLowerCase()));
            listings.put(path, list);
        });
    }

    /** Ordner neu laden (nach Änderungen). */
    public void refresh(String path) {
        listings.remove(path);
        load(path);
    }

    public void refreshAll() {
        for (String p : new ArrayList<>(listings.keySet())) refresh(p);
    }

    public static String join(String dir, String name) {
        return dir.isEmpty() ? name : dir + "/" + name;
    }

    public static String parent(String path) {
        int i = path.lastIndexOf('/');
        return i < 0 ? "" : path.substring(0, i);
    }

    public static String name(String path) {
        return path.substring(path.lastIndexOf('/') + 1);
    }

    public static String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        return String.format(de.marcel1853.crazypc.Lang.locale(), "%.1f KB", bytes / 1024.0);
    }
}
