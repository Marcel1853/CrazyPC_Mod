package de.marcel1853.crazypc.microphone;

import de.marcel1853.crazypc.station.StationBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Mikrofonständer, zwei Blöcke hoch. Unten steht das Gerät samt ganzem Modell; der obere Block ist unsichtbar und nur
 * dafür da, dass man auch das Mikrofon oben anklicken und abbauen kann.
 */
public class MicStandBlock extends StationBlock {
    public static final BooleanProperty UPPER = BooleanProperty.create("upper");

    public MicStandBlock(Properties properties) {
        super(properties, MicrophoneBlockEntity::new, false);
        registerDefaultState(defaultBlockState().setValue(UPPER, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(UPPER);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(UPPER) ? null : super.newBlockEntity(pos, state);
    }

    @Override
    public boolean connectsNetwork(BlockState state) {
        return !state.getValue(UPPER);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        VoxelShape all = super.getShape(state, level, pos, ctx);
        return state.getValue(UPPER) ? all.move(0, -1, 0) : all;
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockPos up = ctx.getClickedPos().above();
        return ctx.getLevel().isInWorldBounds(up) && ctx.getLevel().getBlockState(up).canBeReplaced(ctx) ? super.getStateForPlacement(ctx) : null;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
        super.setPlacedBy(level, pos, state, by, stack);
        level.setBlock(pos.above(), state.setValue(UPPER, true), Block.UPDATE_ALL);
    }

    /** Fehlt die andere Hälfte, verschwindet auch diese. */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction dir,
                                     BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
        boolean upper = state.getValue(UPPER);
        if (dir != (upper ? Direction.DOWN : Direction.UP) || neighbourState.is(this) && neighbourState.getValue(UPPER) != upper) return state;
        return Blocks.AIR.defaultBlockState();
    }

    /** Im Kreativmodus oben abgebaut: unten nichts fallen lassen. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        BlockPos low = pos.below();
        if (!level.isClientSide() && player.isCreative() && state.getValue(UPPER) && level.getBlockState(low).is(this)) {
            level.setBlock(low, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return super.useWithoutItem(state, level, state.getValue(UPPER) ? pos.below() : pos, player, hit);
    }
}
