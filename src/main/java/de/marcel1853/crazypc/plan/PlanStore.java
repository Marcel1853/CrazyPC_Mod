package de.marcel1853.crazypc.plan;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.computer.Ids;
import de.marcel1853.crazypc.network.PlanPartPayload;
import net.minecraft.server.MinecraftServer;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Ablage der gedruckten Baupläne im Weltordner (crazypc/bauplaene). Der Name ist die Prüfsumme des Inhalts: Dasselbe Bauwerk
 * liegt nur einmal da, und ein Plan ändert sich nie, solange es noch ein Blatt davon gibt.
 */
public final class PlanStore {
    private PlanStore() {
    }

    private static final int CACHED = 8;
    private static final Map<String, BuildPlan> CACHE = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, BuildPlan> e) {
            return size() > CACHED;
        }
    };

    private static Path file(MinecraftServer server, String id) {
        return Ids.baseDir(server).resolve("bauplaene").resolve(id + ".schem");
    }

    /** Kennungen stehen auf Gegenständen und kommen auch von Spielern: nur echte lassen, nie einen Pfad. */
    public static boolean valid(String id) {
        return id.length() == 32 && id.chars().allMatch(c -> c >= '0' && c <= '9' || c >= 'a' && c <= 'f');
    }

    /** Legt den Plan ab und liefert seine Kennung. */
    public static synchronized String save(MinecraftServer server, BuildPlan plan) throws IOException {
        byte[] data = PlanWriter.write(plan);
        String id = UUID.nameUUIDFromBytes(data).toString().replace("-", "");
        Path file = file(server, id);
        if (!Files.exists(file)) {
            Files.createDirectories(file.getParent());
            Path fresh = file.resolveSibling(id + ".neu");   // erst daneben schreiben, damit nie ein halber Plan liegen bleibt
            Files.write(fresh, data);
            Files.move(fresh, file, StandardCopyOption.REPLACE_EXISTING);
        }
        CACHE.put(id, plan);
        return id;
    }

    /** Der Plan oder null, wenn es ihn nicht (mehr) gibt. */
    public static synchronized @Nullable BuildPlan load(MinecraftServer server, String id) {
        if (!valid(id)) return null;
        BuildPlan plan = CACHE.get(id);
        if (plan != null) return plan;
        Path file = file(server, id);
        if (!Files.exists(file)) return null;
        try {
            plan = PlanReader.read(Files.readAllBytes(file));
            CACHE.put(id, plan);
            return plan;
        } catch (IOException | PlanException e) {
            CrazyPC.LOGGER.warn("Bauplan {} nicht lesbar", id, e);
            return null;
        }
    }

    /** Stück der Datei für einen Spieler; total 0 = den Plan gibt es nicht. */
    static PlanPartPayload part(MinecraftServer server, String id, int index) {
        PlanPartPayload none = new PlanPartPayload(id, index, 0, new byte[0]);
        if (!valid(id) || !Files.exists(file(server, id))) return none;
        try (RandomAccessFile in = new RandomAccessFile(file(server, id).toFile(), "r")) {
            long from = (long) index * PlanDownloads.PART, size = in.length();
            if (from >= size || size > PlanReader.MAX_FILE) return none;
            byte[] data = new byte[(int) Math.min(PlanDownloads.PART, size - from)];
            in.seek(from);
            in.readFully(data);
            return new PlanPartPayload(id, index, (int) size, data);
        } catch (IOException e) {
            CrazyPC.LOGGER.warn("Bauplan {} nicht lesbar", id, e);
            return none;
        }
    }

    public static synchronized void forgetAll() {
        CACHE.clear();
    }
}
