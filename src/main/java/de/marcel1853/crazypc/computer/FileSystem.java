package de.marcel1853.crazypc.computer;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.security.PlayerRef;
import de.marcel1853.crazypc.web.WebTrust;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Virtuelles Dateisystem eines Computers mit Einhängepunkten:
 * "" = Festplatte, "rom" = Betriebssystem (nur lesen), "disk", "disk2" … = Disketten.
 * Dateiinhalte sind Lua-Strings (ein Zeichen = ein Byte, ISO-8859-1).
 */
public final class FileSystem {

    public interface Mount {
        boolean exists(String path);

        boolean isDir(String path);

        List<String> list(String path);

        String read(String path);

        long size(String path);

        boolean isReadOnly();

        /** Echte Datei auf der Platte des Servers (für Musik); null = gibt es nicht (ROM). */
        default java.nio.file.@org.jspecify.annotations.Nullable Path realPath(String path) {
            return null;
        }

        /** Unveränderter Inhalt für Kopien (Musik ist kein Text); null = nur als Text lesbar. */
        default byte @org.jspecify.annotations.Nullable [] readBytes(String path) {
            return null;
        }

        default void writeBytes(String path, byte[] data) {
            throw new LuaError("/" + path + tr(": Zugriff verweigert"));
        }

        default void write(String path, String content, boolean append) {
            throw new LuaError("/" + path + tr(": Zugriff verweigert"));
        }

        default void makeDir(String path) {
            throw new LuaError("/" + path + tr(": Zugriff verweigert"));
        }

        default void delete(String path) {
            throw new LuaError("/" + path + tr(": Zugriff verweigert"));
        }

        /** Wer die Datei zuletzt geschrieben hat; null = nicht vermerkt, gilt als eigene. */
        default @org.jspecify.annotations.Nullable PlayerRef author(String path) {
            return null;
        }

        default void setAuthor(String path, PlayerRef who) {
        }

        /** Benennt auf demselben Datenträger um; false = geht hier nicht, dann wird kopiert und gelöscht. */
        default boolean rename(String from, String to) {
            return false;
        }

        default long freeSpace() {
            return 0;
        }

        default long capacity() {
            return 0;
        }
    }

    private final Map<String, Mount> mounts = new ConcurrentHashMap<>();
    /** Wer hier schreibt und was er darf; gesetzt beim Start des Computers. */
    public WebTrust trust;

    /** Vermerke der eigenen Festplatte oder null. */
    public @org.jspecify.annotations.Nullable FileAuthors mainAuthors() {
        return mounts.get("") instanceof DirMount d ? d.authors() : null;
    }

    private void change(Resolved r) {
        if (trust != null) trust.change(r.mount, r.sub, r.mountName.isEmpty());
    }

    private void write(Resolved r, boolean append, Runnable action) {
        change(r);
        if (trust == null) action.run();
        else trust.write(r.mount, r.sub, append, action);
    }

    public @org.jspecify.annotations.Nullable PlayerRef author(String path) {
        Resolved r = resolve(path);
        return r.mount.author(r.sub);
    }

    public void mount(String name, Mount m) {
        mounts.put(name, m);
    }

    public void unmount(String name) {
        mounts.remove(name);
    }

    public boolean isMounted(String name) {
        return mounts.containsKey(name);
    }

    // ------------------------------------------------------------------
    // Pfade
    // ------------------------------------------------------------------

    /** Normalisiert einen Pfad ("a/../b/./c" → "b/c"); verhindert Ausbruch über "..". */
    public static String sanitize(String path) {
        path = path.replace('\\', '/');
        List<String> parts = new ArrayList<>();
        for (String p : path.split("/")) {
            if (p.isEmpty() || p.equals(".")) continue;
            if (p.equals("..")) {
                if (!parts.isEmpty()) parts.removeLast();
                continue;
            }
            StringBuilder clean = new StringBuilder();
            for (char c : p.toCharArray()) {
                if (c < 32 || "\"*:<>?|".indexOf(c) >= 0) continue;
                clean.append(c);
            }
            String c = clean.toString();
            if (!c.isEmpty() && !c.equals(".") && !c.equals("..")) parts.add(c);
        }
        return String.join("/", parts);
    }

    public static String getName(String path) {
        path = sanitize(path);
        int i = path.lastIndexOf('/');
        return path.isEmpty() ? "root" : path.substring(i + 1);
    }

    public static String getDir(String path) {
        path = sanitize(path);
        int i = path.lastIndexOf('/');
        return i < 0 ? "" : path.substring(0, i);
    }

    public static String combine(String a, String b) {
        return sanitize(a + "/" + b);
    }

    private record Resolved(String mountName, Mount mount, String sub) {
    }

    private Resolved resolve(String path) {
        path = sanitize(path);
        String best = "";
        for (String name : mounts.keySet()) {
            if (name.isEmpty()) continue;
            if ((path.equals(name) || path.startsWith(name + "/")) && name.length() > best.length()) best = name;
        }
        Mount m = mounts.get(best);
        if (m == null) throw new LuaError("/" + path + tr(": Kein Datenträger"));
        String sub = best.isEmpty() ? path : path.substring(best.length()).replaceFirst("^/", "");
        return new Resolved(best, m, sub);
    }

    // ------------------------------------------------------------------
    // Operationen
    // ------------------------------------------------------------------

    public boolean exists(String path) {
        path = sanitize(path);
        if (path.isEmpty() || mounts.containsKey(path)) return true;
        Resolved r = resolve(path);
        return r.mount.exists(r.sub);
    }

    public boolean isDir(String path) {
        path = sanitize(path);
        if (path.isEmpty() || mounts.containsKey(path)) return true;
        Resolved r = resolve(path);
        return r.mount.isDir(r.sub);
    }

    public boolean isReadOnly(String path) {
        Resolved r = resolve(path);
        return r.mount.isReadOnly();
    }

    public String getDrive(String path) {
        path = sanitize(path);
        if (!exists(path)) return null;
        Resolved r = resolve(path);
        return r.mountName.isEmpty() ? "hdd" : r.mountName;
    }

    public List<String> list(String path) {
        path = sanitize(path);
        Resolved r = resolve(path);
        if (!r.mount.isDir(r.sub)) throw new LuaError("/" + path + tr(": Kein Verzeichnis"));
        List<String> out = new ArrayList<>(r.mount.list(r.sub));
        // Einhängepunkte direkt unterhalb anzeigen
        for (String name : mounts.keySet()) {
            if (name.isEmpty()) continue;
            String parent = getDir(name);
            if (parent.equals(path) && !out.contains(getName(name))) out.add(getName(name));
        }
        Collections.sort(out);
        return out;
    }

    public String read(String path) {
        Resolved r = resolve(path);
        if (!r.mount.exists(r.sub) || r.mount.isDir(r.sub)) throw new LuaError("/" + sanitize(path) + tr(": Datei nicht gefunden"));
        return r.mount.read(r.sub);
    }

    /** Echte Datei hinter einem Lua-Pfad oder null. */
    public java.nio.file.@org.jspecify.annotations.Nullable Path realPath(String path) {
        Resolved r = resolve(path);
        return r.mount.realPath(r.sub);
    }

    public long size(String path) {
        Resolved r = resolve(path);
        if (!r.mount.exists(r.sub)) throw new LuaError("/" + sanitize(path) + tr(": Datei nicht gefunden"));
        return r.mount.size(r.sub);
    }

    public void write(String path, String content, boolean append) {
        Resolved r = resolve(path);
        if (r.mount.isDir(r.sub)) throw new LuaError("/" + sanitize(path) + tr(": Ist ein Verzeichnis"));
        write(r, append, () -> {
            String dir = getDir(r.sub);
            if (!dir.isEmpty() && !r.mount.isDir(dir)) r.mount.makeDir(dir);
            r.mount.write(r.sub, content, append);
        });
    }

    /** Schreibt rohe Bytes, z. B. Ton. */
    public void writeBytes(String path, byte[] data) {
        Resolved r = resolve(path);
        if (r.mount.isDir(r.sub)) throw new LuaError("/" + sanitize(path) + tr(": Ist ein Verzeichnis"));
        write(r, false, () -> r.mount.writeBytes(r.sub, data));
    }

    public void makeDir(String path) {
        Resolved r = resolve(path);
        if (r.mount.exists(r.sub) && !r.mount.isDir(r.sub)) throw new LuaError("/" + sanitize(path) + tr(": Datei existiert bereits"));
        r.mount.makeDir(r.sub);
    }

    public void delete(String path) {
        path = sanitize(path);
        if (path.isEmpty() || mounts.containsKey(path)) throw new LuaError("/" + path + tr(": Zugriff verweigert"));
        Resolved r = resolve(path);
        change(r);
        if (r.mount.exists(r.sub)) r.mount.delete(r.sub);
    }

    public void copy(String from, String to) {
        from = sanitize(from);
        to = sanitize(to);
        if (!exists(from)) throw new LuaError("/" + from + tr(": Datei nicht gefunden"));
        if (exists(to)) throw new LuaError("/" + to + tr(": Datei existiert bereits"));
        if (from.isEmpty() || to.equals(from) || to.startsWith(from + "/")) throw new LuaError(tr("Kann nicht in sich selbst kopieren"));
        copyRec(from, to);
    }

    private void copyRec(String from, String to) {
        if (isDir(from)) {
            makeDir(to);
            for (String child : list(from)) copyRec(from + "/" + child, to + "/" + child);
        } else {
            Resolved a = resolve(from);
            copyFile(a.mount, a.sub, to);
        }
    }

    /** Ergebnis eines Umzugs: kopierte Dateien und solche, die es am Ziel schon gab. */
    public record Transfer(int copied, int skipped) {
    }

    /**
     * Umzug: alle Dateien eines Datenträgers auf einen anderen, z. B. von der alten Festplatte auf die neue im Laufwerk.
     * Was dort schon liegt, bleibt unverändert; reicht der Platz nicht, wird gar nichts kopiert.
     */
    public Transfer transfer(String from, String to) {
        from = sanitize(from);
        to = sanitize(to);
        Resolved a = resolve(from), b = resolve(to);
        if (!isDir(from) || !isDir(to)) throw new LuaError("/" + (isDir(from) ? to : from) + tr(": Kein Verzeichnis"));
        if (a.mount == b.mount) throw new LuaError(tr("Beides liegt auf demselben Datenträger"));
        if (b.mount.isReadOnly()) throw new LuaError("/" + to + tr(": Nur lesbar"));
        List<String> files = new ArrayList<>();
        collect(a.mount, a.sub, "", files);
        int all = files.size();
        String base = b.sub;
        files.removeIf(f -> b.mount.exists(sanitize(base + "/" + f)));
        long need = files.stream().mapToLong(f -> a.mount.size(sanitize(a.sub + "/" + f))).sum(), free = b.mount.freeSpace();
        if (need > free) throw new LuaError(tr("Zu wenig Platz: es fehlen ") + (need - free + 1023) / 1024 + " KB");
        for (String f : files) copyFile(a.mount, sanitize(a.sub + "/" + f), to + "/" + f);
        return new Transfer(files.size(), all - files.size());
    }

    private void copyFile(Mount from, String path, String to) {
        byte[] data = from.readBytes(path);
        Resolved r = resolve(to);
        if (data == null) write(to, from.read(path), false);
        else write(r, false, () -> r.mount.writeBytes(r.sub, data));
        if (trust != null) trust.copied(from, path, r.mount, r.sub);
    }

    /** Nur dieser Datenträger, keine anderen, die darin eingehängt sind. */
    private static void collect(Mount m, String root, String dir, List<String> out) {
        for (String name : m.list(sanitize(root + "/" + dir))) {
            String path = dir.isEmpty() ? name : dir + "/" + name;
            if (m.isDir(sanitize(root + "/" + path))) collect(m, root, path, out);
            else out.add(path);
        }
    }

    public void move(String from, String to) {
        from = sanitize(from);
        to = sanitize(to);
        if (from.isEmpty() || mounts.containsKey(from) || isReadOnly(from)) throw new LuaError("/" + from + tr(": Zugriff verweigert"));
        Resolved a = resolve(from), b = resolve(to);
        change(a);
        change(b);
        if (a.mount == b.mount && exists(from) && !exists(to) && !to.startsWith(from + "/") && a.mount.rename(a.sub, b.sub)) {
            if (trust != null) trust.renamed(b.mount, b.sub);
            return;
        }
        copy(from, to);
        delete(from);
    }

    public long freeSpace(String path) {
        Resolved r = resolve(path);
        return r.mount.freeSpace();
    }

    public long capacity(String path) {
        Resolved r = resolve(path);
        return r.mount.capacity();
    }
}
