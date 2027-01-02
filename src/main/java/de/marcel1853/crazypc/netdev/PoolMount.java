package de.marcel1853.crazypc.netdev;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.computer.DirMount;
import de.marcel1853.crazypc.computer.FileSystem;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.security.PlayerRef;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Mehrere Festplatten als ein gemeinsamer Ordner (Netzwerkspeicher). Jede Datei liegt ganz auf einer Platte – zieht
 * man eine heraus, fehlen nur deren Dateien. Mehrere Computer greifen gleichzeitig zu, deshalb alles synchronisiert.
 */
public final class PoolMount implements FileSystem.Mount {
    private List<DirMount> disks = List.of();
    private boolean powered = true;

    /** Ohne Strom ist der Ordner leer und Lesen und Schreiben melden einen Fehler; die Dateien bleiben auf den Platten. */
    synchronized void set(List<DirMount> now, boolean on) {
        disks = on ? List.copyOf(now) : List.of();
        powered = on;
    }

    private void needPower() {
        if (!powered) throw new LuaError(tr("Netzwerkspeicher: kein Strom"));
    }

    private @Nullable DirMount holder(String path) {
        for (DirMount d : disks) if (d.exists(path)) return d;
        return null;
    }

    private DirMount emptiest() {
        needPower();
        DirMount best = null;
        for (DirMount d : disks) if (best == null || d.freeSpace() > best.freeSpace()) best = d;
        if (best == null) throw new LuaError(tr("Netzwerkspeicher: keine Festplatte eingebaut"));
        return best;
    }

    @Override
    public synchronized boolean exists(String path) {
        return path.isEmpty() || holder(path) != null;
    }

    @Override
    public synchronized boolean isDir(String path) {
        if (path.isEmpty()) return true;
        for (DirMount d : disks) if (d.isDir(path)) return true;
        return false;
    }

    @Override
    public synchronized List<String> list(String path) {
        Set<String> out = new LinkedHashSet<>();
        for (DirMount d : disks) out.addAll(d.list(path));
        return new ArrayList<>(out);
    }

    @Override
    public synchronized String read(String path) {
        needPower();
        DirMount d = holder(path);
        if (d == null) throw new LuaError("/" + path + tr(": Datei nicht gefunden"));
        return d.read(path);
    }

    @Override
    public synchronized long size(String path) {
        DirMount d = holder(path);
        return d == null ? 0 : d.size(path);
    }

    @Override
    public synchronized java.nio.file.@Nullable Path realPath(String path) {
        DirMount d = holder(path);
        return d == null ? null : d.realPath(path);
    }

    @Override
    public synchronized @Nullable PlayerRef author(String path) {
        DirMount d = holder(path);
        return d == null ? null : d.author(path);
    }

    /** Vor dem Schreiben gibt es die Datei noch nicht: Dann bekommen alle Platten den Vermerk. */
    @Override
    public synchronized void setAuthor(String path, PlayerRef who) {
        DirMount at = holder(path);
        for (DirMount d : at == null ? disks : List.of(at)) d.setAuthor(path, who);
    }

    @Override
    public boolean isReadOnly() {
        return false;
    }

    /** Vorhandene Dateien bleiben auf ihrer Platte, neue kommen auf die mit dem meisten Platz. */
    @Override
    public synchronized void write(String path, String content, boolean append) {
        DirMount d = holder(path);
        (d == null ? emptiest() : d).write(path, content, append);
    }

    @Override
    public synchronized void makeDir(String path) {
        if (!isDir(path)) emptiest().makeDir(path);
    }

    @Override
    public synchronized void delete(String path) {
        if (path.isEmpty()) throw new LuaError(tr("Zugriff verweigert"));
        needPower();
        for (DirMount d : disks) if (d.exists(path)) d.delete(path);   // Ordner können auf mehreren Platten liegen
    }

    @Override
    public synchronized long freeSpace() {
        long n = 0;
        for (DirMount d : disks) n += d.freeSpace();
        return n;
    }

    @Override
    public synchronized long capacity() {
        long n = 0;
        for (DirMount d : disks) n += d.capacity();
        return n;
    }
}
