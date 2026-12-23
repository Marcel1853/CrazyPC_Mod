package de.marcel1853.crazypc.netdev;

import de.marcel1853.crazypc.block.FacingEntityBlock;
import de.marcel1853.crazypc.conduit.ConduitTarget;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** Switch, Router, Funkbrücke oder Netzwerkspeicher als flacher Block. Rechtsklick öffnet das Fenster. */
public class NetDeviceBlock extends FacingEntityBlock implements ConduitTarget {
    public static final BooleanProperty ON = BooleanProperty.create("on");
    private static final VoxelShape X = Block.box(1, 0, 0.5, 15, 11, 15.5), Z = Block.box(0.5, 0, 1, 15.5, 11, 15);

    public final NetDeviceKind kind;

    public NetDeviceBlock(Properties properties, NetDeviceKind kind) {
        super(properties);
        this.kind = kind;
        registerDefaultState(defaultBlockState().setValue(ON, false));
    }

    /** Netzwerkgerät hinter einem Item oder null. */
    public static @Nullable NetDeviceKind kindOf(ItemStack stack) {
        return Block.byItem(stack.getItem()) instanceof NetDeviceBlock b ? b.kind : null;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(ON);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(FACING).getAxis() == Direction.Axis.X ? X : Z;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new NetDeviceBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModBlockEntities.NET_DEVICE.get(), NetDeviceBlockEntity::serverTick);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof NetDeviceBlockEntity be) {
            NetDeviceMenu.open(sp, be.device(), pos, -1, () -> !be.isRemoved(), () -> { });
        }
        return InteractionResult.SUCCESS;
    }
}
