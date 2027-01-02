package de.marcel1853.crazypc.computer;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.lua.LuaError;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/** Ein Ordner auf der echten Festplatte (im Weltordner), mit Größenbegrenzung. */
public final class DirMount implements FileSystem.Mount {
    private final Path root;
    private final long capacity;
    private long used = -1;
    private boolean readOnly;
    /** Wird bei jedem Lese-/Schreibzugriff aufgerufen (z. B. Zugriffs-LED am Laufwerk); läuft im Computer-Thread. */
    private final Runnable onAccess;

    public DirMount(Path root, long capacity) {
        this(root, capacity, () -> { });
    }

    public DirMount(Path root, long capacity, Runnable onAccess) {
        this.root = root;
        this.capacity = capacity;
        this.onAccess = onAccess;
    }

    /** Nur lesen, z. B. der Musikordner der Welt; legt den Ordner an, damit man ihn findet. */
    public static DirMount readOnly(Path root) {
        try {
            Files.createDirectories(root);
        } catch (IOException ignored) {
        }
        DirMount m = new DirMount(root, 0);
        m.readOnly = true;
        return m;
    }

    @Override
    public Path realPath(String path) {
        return real(path);
    }

    FileAuthors authors() {
        return FileAuthors.of(root);
    }

    @Override
    public de.marcel1853.crazypc.security.@org.jspecify.annotations.Nullable PlayerRef author(String path) {
        return readOnly ? null : authors().get(path);
    }

    @Override
    public void setAuthor(String path, de.marcel1853.crazypc.security.PlayerRef who) {
        if (!readOnly) authors().set(path, who);
    }

    private void checkWrite(String path) {
        if (readOnly) throw new LuaError("/" + path + tr(": Nur lesbar"));
    }

    private Path real(String path) {
        Path p;
        try {
            p = root.resolve(path).normalize();
        } catch (java.nio.file.InvalidPathException e) {   // unter Windows sind nicht alle Zeichen erlaubt
            throw new LuaError(tr("Ungültiger Pfad"));
        }
        if (!p.startsWith(root)) throw new LuaError(tr("Ungültiger Pfad"));
        return p;
    }

    private synchronized long used() {
        if (used < 0) {
            used = 0;
            if (Files.isDirectory(root)) {
                try (Stream<Path> s = Files.walk(root)) {
                    used = s.filter(Files::isRegularFile).mapToLong(p -> {
                        try {
                            return Files.size(p);
                        } catch (IOException e) {
                            return 0;
                        }
                    }).sum();
                } catch (IOException | UncheckedIOException e) {
                    used = 0;
                }
            }
        }
        return used;
    }

    @Override
    public boolean exists(String path) {
        return path.isEmpty() || Files.exists(real(path));
    }

    @Override
    public boolean isDir(String path) {
        return path.isEmpty() || Files.isDirectory(real(path));
    }

    @Override
    public List<String> list(String path) {
        Path p = real(path);
        List<String> out = new ArrayList<>();
        if (!Files.isDirectory(p)) return out;
        try (Stream<Path> s = Files.list(p)) {
            s.forEach(c -> out.add(c.getFileName().toString()));
        } catch (IOException | UncheckedIOException e) {
            throw new LuaError(tr("Lesefehler"));
        }
        return out;
    }

    @Override
    public String read(String path) {
        onAccess.run();
        try {
            return decode(load(path));
        } catch (IOException e) {
            throw new LuaError("/" + path + tr(": Lesefehler"));
        }
    }

    /**
     * Absichtlich kein Files.readAllBytes/write: Die brechen ab, wenn der Computer gerade ausgeschaltet wird (interrupt),
     * und beim Schreiben bliebe eine leere Datei zurück.
     */
    private byte[] load(String path) throws IOException {
        try (java.io.FileInputStream in = new java.io.FileInputStream(real(path).toFile())) {
            return in.readAllBytes();
        }
    }

    @Override
    public byte[] readBytes(String path) {
        onAccess.run();
        try {
            return load(path);
        } catch (IOException e) {
            throw new LuaError("/" + path + tr(": Lesefehler"));
        }
    }

    /** Dateien sind UTF-8; ältere Dateien (Latin-1) werden weiterhin richtig gelesen. */
    static String decode(byte[] bytes) {
        try {
            return StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
                    .onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT)
                    .decode(java.nio.ByteBuffer.wrap(bytes)).toString();
        } catch (java.nio.charset.CharacterCodingException e) {
            return new String(bytes, StandardCharsets.ISO_8859_1);
        }
    }

    @Override
    public long size(String path) {
        try {
            Path p = real(path);
            return Files.isDirectory(p) ? 0 : Files.size(p);
        } catch (IOException e) {
            return 0;
        }
    }

    @Override
    public boolean isReadOnly() {
        return readOnly;
    }

    @Override
    public void write(String path, String content, boolean append) {
        write(path, content.getBytes(StandardCharsets.UTF_8), append);
    }

    @Override
    public void writeBytes(String path, byte[] data) {
        write(path, data, false);
    }

    private synchronized void write(String path, byte[] data, boolean append) {
        checkWrite(path);
        onAccess.run();
        Path p = real(path);
        long old = Files.exists(p) ? size(path) : 0;
        long newSize = append ? old + data.length : data.length;
        if (used() - old + newSize > capacity) throw new LuaError(tr("Nicht genug Speicherplatz"));
        try {
            Files.createDirectories(p.getParent());
            try (java.io.FileOutputStream out = new java.io.FileOutputStream(p.toFile(), append)) {
                out.write(data);
            }
            used = used() - old + newSize;
        } catch (IOException e) {
            throw new LuaError("/" + path + tr(": Schreibfehler"));
        }
    }

    @Override
    public void makeDir(String path) {
        checkWrite(path);
        try {
            Files.createDirectories(real(path));
        } catch (IOException e) {
            throw new LuaError("/" + path + tr(": Schreibfehler"));
        }
    }

    @Override
    public synchronized boolean rename(String from, String to) {
        checkWrite(from);
        onAccess.run();
        try {
            Path p = real(to);
            Files.createDirectories(p.getParent());
            Files.move(real(from), p);
            authors().move(from, to);
            return true;
        } catch (IOException e) {
            throw new LuaError("/" + to + tr(": Schreibfehler"));
        }
    }

    @Override
    public synchronized void delete(String path) {
        checkWrite(path);
        onAccess.run();
        Path p = real(path);
        if (p.equals(root)) throw new LuaError(tr("Zugriff verweigert"));
        try (Stream<Path> s = Files.walk(p)) {
            for (Path c : s.sorted(java.util.Comparator.reverseOrder()).toList()) Files.deleteIfExists(c);
        } catch (IOException | UncheckedIOException e) {
            throw new LuaError("/" + path + tr(": Löschen fehlgeschlagen"));
        }
        used = -1;
        authors().remove(path);
    }

    @Override
    public long freeSpace() {
        return Math.max(0, capacity - used());
    }

    @Override
    public long capacity() {
        return capacity;
    }
}
