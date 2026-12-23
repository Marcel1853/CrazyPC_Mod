package de.marcel1853.crazypc.block;

import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.item.Media;
import de.marcel1853.crazypc.item.MediaItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Mehrfach-Laufwerk: Disketten-Array (5 Schächte übereinander, nur Disketten) oder USB-Hub (4 Buchsen nebeneinander,
 * nur USB-Sticks). Geklickt wird auf den Schacht, den man meint: Medium in der Hand → einstecken, leere Hand → auswerfen.
 */
public class MultiDriveBlock extends FacingEntityBlock implements de.marcel1853.crazypc.conduit.ConduitTarget {
    public enum Kind {
        ARRAY(5, Block.box(1, 0, 0.5, 15, 14.75, 15)),
        HUB(4, Block.box(1, 0, 1, 15, 3.75, 15));

        public final int slots;
        final VoxelShape shape;

        Kind(int slots, VoxelShape shape) {
            this.slots = slots;
            this.shape = shape;
        }

        public boolean accepts(ItemStack stack) {
            if (!(stack.getItem() instanceof MediaItem m)) return false;
            return this == ARRAY ? m.media == Media.FLOPPY : m.media != Media.FLOPPY && m.media != Media.NONE;
        }
    }

    /** Mitte der USB-Buchsen im Modell (x in 1/16, von links nach rechts aus Sicht des Spielers). */
    private static final double[] HUB_PORTS = {11.5, 9.17, 6.83, 4.5};

    public final Kind kind;

    public MultiDriveBlock(Properties properties, Kind kind) {
        super(properties);
        this.kind = kind;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return kind.shape;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MultiDriveBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModBlockEntities.MULTI_DRIVE.get(), MultiDriveBlockEntity::serverTick);
    }

    /** Schacht unter dem Treffpunkt (Koordinaten wie im Modell, das nach Norden schaut). */
    private int slotAt(BlockState state, BlockPos pos, Vec3 hit) {
        Direction facing = state.getValue(FACING);
        Vec3 local = hit.subtract(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        Direction cw = facing.getClockWise();
        double x = (local.x * cw.getStepX() + local.z * cw.getStepZ() + 0.5) * 16;
        double y = local.y * 16;
        if (kind == Kind.ARRAY) return Math.max(0, Math.min(kind.slots - 1, (int) Math.floor((14.5 - y) / 2.5)));
        int best = 0;
        for (int i = 1; i < HUB_PORTS.length; i++) if (Math.abs(x - HUB_PORTS[i]) < Math.abs(x - HUB_PORTS[best])) best = i;
        return best;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        if (!(stack.getItem() instanceof MediaItem)) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (!kind.accepts(stack)) return InteractionResult.FAIL;
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof MultiDriveBlockEntity be) {
            int slot = slotAt(state, pos, hit.getLocation());
            if (!be.isEmpty(slot)) {
                slot = -1;
                for (int i = 0; i < be.slotCount() && slot < 0; i++) if (be.isEmpty(i)) slot = i;
            }
            if (slot >= 0 && be.insert(slot, stack) && !player.getAbilities().instabuild) stack.shrink(1);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof MultiDriveBlockEntity be) {
            be.eject(slotAt(state, pos, hit.getLocation()));
        }
        return InteractionResult.SUCCESS;
    }
}
