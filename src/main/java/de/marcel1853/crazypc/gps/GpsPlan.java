package de.marcel1853.crazypc.gps;

import de.marcel1853.crazypc.core.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** Bauplan der GPS-Bodenstation. Alle Stellen sind relativ zur Mitte des Fundaments (y = 0). */
public final class GpsPlan {
    private GpsPlan() {
    }

    public enum Part {
        FOUNDATION("Fundament", ModBlocks.GPS_FOUNDATION), PORT("Anschlussblock", ModBlocks.GPS_PORT), CLOCK("Atomuhr", ModBlocks.GPS_CLOCK),
        AMPLIFIER("Signalverstärker", ModBlocks.GPS_AMPLIFIER), RAIL("Stromschiene", ModBlocks.GPS_RAIL), MAST("Mastteil", ModBlocks.GPS_MAST),
        HEAD("Drehkopf", ModBlocks.GPS_HEAD), SEGMENT("Schüsselsegment", ModBlocks.GPS_SEGMENT);

        public final String label;
        private final Supplier<? extends Block> block;

        Part(String label, Supplier<? extends Block> block) {
            this.label = label;
            this.block = block;
        }

        public Block block() {
            return block.get();
        }
    }

    /** Eine Stelle im Bauplan; axis nur bei Mastteilen. */
    public record Spot(BlockPos at, Part part, Direction.@Nullable Axis axis) {
        public boolean fits(BlockState s) {
            if (part == Part.FOUNDATION) return isFloor(s);
            return s.is(part.block()) && (axis == null || s.getValue(RotatedPillarBlock.AXIS) == axis);
        }

        public BlockState state() {
            BlockState s = part.block().defaultBlockState();
            return axis == null ? s : s.setValue(RotatedPillarBlock.AXIS, axis);
        }
    }

    /** Halbe Breite des Fundaments, Höhe von Drehkopf und Schüssel, Stelle des zweiten Verstärkers (darf fehlen). */
    public static final int RADIUS = 3, HEAD_Y = 11, DISH_Y = 12;
    public static final BlockPos SECOND_AMPLIFIER = new BlockPos(0, 3, 0);
    public static final List<Spot> SPOTS = spots();

    private static List<Spot> spots() {
        List<Spot> out = new ArrayList<>();
        for (int x = -RADIUS; x <= RADIUS; x++) for (int z = -RADIUS; z <= RADIUS; z++) add(out, x, 0, z, Part.FOUNDATION, null);
        add(out, 0, 1, 0, Part.CLOCK, null);
        for (int y = 2; y <= 3; y++) add(out, 0, y, 0, Part.AMPLIFIER, null);
        for (int y = 4; y <= 10; y++) add(out, 0, y, 0, Part.RAIL, null);
        for (int y = 1; y <= 10; y++) for (int x = -1; x <= 1; x += 2) for (int z = -1; z <= 1; z += 2) add(out, x, y, z, Part.MAST, Direction.Axis.Y);
        for (int y = 4; y <= 10; y += 3) for (int i = -1; i <= 1; i += 2) {
            add(out, 0, y, i, Part.MAST, Direction.Axis.X);
            add(out, i, y, 0, Part.MAST, Direction.Axis.Z);
        }
        add(out, 0, HEAD_Y, 0, Part.HEAD, null);
        for (int z = -RADIUS; z <= RADIUS; z++) {
            int half = Math.min(RADIUS, 4 - Math.abs(z));   // Reihen mit 3, 5, 7, 7, 7, 5, 3 Segmenten
            for (int x = -half; x <= half; x++) add(out, x, DISH_Y, z, Part.SEGMENT, null);
        }
        return List.copyOf(out);
    }

    private static void add(List<Spot> out, int x, int y, int z, Part part, Direction.@Nullable Axis axis) {
        out.add(new Spot(new BlockPos(x, y, z), part, axis));
    }

    /** Fundament oder Anschlussblock: beides zählt als Boden. */
    public static boolean isFloor(BlockState s) {
        return s.is(ModBlocks.GPS_FOUNDATION.get()) || s.is(ModBlocks.GPS_PORT.get());
    }

    /**
     * Mitte des Fundaments, auf dem das Steuerpult steht. Steht die Atomuhr schon, ist sie die Mitte; sonst zählt, wo
     * am meisten Fundament liegt, und ganz ohne Fundament kommt die Station hinter das Pult.
     */
    public static BlockPos center(BlockGetter level, BlockPos console, Direction facing) {
        BlockPos floor = console.below(), behind = floor.relative(facing.getOpposite(), RADIUS), best = behind;
        int most = Integer.MIN_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(floor.offset(-RADIUS, 0, -RADIUS), floor.offset(RADIUS, 0, RADIUS))) {
            int dx = Math.abs(p.getX() - console.getX()), dz = Math.abs(p.getZ() - console.getZ());
            if (dx == dz && dx <= 1) continue;   // dort stehen Atomuhr und Mast
            int score = level.getBlockState(p.above()).is(ModBlocks.GPS_CLOCK.get()) ? 100_000 : 0;
            for (BlockPos q : BlockPos.betweenClosed(p.offset(-RADIUS, 0, -RADIUS), p.offset(RADIUS, 0, RADIUS))) if (isFloor(level.getBlockState(q))) score += 100;
            score -= p.distManhattan(behind);
            if (score > most) {
                most = score;
                best = p.immutable();
            }
        }
        return best;
    }

    /** Was an dieser Mitte steht: fehlende Teile, Zahl der Verstärker und Anschlussblöcke. */
    public record Check(Map<Part, Integer> missing, int amplifiers, List<BlockPos> ports) {
        public boolean complete() {
            return missing.isEmpty();
        }
    }

    public static Check check(BlockGetter level, BlockPos center) {
        Map<Part, Integer> missing = new EnumMap<>(Part.class);
        List<BlockPos> ports = new ArrayList<>();
        int amplifiers = 0;
        for (Spot s : SPOTS) {
            BlockPos p = center.offset(s.at);
            BlockState st = level.getBlockState(p);
            boolean fits = s.fits(st);
            if (st.is(ModBlocks.GPS_PORT.get()) && fits) ports.add(p);
            if (fits && s.part == Part.AMPLIFIER) amplifiers++;
            if (!fits && !s.at.equals(SECOND_AMPLIFIER)) missing.merge(s.part, 1, Integer::sum);
        }
        if (ports.isEmpty()) missing.put(Part.PORT, 1);
        return new Check(missing, amplifiers, ports);
    }
}
