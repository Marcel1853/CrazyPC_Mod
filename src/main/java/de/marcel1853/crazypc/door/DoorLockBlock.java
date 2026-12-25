package de.marcel1853.crazypc.door;

import de.marcel1853.crazypc.station.StationBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Kartenleser und Nummernpad: hängen an der Wand und geben wie ein Knopf ein Redstone-Signal, auch durch den Block
 * dahinter. So öffnet sich die Tür daneben ohne Leitung und ohne Programm. ON = Tür offen, DENIED = gerade abgelehnt.
 */
public class DoorLockBlock extends StationBlock {
    public static final BooleanProperty DENIED = BooleanProperty.create("denied");

    public DoorLockBlock(Properties properties, Factory factory) {
        super(properties, factory, false);
        registerDefaultState(defaultBlockState().setValue(DENIED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(DENIED);
    }

    /** An der angeklickten Wand; auf Boden oder Decke zeigt die Vorderseite zum Spieler. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction side = ctx.getClickedFace();
        return side.getAxis().isHorizontal() ? defaultBlockState().setValue(FACING, side) : super.getStateForPlacement(ctx);
    }

    @Override
    protected InteractionResult portUseItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(stack.getItem() instanceof KeycardItem) || !(level.getBlockEntity(pos) instanceof CardReader r)) return de.marcel1853.crazypc.port.PortBlock.TRY_WITH_EMPTY_HAND;
        if (player instanceof ServerPlayer sp) r.card(sp, stack);
        return InteractionResult.SUCCESS;
    }

    // ------------------------------------------------------------------ Redstone wie bei einem Knopf

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return state.getValue(ON) ? 15 : 0;
    }

    @Override
    protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return state.getValue(ON) && state.getValue(FACING) == direction ? 15 : 0;
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        if (state.getValue(ON)) signalChanged(state, level, pos);
    }

    static void signalChanged(BlockState state, Level level, BlockPos pos) {
        level.updateNeighborsAt(pos, state.getBlock());
        level.updateNeighborsAt(pos.relative(state.getValue(FACING).getOpposite()), state.getBlock());
    }
}
