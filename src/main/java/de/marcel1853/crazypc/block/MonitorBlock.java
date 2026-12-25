package de.marcel1853.crazypc.block;

import de.marcel1853.crazypc.core.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

public class MonitorBlock extends de.marcel1853.crazypc.port.PortEntityBlock implements de.marcel1853.crazypc.conduit.ConduitTarget {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public final boolean advanced;
    /** Wächst mit Nachbarn gleicher Art zu einem großen Bildschirm zusammen (sonst immer einzeln). */
    public final boolean expandable;

    public MonitorBlock(Properties properties, boolean advanced) {
        this(properties, advanced, false);
    }

    public MonitorBlock(Properties properties, boolean advanced, boolean expandable) {
        super(properties);
        this.advanced = advanced;
        this.expandable = expandable;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    /** Einzeln oder flache Tafel im Verbund, dazu der Standfuß. */
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        Direction facing = state.getValue(FACING);
        MonitorBlockEntity m = level.getBlockEntity(pos) instanceof MonitorBlockEntity be ? be : null;
        boolean single = m == null || m.edges() == MonitorBlockEntity.ALL_EDGES;
        VoxelShape shape = BlockShapes.get(single ? "monitor" : "monitor_wall", facing);
        return m == null || !m.hasStand() ? shape : Shapes.or(shape, BlockShapes.get(single ? "monitor_stand" : "monitor_wall_stand", facing));
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MonitorBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModBlockEntities.MONITOR.get(), MonitorBlockEntity::serverTick);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide()) MonitorBlockEntity.reform(level, pos, null);
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        Direction right = MonitorBlockEntity.rightOf(state.getValue(FACING));
        for (BlockPos n : new BlockPos[]{pos.above(), pos.below(), pos.relative(right), pos.relative(right.getOpposite())}) {
            MonitorBlockEntity.reform(level, n, pos);
        }
    }

    /** Computer zu einem Monitor: zuerst einer, der ihn per Programm nutzt, sonst einer direkt neben einem Monitorblock. */
    static @org.jspecify.annotations.Nullable ComputerUnit computerFor(Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof MonitorBlockEntity m)) return null;
        MonitorBlockEntity origin = m.getOrigin();
        if (origin == null) origin = m;
        for (var c : origin.getAttachedComputers()) if (c.host instanceof ComputerUnit u) return u;
        java.util.Set<BlockPos> seen = new java.util.HashSet<>();
        java.util.ArrayDeque<BlockPos> todo = new java.util.ArrayDeque<>(java.util.List.of(pos));
        while (!todo.isEmpty() && seen.size() < MonitorBlockEntity.MAX_W * MonitorBlockEntity.MAX_H) {
            BlockPos p = todo.poll();
            if (!seen.add(p)) continue;
            for (Direction d : Direction.values()) {
                BlockPos n = p.relative(d);
                if (level.getBlockEntity(n) instanceof ComputerBlockEntity c) return c.unit();
                if (level.getBlockEntity(n) instanceof MonitorBlockEntity o && o.getOrigin() == origin) todo.add(n);
            }
        }
        return null;
    }

    @Override
    protected InteractionResult portUseItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        // Standfuß: das Item soll selbst wirken, nicht die Konsole öffnen
        if (stack.getItem() instanceof de.marcel1853.crazypc.item.MonitorStandItem) return InteractionResult.PASS;
        // Blöcke (z. B. weitere Monitore) sollen sich daransetzen lassen statt Touch/Konsole auszulösen
        if (stack.getItem() instanceof net.minecraft.world.item.BlockItem) return InteractionResult.PASS;
        return super.portUseItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        // Erweiterter Monitor: Antippen der Vorderseite geht an die Programme (monitor_touch)
        if (advanced && !player.isShiftKeyDown() && hit.getDirection() == state.getValue(FACING)) {
            if (!level.isClientSide() && level.getBlockEntity(pos) instanceof MonitorBlockEntity m) MonitorTouch.touch(m, hit.getLocation(), player);
            return InteractionResult.SUCCESS;
        }
        // sonst: Konsole des Computers öffnen, der den Monitor nutzt oder daneben steht (z. B. ein Tower)
        if (level.isClientSide() || !(player instanceof net.minecraft.server.level.ServerPlayer sp)) return InteractionResult.SUCCESS;
        ComputerUnit computer = computerFor(level, pos);
        if (computer != null) computer.openTerminal(sp);
        else sp.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.crazypc.no_computer"), true);
        return InteractionResult.SUCCESS;
    }
}
