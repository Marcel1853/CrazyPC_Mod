package de.marcel1853.crazypc.ticket;

import de.marcel1853.crazypc.station.StationBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import de.marcel1853.crazypc.port.InsideBlockEffectApplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Ticketschranke, ON = offen. Man geht zwischen den Säulen hindurch; geschlossen hält sie auf wie ein Zaun. */
public class TicketGateBlock extends StationBlock {
    // Säulen dünner als im Bild, sonst bliebe man beim Hindurchgehen hängen
    private static final VoxelShape OPEN_Z = Shapes.or(Block.box(0, 0, 1, 1, 24, 15), Block.box(15, 0, 1, 16, 24, 15)),
            OPEN_X = Shapes.or(Block.box(1, 0, 0, 15, 24, 1), Block.box(1, 0, 15, 15, 24, 16)),
            SHUT_Z = Shapes.or(OPEN_Z, Block.box(0, 0, 7, 16, 24, 9)), SHUT_X = Shapes.or(OPEN_X, Block.box(7, 0, 0, 9, 24, 16));

    public TicketGateBlock(Properties properties) {
        super(properties, TicketGate::new, false);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        boolean x = state.getValue(FACING).getAxis() == Direction.Axis.X;
        return state.getValue(ON) ? x ? OPEN_X : OPEN_Z : x ? SHUT_X : SHUT_Z;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    /** Wer zwischen den Säulen steht, meldet sich so von selbst; gesucht wird nach niemandem. */
    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean precise) {
        if (entity instanceof ServerPlayer p && !p.isSpectator() && level.getBlockEntity(pos) instanceof TicketGate be) be.inside(p);
    }

    @Override
    protected InteractionResult portUseItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof TicketGate be)) return de.marcel1853.crazypc.port.PortBlock.TRY_WITH_EMPTY_HAND;
        boolean ticket = stack.getItem() instanceof TicketItem;
        if (player instanceof ServerPlayer p) {
            if (ticket) be.ticket(p, stack);
            else if (be.isPrice(stack)) be.pay(p);
            else return de.marcel1853.crazypc.port.PortBlock.TRY_WITH_EMPTY_HAND;
            return InteractionResult.SUCCESS;
        }
        return ticket ? InteractionResult.SUCCESS : de.marcel1853.crazypc.port.PortBlock.TRY_WITH_EMPTY_HAND;
    }

    /** Solange Einnahmen darin liegen, bekommt sie nur der Besitzer abgebaut. */
    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof TicketGate be && be.guards(player) ? 0 : super.getDestroyProgress(state, player, level, pos);
    }
}
