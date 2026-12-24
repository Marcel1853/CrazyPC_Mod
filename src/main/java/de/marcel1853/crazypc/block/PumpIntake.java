package de.marcel1853.crazypc.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

/**
 * Ansaugseite der Pumpe: holt Eimer für Eimer aus der Welt. Wasser geht nie aus und bleibt stehen; Lava und alles andere
 * wird wirklich abgepumpt – die entferntesten Quellen zuerst, damit der See bis zuletzt an der Pumpe hängt.
 */
final class PumpIntake {
    /** So weit (Blöcke je Richtung) und so viele Blöcke sucht die Pumpe einen See ab. */
    private static final int RANGE = 16, LIMIT = 2048;

    private final ArrayDeque<BlockPos> sources = new ArrayDeque<>();
    private Fluid searched = Fluids.EMPTY;

    private static Fluid at(Level level, BlockPos pos) {
        if (!level.isLoaded(pos)) return Fluids.EMPTY;
        Fluid f = level.getFluidState(pos).getType();
        return f instanceof FlowingFluid flowing ? flowing.getSource() : f;
    }

    /** Flüssigkeit direkt an der Pumpe; wanted = nur diese (EMPTY: irgendeine). */
    static Fluid beside(Level level, BlockPos pump, Fluid wanted) {
        for (Direction d : Direction.values()) {
            Fluid f = at(level, pump.relative(d));
            if (f != Fluids.EMPTY && (wanted == Fluids.EMPTY || f == wanted)) return f;
        }
        return Fluids.EMPTY;
    }

    /** Nimmt einen Eimer aus der Welt; false, wenn keine Quelle mehr erreichbar ist. */
    boolean take(Level level, BlockPos pump, Fluid fluid) {
        if (fluid == Fluids.WATER) return true;
        if (searched != fluid || sources.isEmpty()) search(level, pump, fluid);
        while (!sources.isEmpty()) {
            BlockPos p = sources.removeLast();
            if (at(level, p) != fluid || !source(level, p)) continue;
            level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            level.gameEvent(null, GameEvent.FLUID_PICKUP, p);
            return true;
        }
        return false;
    }

    private static boolean source(Level level, BlockPos p) {
        FluidState f = level.getFluidState(p);
        return f.isSource() && level.getBlockState(p).getBlock() instanceof LiquidBlock;
    }

    private void search(Level level, BlockPos pump, Fluid fluid) {
        sources.clear();
        searched = fluid;
        ArrayDeque<BlockPos> todo = new ArrayDeque<>();
        Set<BlockPos> seen = new HashSet<>();
        todo.add(pump);
        seen.add(pump);
        while (!todo.isEmpty() && seen.size() < LIMIT) {
            BlockPos p = todo.poll();
            for (Direction d : Direction.values()) {
                BlockPos n = p.relative(d);
                if (Math.abs(n.getX() - pump.getX()) > RANGE || Math.abs(n.getY() - pump.getY()) > RANGE || Math.abs(n.getZ() - pump.getZ()) > RANGE) continue;
                if (at(level, n) != fluid || !seen.add(n)) continue;
                todo.add(n);
                if (source(level, n)) sources.add(n);
            }
        }
    }
}
