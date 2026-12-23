package de.marcel1853.crazypc.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiPredicate;

/**
 * Erweiterbare Blöcke (Server-Rack, Wassertank, Powercell): gleiche Blöcke, die sich berühren, bilden eine Gruppe.
 * Eine Gruppe darf höchstens {@link #MAX} Blöcke in jede Richtung messen.
 */
public final class Multiblock {
    private Multiblock() {
    }

    public static final int MAX = 10;

    /** Alle Blöcke der Gruppe ab start (höchstens MAX³); joins(a, b) sagt, ob zwei Zustände zusammengehören. */
    public static List<BlockPos> group(BlockGetter level, BlockPos start, BiPredicate<BlockState, BlockState> joins) {
        List<BlockPos> out = new ArrayList<>();
        BlockState first = level.getBlockState(start);
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> todo = new ArrayDeque<>();
        todo.add(start.immutable());
        seen.add(start.immutable());
        while (!todo.isEmpty() && out.size() < MAX * MAX * MAX) {
            BlockPos p = todo.poll();
            out.add(p);
            for (Direction d : Direction.values()) {
                BlockPos n = p.relative(d);
                if (!seen.contains(n) && joins.test(first, level.getBlockState(n))) {
                    seen.add(n);
                    todo.add(n);
                }
            }
        }
        return out;
    }

    /** Passt ein neuer Block an pos noch in die Grenze, mit allen Gruppen, an die er stößt? */
    public static boolean fits(BlockGetter level, BlockPos pos, BlockState placed, BiPredicate<BlockState, BlockState> joins) {
        int x0 = pos.getX(), y0 = pos.getY(), z0 = pos.getZ(), x1 = x0, y1 = y0, z1 = z0;
        Set<BlockPos> done = new HashSet<>();
        for (Direction d : Direction.values()) {
            BlockPos n = pos.relative(d);
            if (done.contains(n) || !joins.test(placed, level.getBlockState(n))) continue;
            for (BlockPos p : group(level, n, joins)) {
                done.add(p);
                x0 = Math.min(x0, p.getX());
                y0 = Math.min(y0, p.getY());
                z0 = Math.min(z0, p.getZ());
                x1 = Math.max(x1, p.getX());
                y1 = Math.max(y1, p.getY());
                z1 = Math.max(z1, p.getZ());
            }
        }
        return x1 - x0 < MAX && y1 - y0 < MAX && z1 - z0 < MAX;
    }

    /** Für die Modelle: Bit je Richtung (Direction.ordinal), wo KEIN Nachbar der Gruppe sitzt (Außenseite). */
    public static int outerSides(BlockGetter level, BlockPos pos, BlockState state, BiPredicate<BlockState, BlockState> joins) {
        int out = 0;
        for (Direction d : Direction.values()) {
            if (!joins.test(state, level.getBlockState(pos.relative(d)))) out |= 1 << d.ordinal();
        }
        return out;
    }
}
