package de.marcel1853.crazypc.block;

import de.marcel1853.crazypc.conduit.ConduitTarget;
import de.marcel1853.crazypc.core.init.ModItems;
import de.marcel1853.crazypc.menu.StorageMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.level.BlockGetter;
import org.jspecify.annotations.Nullable;

/**
 * Wassertank, Powercell (bis 10 × 10 × 10) und Solarpanel (flach, bis 10 × 10): erweiterbare Blöcke. Rechtsklick öffnet ein Fenster für den
 * ganzen Speicher; beim Tank füllt ein Wassereimer bzw. Kühlflüssigkeit nach, ein leerer Eimer holt Wasser heraus.
 */
public class StorageBlock extends BaseEntityBlock implements ConduitTarget {
    public enum Kind {TANK, POWER_CELL, SOLAR}

    public final Kind kind;

    public StorageBlock(Properties properties, Kind kind) {
        super(properties);
        this.kind = kind;
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockState state = defaultBlockState();
        if (kind == Kind.SOLAR) {   // liegt immer flach: nicht auf oder unter ein anderes Panel
            for (BlockPos p : new BlockPos[]{ctx.getClickedPos().above(), ctx.getClickedPos().below()}) {
                if (ctx.getLevel().getBlockState(p).is(this)) return null;
            }
        }
        return Multiblock.fits(ctx.getLevel(), ctx.getClickedPos(), state, (a, b) -> a.getBlock() == b.getBlock()) ? state : null;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return kind == Kind.SOLAR ? BlockShapes.of(state) : super.getShape(state, level, pos, ctx);
    }

    // Der Tank lässt Licht durch wie Glas, sonst liegt in großen Tanks ein dunkler Schatten in der Mitte

    @Override
    protected boolean propagatesSkylightDown(BlockState state) {
        return kind == Kind.TANK || super.propagatesSkylightDown(state);
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return kind == Kind.TANK ? 1 : super.getShadeBrightness(state, level, pos);
    }

    /** Zwischen den Blöcken eines Tanks keine Wasserwände zeichnen. */
    @Override
    protected boolean skipRendering(BlockState state, BlockState neighbor, Direction direction) {
        return kind == Kind.TANK && neighbor.is(this) || super.skipRendering(state, neighbor, direction);
    }

    @Override
    protected VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return kind == Kind.TANK ? Shapes.empty() : super.getVisualShape(state, level, pos, context);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return switch (kind) {
            case TANK -> new TankBlockEntity(pos, state);
            case POWER_CELL -> new PowerCellBlockEntity(pos, state);
            case SOLAR -> new SolarPanelBlockEntity(pos, state);
        };
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : (l, p, s, be) -> {
            if (be instanceof StorageBlockEntity sbe) StorageBlockEntity.serverTick(l, p, s, sbe);
        };
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        boolean coolant = stack.is(ModItems.COOLANT.get());
        if (kind != Kind.TANK || !(stack.is(Items.WATER_BUCKET) || stack.is(Items.BUCKET) || coolant)) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (level.isClientSide() || !(level.getBlockEntity(pos) instanceof TankBlockEntity tank)) return InteractionResult.SUCCESS;
        boolean creative = player.getAbilities().instabuild;
        if (coolant) {
            if (tank.fill(TankBlockEntity.BUCKET, true) < TankBlockEntity.BUCKET) return InteractionResult.FAIL;
            if (!creative) stack.shrink(1);
            level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1f, 1.3f);
        } else if (stack.is(Items.WATER_BUCKET)) {
            if (tank.coolant() && tank.total() > 0) return InteractionResult.FAIL;   // nicht mischen
            if (tank.fill(TankBlockEntity.BUCKET) < TankBlockEntity.BUCKET) return InteractionResult.FAIL;
            if (!creative) player.setItemInHand(hand, new ItemStack(Items.BUCKET));
            level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1f, 1f);
        } else {
            if (tank.coolant() || !tank.drain(TankBlockEntity.BUCKET)) return InteractionResult.FAIL;   // Kühlflüssigkeit bleibt drin
            if (!creative) {
                stack.shrink(1);
                ItemStack full = new ItemStack(Items.WATER_BUCKET);
                if (stack.isEmpty()) player.setItemInHand(hand, full);
                else if (!player.getInventory().add(full)) net.minecraft.world.level.block.Block.popResource(level, pos, full);
            }
            level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 1f, 1f);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && player instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof StorageBlockEntity be) {
            sp.openMenu(new SimpleMenuProvider((id, inv, p) -> new StorageMenu(id, inv, be.menuData(), pos, be), getName()),
                    buf -> buf.writeBlockPos(pos));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean connectsNetwork(BlockState state) {
        return false;
    }

    @Override
    public boolean connectsWater(BlockState state) {
        return kind == Kind.TANK;
    }

    @Override
    public boolean connectsPower(BlockState state) {
        return kind != Kind.TANK;
    }
}
