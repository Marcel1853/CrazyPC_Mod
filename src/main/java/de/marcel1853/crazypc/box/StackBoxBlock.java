package de.marcel1853.crazypc.box;

import de.marcel1853.crazypc.block.MonitorBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Boxen, die sich aneinandergesetzt zu einer großen verbinden (Standbox, Soundbar, Line-Array, Bühnenboxen). Der
 * Verbund ist immer ein Rechteck und steckt ganz im Blockzustand: up/down/left/right = dort geht er weiter (links und
 * rechts aus Sicht des Betrachters). Ursprung ist unten links.
 */
public class StackBoxBlock extends BoxBlock {
    public static final BooleanProperty UP = BlockStateProperties.UP, DOWN = BlockStateProperties.DOWN,
            LEFT = BooleanProperty.create("left"), RIGHT = BooleanProperty.create("right");
    /** So viele zusammenhängende Blöcke werden höchstens betrachtet. */
    private static final int LIMIT = 256;

    public StackBoxBlock(Properties properties, BoxKind kind) {
        super(properties, kind);
        registerDefaultState(defaultBlockState().setValue(UP, false).setValue(DOWN, false).setValue(LEFT, false).setValue(RIGHT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(UP, DOWN, LEFT, RIGHT);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        super.onPlace(state, level, pos, old, moved);
        if (!level.isClientSide() && !old.is(this)) reform(level, pos, null);
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        super.affectNeighborsAfterRemoval(state, level, pos, moved);
        Direction right = MonitorBlockEntity.rightOf(state.getValue(FACING));
        for (BlockPos n : List.of(pos.above(), pos.below(), pos.relative(right), pos.relative(right.getOpposite()))) reform(level, n, pos);
    }

    /** Ursprung (unten links) und alle Blöcke des Verbunds, zeilenweise von unten. */
    public static List<BlockPos> members(Level level, BlockPos pos, BlockState state) {
        if (!(state.getBlock() instanceof StackBoxBlock b)) return List.of(pos);
        Direction right = MonitorBlockEntity.rightOf(state.getValue(FACING));
        BlockPos o = b.walk(level, b.walk(level, pos, LEFT, right.getOpposite(), b.boxKind().width), DOWN, Direction.DOWN, b.boxKind().height);
        int w = b.count(level, o, RIGHT, right, b.boxKind().width), h = b.count(level, o, UP, Direction.UP, b.boxKind().height);
        List<BlockPos> out = new ArrayList<>();
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) out.add(o.above(y).relative(right, x));
        return out;
    }

    private BlockPos walk(Level level, BlockPos p, BooleanProperty on, Direction d, int max) {
        return p.relative(d, count(level, p, on, d, max) - 1);
    }

    /** Blöcke ab p in Richtung d, die der Zustand als verbunden angibt (mit p selbst). */
    private int count(Level level, BlockPos p, BooleanProperty on, Direction d, int max) {
        int n = 1;
        while (n < max && level.getBlockState(p.relative(d, n - 1)) instanceof BlockState s && s.is(this) && s.getValue(on)
                && level.getBlockState(p.relative(d, n)).is(this)) n++;
        return n;
    }

    /** Verbünde rund um start neu bilden, ohne den Block excluded (der gerade abgebaut wird). */
    static void reform(Level level, BlockPos start, @Nullable BlockPos excluded) {
        BlockState first = level.getBlockState(start);
        if (start.equals(excluded) || !(first.getBlock() instanceof StackBoxBlock block)) return;
        BoxKind kind = block.boxKind();
        Direction facing = first.getValue(FACING), right = MonitorBlockEntity.rightOf(facing);
        Set<BlockPos> open = new HashSet<>();
        ArrayDeque<BlockPos> todo = new ArrayDeque<>(List.of(start));
        while (!todo.isEmpty() && open.size() < LIMIT) {
            BlockPos p = todo.poll();
            if (!level.isLoaded(p)) return;   // Rest liegt im Ungeladenen: lassen, wie es ist
            BlockState s = level.getBlockState(p);
            if (p.equals(excluded) || !s.is(block) || s.getValue(FACING) != facing || !open.add(p.immutable())) continue;
            if (kind.height > 1) todo.addAll(List.of(p.above(), p.below()));
            if (kind.width > 1) todo.addAll(List.of(p.relative(right), p.relative(right.getOpposite())));
        }
        List<BlockPos> sorted = new ArrayList<>(open);
        sorted.sort(Comparator.<BlockPos>comparingInt(BlockPos::getY).thenComparingInt(p -> p.getX() * right.getStepX() + p.getZ() * right.getStepZ()));
        // Von unten links: jeweils so breit und dann so hoch wie möglich
        for (BlockPos o : sorted) {
            if (!open.contains(o)) continue;
            int w = 1, h = 1;
            while (w < kind.width && open.contains(o.relative(right, w))) w++;
            while (h < kind.height && row(open, o.above(h), right, w)) h++;
            List<BlockPos> part = new ArrayList<>();
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    BlockPos p = o.above(y).relative(right, x);
                    part.add(p);
                    BlockState now = level.getBlockState(p);
                    BlockState want = now.setValue(DOWN, y > 0).setValue(UP, y < h - 1).setValue(LEFT, x > 0).setValue(RIGHT, x < w - 1);
                    if (want != now) level.setBlock(p, want, Block.UPDATE_CLIENTS);
                }
            }
            part.forEach(open::remove);
            BoxBlockEntity.share(level, part);
        }
    }

    private static boolean row(Set<BlockPos> open, BlockPos from, Direction right, int w) {
        for (int x = 0; x < w; x++) if (!open.contains(from.relative(right, x))) return false;
        return true;
    }
}
