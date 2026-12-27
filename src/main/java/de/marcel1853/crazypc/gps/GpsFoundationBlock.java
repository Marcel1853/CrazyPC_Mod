package de.marcel1853.crazypc.gps;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

import java.util.Map;

/** Fundament der GPS-Station: Nachbarn wachsen zu einer Platte zusammen, Warnstreifen nur am äußeren Rand. */
public class GpsFoundationBlock extends de.marcel1853.crazypc.port.PortBlock {
    private static final Map<Direction, BooleanProperty> SIDES = Map.of(Direction.NORTH, BlockStateProperties.NORTH, Direction.EAST, BlockStateProperties.EAST,
            Direction.SOUTH, BlockStateProperties.SOUTH, Direction.WEST, BlockStateProperties.WEST);

    public GpsFoundationBlock(Properties p) {
        super(p);
        BlockState s = defaultBlockState();
        for (BooleanProperty b : SIDES.values()) s = s.setValue(b, false);
        registerDefaultState(s);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.NORTH, BlockStateProperties.EAST, BlockStateProperties.SOUTH, BlockStateProperties.WEST);
    }

    private BlockState joined(BlockGetter level, BlockPos pos) {
        BlockState s = defaultBlockState();
        for (var e : SIDES.entrySet()) s = s.setValue(e.getValue(), GpsPlan.isFloor(level.getBlockState(pos.relative(e.getKey()))));
        return s;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return joined(ctx.getLevel(), ctx.getClickedPos());
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, LevelAccessor ticks, BlockPos pos, Direction dir,
                                     BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
        BooleanProperty b = SIDES.get(dir);
        return b == null ? state : state.setValue(b, GpsPlan.isFloor(neighbourState));
    }

    /** Auch beim Setzen per Befehl gleich passend verbinden. */
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        BlockState s = joined(level, pos);
        if (!level.isClientSide() && s != state) level.setBlock(pos, s, Block.UPDATE_ALL);
    }
}
