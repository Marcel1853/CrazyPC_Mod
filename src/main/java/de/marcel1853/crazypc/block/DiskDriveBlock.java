package de.marcel1853.crazypc.block;

import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.item.Media;
import de.marcel1853.crazypc.item.MediaItem;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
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
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Laufwerk für Disketten und USB-Sticks: Medium in der Hand → einstecken; leere Hand → auswerfen.
 * Der Blockzustand zeigt, was steckt ({@link #MEDIA}), und lässt die LED bei Zugriff blinken ({@link #BUSY}).
 */
public class DiskDriveBlock extends FacingEntityBlock implements de.marcel1853.crazypc.conduit.ConduitTarget {
    public static final EnumProperty<Media> MEDIA = EnumProperty.create("media", Media.class);
    public static final BooleanProperty BUSY = BooleanProperty.create("busy");
    private static final VoxelShape SHAPE = Block.box(1, 0, 0.5, 15, 8, 15);

    public DiskDriveBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(MEDIA, Media.NONE).setValue(BUSY, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(MEDIA, BUSY);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DiskDriveBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModBlockEntities.DISK_DRIVE.get(), DiskDriveBlockEntity::serverTick);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        if (!(stack.getItem() instanceof MediaItem)) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof DiskDriveBlockEntity be && !be.hasDisk()) {
            be.insert(stack);
            if (!player.getAbilities().instabuild) stack.shrink(1);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof DiskDriveBlockEntity be) be.eject();
        return InteractionResult.SUCCESS;
    }
}
