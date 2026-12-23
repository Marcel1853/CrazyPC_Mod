package de.marcel1853.crazypc.computer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Hitzemodell: Temperatur nähert sich Umgebung + 100 · Wärme / Kühlung an.
 * Kühlung = 0,5 (Grund) + eingebaute Lüfter/Kühlkörper/Wasserkühler + Umgebung (Wasser, Eis, Schnee).
 * Die Umgebungstemperatur hängt vom Biom ab: gemäßigt 20 °C, Wüste ≈ 38 °C, Schnee ≈ 8 °C, Nether noch heißer.
 */
public final class ComputerHeat {
    private ComputerHeat() {
    }

    public static final double AMBIENT = 20.0;
    public static final double BASE_COOLING = 0.5;
    public static final double WARN_TEMP = 90.0;
    public static final double DAMAGE_TEMP = 110.0;

    /** Kühlung bzw. Erwärmung durch angrenzende Blöcke: {Kühlung, zusätzliche Wärme}. */
    public static double[] environment(Level level, BlockPos pos) {
        double cool = 0, heat = 0;
        for (Direction d : Direction.values()) {
            BlockPos p = pos.relative(d);
            BlockState s = level.getBlockState(p);
            if (s.is(Blocks.BLUE_ICE)) cool += 1.6;
            else if (s.is(Blocks.PACKED_ICE)) cool += 1.2;
            else if (s.is(Blocks.ICE)) cool += 0.8;
            else if (s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.POWDER_SNOW)) cool += 0.4;
            else if (s.getFluidState().is(FluidTags.WATER)) cool += 0.5;
            else if (s.getFluidState().is(FluidTags.LAVA)) heat += 0.6;
            else if (s.is(Blocks.MAGMA_BLOCK) || s.is(Blocks.FIRE) || s.is(Blocks.CAMPFIRE)) heat += 0.3;
        }
        return new double[]{cool, heat};
    }

    /** Umgebungstemperatur in °C an einer Stelle (nach Biom und Dimension). */
    public static double ambient(Level level, BlockPos pos) {
        float t = level.getBiome(pos).value().getBaseTemperature();
        double c;
        if (t > 0.9f) c = AMBIENT + (t - 0.9) * 16.0;          // warm: Savanne ≈ 34 °C, Wüste ≈ 38 °C
        else if (t < 0.5f) c = AMBIENT - (0.5 - t) * 24.0;     // kalt: Taiga ≈ 13 °C, Schneeebene ≈ 8 °C
        else c = AMBIENT;                                      // gemäßigt
        if (level.dimension() == Level.NETHER) c += 12.0;
        return Math.round(c * 10) / 10.0;
    }

    /** Ein Tick: neue Temperatur. */
    public static double step(double temp, double heatGen, double cooling, double ambient) {
        return temp + heatGen - cooling * (temp - ambient) / 100.0;
    }

    /** Ein Tick bei 20 °C Umgebung. */
    public static double step(double temp, double heatGen, double cooling) {
        return step(temp, heatGen, cooling, AMBIENT);
    }
}
