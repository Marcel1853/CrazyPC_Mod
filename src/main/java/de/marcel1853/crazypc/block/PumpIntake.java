package de.marcel1853.crazypc.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

/**
 * Ansaugseite der Pumpe: holt Eimer für Eimer aus der Welt. Die Quellen verschwinden dabei wirklich, die entferntesten
 * zuerst, damit der See bis zuletzt an der Pumpe hängt. Nur eine endlose Wasserquelle (Regel wie in Minecraft) bleibt stehen.
 */
final class PumpIntake {
    /** So weit (Blöcke je Richtung) und so viele Blöcke sucht die Pumpe einen See ab. */
    private static final int RANGE = 16, LIMIT = 2048;

    private final ArrayDeque<BlockPos> sources = new ArrayDeque<>();
    private Fluid searched = Fluids.EMPTY;
    private @Nullable BlockPos endless;   // zuletzt gefundene endlose Quelle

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
    boolean take(ServerLevel level, BlockPos pump, Fluid fluid) {
        if (endless(level, pump, fluid)) return true;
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

    /** Hängt an der Pumpe eine endlose Quelle? Die bleibt beim Pumpen einfach stehen. */
    boolean endless(ServerLevel level, BlockPos pump, Fluid fluid) {
        if (fluid != Fluids.WATER) return false;
        if (endless != null && refills(level, endless)) return true;
        endless = null;
        if (searched != fluid || sources.isEmpty()) search(level, pump, fluid);
        return endless != null;
    }

    /** Würde Minecraft diese Wasserquelle von selbst nachfüllen? Dafür braucht sie zwei Quellen daneben und festen Boden oder Wasser darunter. */
    private static boolean refills(ServerLevel level, BlockPos p) {
        if (!level.getGameRules().getBoolean(GameRules.RULE_WATER_SOURCE_CONVERSION) || at(level, p) != Fluids.WATER || !level.getFluidState(p).isSource()) return false;
        int near = 0;
        for (Direction d : Direction.Plane.HORIZONTAL) if (at(level, p.relative(d)) == Fluids.WATER && level.getFluidState(p.relative(d)).isSource()) near++;
        BlockPos below = p.below();
        return near >= 2 && (level.getBlockState(below).isSolid() || at(level, below) == Fluids.WATER && level.getFluidState(below).isSource());
    }

    private static boolean source(Level level, BlockPos p) {
        FluidState f = level.getFluidState(p);
        return f.isSource() && level.getBlockState(p).getBlock() instanceof LiquidBlock;
    }

    private void search(ServerLevel level, BlockPos pump, Fluid fluid) {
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
                if (fluid == Fluids.WATER && refills(level, n)) {
                    endless = n;
                    return;
                }
                if (source(level, n)) sources.add(n);
            }
        }
    }
}
