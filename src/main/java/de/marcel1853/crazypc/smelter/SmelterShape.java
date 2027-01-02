package de.marcel1853.crazypc.smelter;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Der Würfel aus 2 × 2 × 2 Blöcken. Zellen zählen 1 bis 8: 1 + x + 2y + 4z, von vorn gesehen ist x = 0 rechts, z = 0 ist vorn.
 * Der Ofenkern sitzt unten vorn, links oder rechts. Alle anderen Blöcke sind Wände derselben Stufe, eine davon darf der Anschluss sein.
 */
public final class SmelterShape {
    public static final int CELLS = 8;

    private SmelterShape() {
    }

    /** found = passende Blöcke samt Kern; cells = Stellen der Zellen 1 bis 8. */
    public record Plan(BlockPos[] cells, int found, int ports, @Nullable BlockPos port, boolean loaded) {
        boolean complete(SmelterTier tier) {
            return loaded && found == CELLS && ports <= 1 && (ports == 1 || tier.burns());
        }
    }

    static int bit(int cell, Direction.Axis axis) {
        int i = cell - 1;
        return switch (axis) {
            case X -> i & 1;
            case Y -> i >> 1 & 1;
            case Z -> i >> 2 & 1;
        };
    }

    /** Erste Zelle eines Würfels, dessen Zelle cell an pos liegt. */
    private static BlockPos origin(BlockPos pos, Direction facing, int cell) {
        return pos.relative(facing.getClockWise(), -bit(cell, Direction.Axis.X)).below(bit(cell, Direction.Axis.Y))
                .relative(facing, bit(cell, Direction.Axis.Z));
    }

    public static BlockPos at(BlockPos origin, Direction facing, int cell) {
        return origin.relative(facing.getClockWise(), bit(cell, Direction.Axis.X)).above(bit(cell, Direction.Axis.Y))
                .relative(facing, -bit(cell, Direction.Axis.Z));
    }

    /** Zelle des Nachbarn in Richtung d oder 0, wenn dort die Außenseite ist. */
    static int next(int cell, Direction facing, Direction d) {
        Direction.Axis axis = d.getAxis() == Direction.Axis.Y ? Direction.Axis.Y : d.getAxis() == facing.getAxis() ? Direction.Axis.Z : Direction.Axis.X;
        boolean plus = d == Direction.UP || d == facing.getOpposite() || d == facing.getClockWise();
        int step = axis == Direction.Axis.X ? 1 : axis == Direction.Axis.Y ? 2 : 4;
        return bit(cell, axis) == (plus ? 1 : 0) ? 0 : cell + (plus ? step : -step);
    }

    /** Die bessere der beiden Möglichkeiten: Kern rechts oder links. */
    static Plan find(Level level, BlockPos core, BlockState state) {
        Plan a = plan(level, core, state, 1);
        if (a.found == CELLS) return a;
        Plan b = plan(level, core, state, 2);
        return b.found > a.found ? b : a;
    }

    private static Plan plan(Level level, BlockPos core, BlockState state, int cell) {
        Direction facing = state.getValue(SmelterBlock.FACING);
        SmelterTier tier = ((SmelterBlock) state.getBlock()).tier;
        BlockPos origin = origin(core, facing, cell), port = null;
        BlockPos[] cells = new BlockPos[CELLS];
        int found = 0, ports = 0;
        boolean loaded = true;
        for (int i = 1; i <= CELLS; i++) {
            BlockPos p = cells[i - 1] = at(origin, facing, i);
            if (!level.isLoaded(p)) {
                loaded = false;
                continue;
            }
            BlockState s = level.getBlockState(p);
            if (!(s.getBlock() instanceof SmelterBlock b) || b.tier != tier || (b.part == SmelterBlock.Part.CORE) != (i == cell)) continue;
            int now = s.getValue(SmelterBlock.CELL);
            if (now != 0 && (now != i || s.getValue(SmelterBlock.FACING) != facing)) continue;   // gehört zu einem anderen Ofen
            found++;
            if (b.part == SmelterBlock.Part.PORT) {
                ports++;
                port = p;
            }
        }
        return new Plan(cells, found, ports, port, loaded);
    }

    /** Ofenkern des fertigen Ofens, zu dem dieser Block gehört. */
    public static @Nullable SmelterBlockEntity core(Level level, BlockPos pos, BlockState state) {
        int cell = state.getValue(SmelterBlock.CELL);
        if (cell == 0) return null;
        Direction facing = state.getValue(SmelterBlock.FACING);
        BlockPos origin = origin(pos, facing, cell);
        for (int i = 1; i <= 2; i++) {
            BlockPos p = at(origin, facing, i);
            if (level.isLoaded(p) && level.getBlockEntity(p) instanceof SmelterBlockEntity be && be.formed()) return be;
        }
        return null;
    }
}
