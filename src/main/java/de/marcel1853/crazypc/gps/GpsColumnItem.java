package de.marcel1853.crazypc.gps;

import de.marcel1853.crazypc.core.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;

/**
 * Signalverstärker und Stromschiene: Rechtsklick auf die Säule in der Mitte oder auf den Mast daneben setzt das nächste
 * Stück oben drauf, wie beim Gerüst. Schleichen setzt es ganz normal an die angeklickte Seite.
 */
public class GpsColumnItem extends BlockItem {
    /** So weit über oder unter der angeklickten Stelle wird das Ende der Säule gesucht. */
    private static final int REACH = 10;

    public GpsColumnItem(Block block, Properties p) {
        super(block, p);
    }

    /** Erst den Platz auf der Säule suchen: Neben dem angeklickten Block darf dann ruhig etwas stehen. */
    @Override
    public InteractionResult place(BlockPlaceContext ctx) {
        BlockPlaceContext top = updatePlacementContext(ctx);
        return super.place(top == null ? ctx : top);
    }

    @Override
    public @Nullable BlockPlaceContext updatePlacementContext(BlockPlaceContext ctx) {
        if (ctx.isSecondaryUseActive()) return ctx;
        BlockPos hit = ctx.replacingClickedOnBlock() ? ctx.getClickedPos() : ctx.getClickedPos().relative(ctx.getClickedFace().getOpposite());
        BlockPos top = top(ctx.getLevel(), hit);
        return top == null ? ctx : BlockPlaceContext.at(ctx, top, Direction.UP);
    }

    /** Freier Platz auf der Säule, zu der dieser Block gehört, sonst null. */
    public static @Nullable BlockPos top(Level level, BlockPos hit) {
        if (part(level, hit)) return climb(level, hit, hit);
        if (!level.getBlockState(hit).is(ModBlocks.GPS_MAST.get())) return null;
        for (BlockPos side : BlockPos.betweenClosed(hit.offset(-1, 0, -1), hit.offset(1, 0, 1))) {
            for (int down = 0; down <= REACH; down++) {
                if (part(level, side.below(down))) return climb(level, side.below(down), hit);
            }
        }
        return null;
    }

    private static @Nullable BlockPos climb(Level level, BlockPos from, BlockPos hit) {
        BlockPos p = from.immutable();
        while (part(level, p) && p.getY() <= hit.getY() + REACH) p = p.above();
        return level.getBlockState(p).canBeReplaced() ? p : null;
    }

    private static boolean part(Level level, BlockPos pos) {
        return level.getBlockState(pos).getBlock() instanceof GpsPartBlock;
    }
}
