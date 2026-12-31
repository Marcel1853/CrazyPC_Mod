package de.marcel1853.crazypc.client.plan;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.plan.PlanReader;
import net.minecraft.client.Minecraft;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/** Bauwerke auf dem PC des Spielers: eigener Ordner im Minecraft-Profil, dazu die Ordner von Litematica, Create und WorldEdit. */
public final class PlanFolder {
    private PlanFolder() {
    }

    public static final String NAME = "crazypc_bauplaene";
    private static final String[] FOLDERS = {NAME, "schematics", "config/worldedit/schematics"};
    private static final int MAX_FILES = 500, DEPTH = 4;

    public record Entry(Path path, String file, long size) {
        /** Dateiname ohne Endung. */
        public String title() {
            return file.substring(0, file.lastIndexOf('.'));
        }
    }

    private static Path base() {
        return Minecraft.getInstance().gameDirectory.toPath();
    }

    /** Der eigene Ordner; wird bei Bedarf angelegt. */
    public static Path dir() throws IOException {
        return Files.createDirectories(base().resolve(NAME));
    }

    /** Speichert ein Bauwerk im eigenen Ordner und liefert seinen Namen. Vorhandene Dateien bleiben, dann kommt eine Zahl dahinter. */
    static String save(String title, byte[] data) throws IOException {
        String clean = title.replaceAll("[\\\\/:*?\"<>|§\\p{Cntrl}]", "-").strip().replaceAll("^\\.+|[. ]+$", ""), name = clean.isEmpty() ? "Bauwerk" : clean;
        for (int i = 2; ; i++) {
            try {
                Files.write(dir().resolve(name + ".schem"), data, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
                return name;
            } catch (FileAlreadyExistsException e) {
                if (i > 999) throw e;
                name = (clean.isEmpty() ? "Bauwerk" : clean) + " (" + i + ")";
            }
        }
    }

    /** Alle Bauwerke, nach Namen sortiert. */
    public static List<Entry> list() {
        List<Entry> out = new ArrayList<>();
        try {
            dir();
        } catch (IOException e) {
            CrazyPC.LOGGER.warn("Ordner {} lässt sich nicht anlegen", NAME, e);
        }
        for (String f : FOLDERS) {
            Path dir = base().resolve(f);
            if (!Files.isDirectory(dir)) continue;
            try (Stream<Path> s = Files.walk(dir, DEPTH)) {
                for (Path p : (Iterable<Path>) s.filter(p -> !dir.relativize(p).startsWith("uploaded")   // Kopien, die Create beim Hochladen anlegt
                        && PlanReader.isPlan(p.getFileName().toString()) && Files.isRegularFile(p)).limit(MAX_FILES - out.size())::iterator) {
                    out.add(new Entry(p, p.getFileName().toString(), Files.size(p)));
                }
            } catch (IOException | UncheckedIOException e) {
                CrazyPC.LOGGER.warn("Ordner {} ist nicht lesbar", f, e);
            }
        }
        out.sort(Comparator.comparing(Entry::file, String.CASE_INSENSITIVE_ORDER));
        return out;
    }
}
