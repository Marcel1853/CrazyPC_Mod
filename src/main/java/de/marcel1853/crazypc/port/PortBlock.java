package de.marcel1853.crazypc.port;

import net.minecraft.world.phys.HitResult;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/** Block mit den Methoden neuerer Minecraft-Versionen. Gleiche Umleitungen wie in {@link PortEntityBlock}. */
public abstract class PortBlock extends Block {
    /** Gibt es als eigenen Wert erst später: danach zählt der Klick wie mit leerer Hand. */
    public static final InteractionResult TRY_WITH_EMPTY_HAND = InteractionResult.CONSUME_PARTIAL;

    protected PortBlock(Properties p) {
        super(p);
    }

    static ItemInteractionResult convert(InteractionResult r) {
        return switch (r) {
            case SUCCESS, SUCCESS_NO_ITEM_USED -> ItemInteractionResult.SUCCESS;
            case CONSUME -> ItemInteractionResult.CONSUME;
            case CONSUME_PARTIAL -> ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            case PASS -> ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
            case FAIL -> ItemInteractionResult.FAIL;
        };
    }

    @Override
    protected final ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return PortBlock.convert(portUseItemOn(stack, state, level, pos, player, hand, hit));
    }

    protected InteractionResult portUseItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return PortBlock.TRY_WITH_EMPTY_HAND;
    }

    @Override
    protected final void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moved) {
        neighborChanged(state, level, pos, block, (Orientation) null, moved);
    }

    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean moved) {
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        boolean gone = !state.is(now.getBlock());
        if (gone && level.getBlockEntity(pos) instanceof SideEffects s) s.preRemoveSideEffects(pos, state);
        super.onRemove(state, level, pos, now, moved);
        if (gone && level instanceof ServerLevel server) affectNeighborsAfterRemoval(state, server, pos, moved);
    }

    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
    }

    @Override
    protected final BlockState updateShape(BlockState state, Direction dir, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return updateShape(state, level, level, pos, dir, neighborPos, neighbor, level.getRandom());
    }

    protected BlockState updateShape(BlockState state, LevelReader level, LevelAccessor ticks, BlockPos pos, Direction dir, BlockPos neighborPos, BlockState neighbor, RandomSource random) {
        return state;
    }

    @Override
    protected final void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        entityInside(state, level, pos, entity, null, false);
    }

    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, @Nullable InsideBlockEffectApplier effects, boolean precise) {
    }

    @Override
    protected final int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return getAnalogOutputSignal(state, level, pos, Direction.NORTH);
    }

    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction dir) {
        return 0;
    }

    @Override
    protected final boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return propagatesSkylightDown(state);
    }

    protected boolean propagatesSkylightDown(BlockState state) {
        return !state.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) && state.getFluidState().isEmpty();
    }

    @Override
    public final ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return getCloneItemStack(level, pos, state, false);
    }

    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        return super.getCloneItemStack(level, pos, state);
    }

    // ---- Abbauen, mittlere Maustaste und Redstone mit den neuen Angaben
    @Override
    public final boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, boolean willHarvest, FluidState fluid) {
        return onDestroyedByPlayer(state, level, pos, player, player.getMainHandItem(), willHarvest, fluid);
    }

    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, ItemStack tool, boolean willHarvest, FluidState fluid) {
        return super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
    }

    @Override
    public final ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
        return getCloneItemStack(level, pos, state, false, player);
    }

    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData, Player player) {
        return getCloneItemStack(level, pos, state, includeData);
    }

    @Override
    public final boolean canConnectRedstone(BlockState state, BlockGetter level, BlockPos pos, @Nullable Direction direction) {
        return shouldRedstoneWireConnectTo(state, level, pos, direction);
    }

    protected boolean shouldRedstoneWireConnectTo(BlockState state, BlockGetter level, BlockPos pos, @Nullable Direction direction) {
        return super.canConnectRedstone(state, level, pos, direction);
    }
}
