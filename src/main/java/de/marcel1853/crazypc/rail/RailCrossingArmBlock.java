package de.marcel1853.crazypc.rail;

import de.marcel1853.crazypc.core.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Unsichtbares Stück unter dem geschlossenen Balken: hält auf wie ein Zaun, lässt sich aber nicht anklicken. Den Balken zeichnet die Schranke. */
public class RailCrossingArmBlock extends de.marcel1853.crazypc.port.PortBlock {
    /** Richtung von der Schranke weg und Abstand zu ihr. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty DISTANCE = IntegerProperty.create("distance", 1, RailCrossing.MAX);
    private static final VoxelShape ALONG_X = Block.box(0, 0, 6, 16, 24, 10), ALONG_Z = Block.box(6, 0, 0, 10, 24, 16);

    public RailCrossingArmBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.EAST).setValue(DISTANCE, 1));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, DISTANCE);
    }

    static BlockPos crossing(BlockState state, BlockPos pos) {
        return pos.relative(state.getValue(FACING).getOpposite(), state.getValue(DISTANCE));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return Shapes.empty();
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(FACING).getAxis() == Direction.Axis.X ? ALONG_X : ALONG_Z;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    /** Tiere laufen außen herum oder warten. */
    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    /** Fehlt die Schranke, z. B. nach /setblock in einem schlafenden Chunk, bleibt nichts Unsichtbares stehen. */
    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        BlockPos at = crossing(state, pos);
        if (level.isLoaded(at) && !(level.getBlockState(at).is(ModBlocks.RAIL_CROSSING.get()) && level.getBlockEntity(at) instanceof RailCrossing c && c.covers(pos)))
            level.removeBlock(pos, false);
    }
}
