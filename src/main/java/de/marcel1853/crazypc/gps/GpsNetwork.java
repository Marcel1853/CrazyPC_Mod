package de.marcel1853.crazypc.gps;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.enet.EnetNetwork;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/** Alle geladenen GPS-Stationen und die Ortung. Je mehr Stationen man empfängt, desto genauer die Position. */
public final class GpsNetwork {
    /** Höchster Fehler in Blöcken mit einer, zwei und drei Stationen. */
    private static final int[] ERROR = {50, 10, 0};
    /** In einem Feld dieser Größe bleibt der Fehler gleich, sonst ließe er sich durch Mitteln herausrechnen. */
    private static final int FIELD = 64;
    private static final Map<ResourceKey<Level>, Set<GpsConsoleBlockEntity>> STATIONS = new ConcurrentHashMap<>();

    private GpsNetwork() {
    }

    /** Ergebnis einer Ortung; {@code error} = höchstens so viele Blöcke daneben. */
    public record Fix(int x, int y, int z, int error, int stations) {
    }

    static void add(GpsConsoleBlockEntity s, ServerLevel level) {
        STATIONS.computeIfAbsent(level.dimension(), k -> ConcurrentHashMap.newKeySet()).add(s);
    }

    static void remove(GpsConsoleBlockEntity s, ServerLevel level) {
        STATIONS.getOrDefault(level.dimension(), Set.of()).remove(s);
    }

    /** Position bestimmen; null = kein Empfang. */
    public static @Nullable Fix locate(ServerLevel level, Vec3 at, Predicate<GpsConsoleBlockEntity> usable) {
        int n = 0;
        long seed = Mth.getSeed(Mth.floor(at.x) / FIELD, 0, Mth.floor(at.z) / FIELD);
        for (GpsConsoleBlockEntity s : STATIONS.getOrDefault(level.dimension(), Set.of())) {
            if (s.isRemoved() || !s.isRunning() || !inRange(s, at) || !usable.test(s)) continue;
            n++;
            seed += s.getBlockPos().asLong() * 31;
        }
        return n == 0 ? null : fix(at, n, seed);
    }

    /** Die echte Stelle, je nach Zahl der Stationen verschoben. */
    public static Fix fix(Vec3 at, int stations, long seed) {
        int error = ERROR[Math.min(stations, ERROR.length) - 1];
        Random r = new Random(seed * 0x9E3779B97F4A7C15L);
        double turn = r.nextDouble() * Math.PI * 2, far = error * (0.4 + 0.5 * r.nextDouble()), up = error * 0.3 * (r.nextDouble() * 2 - 1);
        return new Fix(Mth.floor(at.x + Math.cos(turn) * far), Mth.floor(at.y + up), Mth.floor(at.z + Math.sin(turn) * far), error, stations);
    }

    private static boolean inRange(GpsConsoleBlockEntity s, Vec3 at) {
        double dx = s.getBlockPos().getX() + 0.5 - at.x, dz = s.getBlockPos().getZ() + 0.5 - at.z, r = s.range();
        return dx * dx + dz * dz <= r * r;
    }

    /** Ein Computer empfängt offene Stationen, seine eigene am Kabel und die mit der Netz-ID eines seiner Funkgeräte. */
    public static @Nullable Fix locate(Computer c) {
        return c.host.getLevel() instanceof ServerLevel level ? locate(level, Vec3.atCenterOf(c.host.getBlockPos()), s -> usable(s, c)) : null;
    }

    static boolean usable(GpsConsoleBlockEntity s, Computer c) {
        return s.net().isEmpty() || s.hasComputer(c) || EnetNetwork.radiosOf(c).stream().anyMatch(r -> r.net().equals(s.net()));
    }
}
