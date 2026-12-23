package de.marcel1853.crazypc.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Serverwand: Racks, die sich berühren und in dieselbe Richtung schauen ({@link ServerRackBlock#joins}), zählen als
 * ein Server. Strom wird über die Wand ausgeglichen, Netz- und Wasseranschluss an einem Rack gelten für alle.
 * Die Gruppe wird zwischengespeichert, bis irgendwo ein Rack dazukommt oder wegfällt.
 */
public final class ServerWall {
    private ServerWall() {
    }

    private static long version = 1, cacheVersion;
    private static final Map<Level, Map<BlockPos, List<BlockPos>>> CACHE = new WeakHashMap<>();

    public static void invalidate() {
        version++;
    }

    /** Alle Racks der Wand (erstes = Leiter), mindestens das eigene. */
    public static List<BlockPos> members(Level level, BlockPos pos) {
        if (cacheVersion != version) {
            CACHE.clear();
            cacheVersion = version;
        }
        Map<BlockPos, List<BlockPos>> byPos = CACHE.computeIfAbsent(level, l -> new HashMap<>());
        List<BlockPos> g = byPos.get(pos);
        if (g != null) return g;
        g = List.copyOf(Multiblock.group(level, pos, ServerRackBlock::joins));
        if (g.isEmpty()) return List.of(pos.immutable());
        for (BlockPos p : g) byPos.put(p, g);
        return g;
    }

    /** Geladene Racks der Wand. */
    public static List<ServerRackBlockEntity> racks(Level level, BlockPos pos) {
        List<ServerRackBlockEntity> out = new ArrayList<>();
        for (BlockPos p : members(level, pos)) {
            if (level.isLoaded(p) && level.getBlockEntity(p) instanceof ServerRackBlockEntity r) out.add(r);
        }
        return out;
    }

    /** Nur der Leiter: Strom gleichmäßig auf alle Racks verteilen. */
    static void balance(Level level, BlockPos pos) {
        List<ServerRackBlockEntity> racks = racks(level, pos);
        if (racks.size() < 2) return;
        long total = 0;
        for (ServerRackBlockEntity r : racks) total += r.energy.getAmountAsInt();
        int each = (int) (total / racks.size());
        long rest = total - (long) each * racks.size();
        for (ServerRackBlockEntity r : racks) {
            int amount = each + (rest > 0 ? 1 : 0);
            if (rest > 0) rest--;
            if (r.energy.getAmountAsInt() != amount) r.energy.set(amount);
        }
    }
}
