package de.marcel1853.crazypc.computer;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

/** Vergibt fortlaufende IDs (Computer, Laufwerke) und kennt die Speicherordner im Weltordner. */
public final class Ids {
    private Ids() {
    }

    public static Path baseDir(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("crazypc").normalize();
    }

    public static Path driveDir(MinecraftServer server, int id) {
        return baseDir(server).resolve("drives").resolve(Integer.toString(id));
    }

    public static synchronized int next(MinecraftServer server, String kind) {
        Path file = baseDir(server).resolve("ids.properties");
        Properties p = new Properties();
        try {
            if (Files.exists(file)) {
                try (var in = Files.newInputStream(file)) {
                    p.load(in);
                }
            }
            int id = Integer.parseInt(p.getProperty(kind, "0"));
            // Ging die Datei verloren, dürfen neue Laufwerke nicht die Ordner der alten bekommen
            if (kind.equals("drive")) while (Files.exists(driveDir(server, id))) id++;
            p.setProperty(kind, Integer.toString(id + 1));
            Files.createDirectories(file.getParent());
            // Erst daneben schreiben, dann tauschen: Stürzt der Server mittendrin ab, bleibt die alte Datei ganz
            Path fresh = file.resolveSibling("ids.properties.neu");
            try (var out = Files.newOutputStream(fresh)) {
                p.store(out, "CrazyPC IDs");
            }
            try {
                Files.move(fresh, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(fresh, file, StandardCopyOption.REPLACE_EXISTING);
            }
            return id;
        } catch (IOException | NumberFormatException e) {
            throw new IllegalStateException("CrazyPC: IDs konnten nicht gespeichert werden", e);
        }
    }
}
