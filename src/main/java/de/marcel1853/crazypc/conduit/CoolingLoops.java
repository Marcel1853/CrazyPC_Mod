package de.marcel1853.crazypc.conduit;

import de.marcel1853.crazypc.block.PumpBlockEntity;
import de.marcel1853.crazypc.block.RadiatorBlock;
import de.marcel1853.crazypc.computer.ComputerHeat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Wasserkühlung: Pumpe(n), Radiator(en) und Wasserkühler in Computern bzw. Server-Blades, verbunden über
 * Wasserleitungen. Die Kühlleistung des Kreislaufs = Summe der Radiatoren (abhängig von Biom und Eis daneben),
 * begrenzt durch die Pumpen (je Pumpe höchstens 4 Radiatoren). Sie wird gleichmäßig auf alle Wasserkühler verteilt,
 * jeder Wasserkühler schafft höchstens {@link #MAX_PER_BLOCK}. Läuft eine Pumpe mit Kühlflüssigkeit, gilt beides × {@link #COOLANT}.
 */
public final class CoolingLoops {
    private CoolingLoops() {
    }

    /** Kühlleistung eines Radiators bei 20 °C Umgebung (Lüfter: 1,5). */
    public static final double PER_RADIATOR = 3.0;
    public static final int RADIATORS_PER_PUMP = 4;
    public static final double MAX_PER_BLOCK = 5.0;
    public static final double COOLANT = 1.5;

    /** Geräte mit Wasserkühlern (Computer, Server-Rack). */
    public interface WaterCooled {
        int waterBlocks();

        /** Blöcke, die zusammen als ein Gerät zählen (Serverwand); Leitung an einem davon reicht. */
        default java.util.List<BlockPos> coolingPositions(BlockPos self) {
            return java.util.List.of(self);
        }

        /** Gleicher Schlüssel = dasselbe Gerät, wird im Kreislauf nur einmal gezählt. */
        default Object coolingKey(BlockPos self) {
            return self;
        }
    }

    /** Ergebnis für die Anzeige und die Tests. */
    public record Status(int pumps, int runningPumps, int radiators, double capacity, int waterBlocks, boolean coolant) {
    }

    /** Alles, was über Wasserleitungen erreichbar ist. Durch Radiatoren (auch lange) fließt das Wasser hindurch. */
    private static java.util.Set<BlockPos> loop(Level level, java.util.List<BlockPos> starts) {
        java.util.Set<BlockPos> out = new java.util.LinkedHashSet<>();
        java.util.ArrayDeque<BlockPos> todo = new java.util.ArrayDeque<>();
        for (BlockPos s : starts) todo.addAll(RadiatorBlock.members(level, s));
        while (!todo.isEmpty()) {
            for (BlockPos p : WiredNetworks.reachable(level, todo.poll(), true)) {
                if (!out.add(p) || !(level.getBlockState(p).getBlock() instanceof RadiatorBlock)) continue;
                for (BlockPos m : RadiatorBlock.members(level, p)) {
                    out.add(m);
                    todo.add(m);
                }
            }
        }
        return out;
    }

    /** Kreislauf an der Stelle pos auswerten; ownBlocks = Wasserkühler des fragenden Geräts selbst. */
    public static Status status(Level level, BlockPos pos, int ownBlocks) {
        int pumps = 0, running = 0, radiators = 0, blocks = ownBlocks;
        boolean coolant = false;
        double radiatorPower = 0;
        java.util.Set<Object> counted = new java.util.HashSet<>();
        java.util.List<BlockPos> self = java.util.List.of(pos);
        if (level.getBlockEntity(pos) instanceof WaterCooled own) {
            self = own.coolingPositions(pos);
            counted.add(own.coolingKey(pos));
        }
        java.util.Set<BlockPos> reach = loop(level, self);
        reach.removeAll(self);
        if (level.getBlockEntity(pos) instanceof PumpBlockEntity) reach.add(pos);
        else if (level.getBlockState(pos).getBlock() instanceof RadiatorBlock) reach.addAll(RadiatorBlock.members(level, pos));
        for (BlockPos p : reach) {
            BlockEntity be = level.getBlockEntity(p);
            BlockState st = level.getBlockState(p);
            if (be instanceof PumpBlockEntity pump) {
                pumps++;
                if (pump.isRunning()) running++;
                if (pump.usesCoolant()) coolant = true;
            } else if (st.getBlock() instanceof RadiatorBlock) {
                radiators++;
                radiatorPower += radiatorPower(level, p);
            } else if (be instanceof WaterCooled w && counted.add(w.coolingKey(p))) {
                blocks += w.waterBlocks();
            }
        }
        double capacity = Math.min(radiatorPower, running * RADIATORS_PER_PUMP * PER_RADIATOR) * (coolant ? COOLANT : 1);
        return new Status(pumps, running, radiators, capacity, blocks, coolant);
    }

    /** Kühlleistung pro Wasserkühler für ein Gerät an pos (0, wenn kein laufender Kreislauf dranhängt). */
    public static double coolingPerBlock(Level level, BlockPos pos, int ownBlocks) {
        if (ownBlocks <= 0) return 0;
        Status s = status(level, pos, ownBlocks);
        if (s.capacity() <= 0) return 0;
        return Math.min(MAX_PER_BLOCK * (s.coolant() ? COOLANT : 1), s.capacity() / Math.max(1, s.waterBlocks()));
    }

    /** Ein Radiator kühlt in kaltem Klima besser, in heißem schlechter; Eis oder Schnee daneben hilft. */
    public static double radiatorPower(Level level, BlockPos pos) {
        double ambient = ComputerHeat.ambient(level, pos);
        double factor = Math.max(0.4, Math.min(1.6, 1.0 + (ComputerHeat.AMBIENT - ambient) / 30.0));
        double ice = 0;
        for (Direction d : Direction.values()) {
            BlockState s = level.getBlockState(pos.relative(d));
            if (s.is(Blocks.BLUE_ICE) || s.is(Blocks.PACKED_ICE)) ice += 0.35;
            else if (s.is(Blocks.ICE) || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.POWDER_SNOW)) ice += 0.2;
        }
        return PER_RADIATOR * (factor + Math.min(0.6, ice));
    }

    /** Hängt an pos ein Wasserkühler-Verbraucher (für die Pumpe: nur laufen, wenn es etwas zu kühlen gibt)? */
    public static boolean hasConsumers(Level level, BlockPos pos) {   // Rack meldet die Kühler der ganzen Wand
        for (BlockPos p : loop(level, java.util.List.of(pos))) {
            if (level.getBlockEntity(p) instanceof WaterCooled w && w.waterBlocks() > 0) return true;
        }
        return false;
    }
}
