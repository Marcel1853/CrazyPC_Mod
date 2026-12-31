package de.marcel1853.crazypc.client.plan;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.plan.PlanReader;
import net.minecraft.client.Minecraft;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/** Bauwerke auf dem PC des Spielers: eigener Ordner im Minecraft-Profil, dazu die Ordner von Litematica und WorldEdit. */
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
                for (Path p : (Iterable<Path>) s.filter(p -> PlanReader.isPlan(p.getFileName().toString()) && Files.isRegularFile(p)).limit(MAX_FILES - out.size())::iterator) {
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
