package de.marcel1853.crazypc.world;

import de.marcel1853.crazypc.block.BlockShapes;
import de.marcel1853.crazypc.conduit.ConduitTarget;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import de.marcel1853.crazypc.port.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Adapter: hängt am Netzwerkkabel, macht den Block vor seinem Messkopf für Computer auslesbar und gibt an allen Seiten
 * Redstone ein und aus. Rechtsklick zeigt, was er sieht.
 */
public class AdapterBlock extends de.marcel1853.crazypc.port.PortEntityBlock implements ConduitTarget {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    /** Lämpchen: liegt ein Redstone-Signal an oder wird eines ausgegeben? */
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    /** Seiten, an denen ein Netzwerkkabel ankommt: Nur dort hat das Modell einen Stutzen. */
    private static final java.util.Map<Direction, BooleanProperty> CABLES = net.minecraft.world.level.block.PipeBlock.PROPERTY_BY_DIRECTION;

    public AdapterBlock(Properties properties) {
        super(properties);
        BlockState s = stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(POWERED, false);
        for (BooleanProperty p : CABLES.values()) s = s.setValue(p, false);
        registerDefaultState(s);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return BlockShapes.of(state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, POWERED);
        CABLES.values().forEach(builder::add);
    }

    /** Kommt an Seite d ein (nicht abgeklemmtes) Netzwerkkabel heraus? */
    private static boolean hasNetwork(de.marcel1853.crazypc.conduit.ConduitBlockEntity c, Direction d) {
        for (int t = 0; t < 16; t++) if (c.isOpen(t, d)) return true;
        return false;
    }

    /** Stutzen passend zu den Kabeln daneben. */
    static BlockState withCables(BlockState state, BlockGetter level, BlockPos pos) {
        for (Direction d : Direction.values()) {
            boolean on = d != state.getValue(FACING) && level.getBlockEntity(pos.relative(d)) instanceof de.marcel1853.crazypc.conduit.ConduitBlockEntity c
                    && hasNetwork(c, d.getOpposite());
            state = state.setValue(CABLES.get(d), on);
        }
        return state;
    }

    /** Der Messkopf zeigt auf den Block, an den man ihn setzt. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return withCables(defaultBlockState().setValue(FACING, ctx.getClickedFace().getOpposite()), ctx.getLevel(), ctx.getClickedPos());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        BlockState s = state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
        for (Direction d : Direction.values()) s = s.setValue(CABLES.get(rotation.rotate(d)), state.getValue(CABLES.get(d)));
        return s;
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AdapterBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModBlockEntities.ADAPTER.get(), AdapterBlockEntity::serverTick);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean moved) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof AdapterBlockEntity be) be.neighborChanged();
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return level.getBlockEntity(pos) instanceof AdapterBlockEntity be ? be.output(direction.getOpposite()) : 0;
    }

    @Override
    protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return getSignal(state, level, pos, direction);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof AdapterBlockEntity be) {
            String seen = be.frontName();
            sp.displayClientMessage(seen == null ? Component.translatable("message.crazypc.adapter_empty", be.networkName())
                    : Component.translatable("message.crazypc.adapter", be.networkName(), seen), true);
        }
        return InteractionResult.SUCCESS;
    }
}
