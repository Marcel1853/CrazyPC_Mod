package de.marcel1853.crazypc.enet;

import de.marcel1853.crazypc.block.FacingEntityBlock;
import de.marcel1853.crazypc.conduit.ConduitTarget;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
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
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

/**
 * Funkmodul, Funkantenne, Sockel des Sendemasts und Ender-Sender. Rechtsklick zeigt den Zustand; beim Ender-Sender
 * füllt ein Treibstoff-Item nach, Schleichen + Rechtsklick mit leerer Hand holt den Treibstoff wieder heraus.
 */
public class RadioBlock extends FacingEntityBlock implements ConduitTarget {
    public static final BooleanProperty ON = BooleanProperty.create("on");

    public final RadioKind kind;
    private final Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);

    public RadioBlock(Properties properties, RadioKind kind) {
        super(properties);
        this.kind = kind;
        registerDefaultState(defaultBlockState().setValue(ON, false));
        // Umriss im Modell für „Norden“ (x1, z1, x2, z2, Höhe), für die anderen Richtungen gedreht
        double[] b = switch (kind) {
            case MODEM -> new double[]{3, 4, 13, 12.5, 14.25};
            case ANTENNA -> new double[]{2, 1, 14, 16, 13.5};
            default -> new double[]{0, 0, 16, 16, 16};
        };
        for (Direction d : Direction.Plane.HORIZONTAL) shapes.put(d, rotated(b, d));
    }

    /** Box aus dem Nord-Modell um die Blockmitte drehen (wie die Blockzustände mit y = 90/180/270). */
    private static VoxelShape rotated(double[] b, Direction facing) {
        double x1 = b[0], z1 = b[1], x2 = b[2], z2 = b[3];
        for (int i = 0; i < (facing.get2DDataValue() + 2) % 4; i++) {
            double nx1 = 16 - z2, nz1 = x1, nx2 = 16 - z1, nz2 = x2;
            x1 = nx1;
            z1 = nz1;
            x2 = nx2;
            z2 = nz2;
        }
        return Block.box(x1, 0, z1, x2, b[4], z2);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(ON);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return super.getStateForPlacement(ctx).setValue(ON, false);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        VoxelShape s = shapes.get(state.getValue(FACING));
        return s != null ? s : Shapes.block();
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RadioBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModBlockEntities.RADIO.get(), RadioBlockEntity::serverTick);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide() && placer instanceof Player p && level.getBlockEntity(pos) instanceof RadioBlockEntity r) {
            r.setOwner(p.getUUID());
        }
    }

    @Override
    public boolean connectsPower(BlockState state) {
        return true;
    }

    @Override
    public boolean connectsNetwork(BlockState state) {
        return true;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        if (kind != RadioKind.ENDER || !EnetFuel.isFuel(stack.getItem())) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof RadioBlockEntity r) {
            int n = r.addFuel(stack);
            if (n > 0) {
                if (!player.getAbilities().instabuild) stack.shrink(n);
                level.playSound(null, pos, SoundEvents.END_PORTAL_FRAME_FILL, SoundSource.BLOCKS, 0.6f, 1.2f);
            }
            if (player instanceof ServerPlayer sp) sp.sendOverlayMessage(describe(r));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof RadioBlockEntity r) {
            if (kind == RadioKind.ENDER && player.isShiftKeyDown()) {
                for (ItemStack s : r.takeAllFuel()) Block.popResource(level, pos.above(), s);
            }
            if (player instanceof ServerPlayer sp) sp.sendOverlayMessage(describe(r));
        }
        return InteractionResult.SUCCESS;
    }

    /** Zustandszeile: Name, aktiv/kein Strom/unvollständig, Reichweite, Strom, ggf. Treibstoff. */
    static Component describe(RadioBlockEntity r) {
        String status = r.isActive() ? "active" : !r.isComplete() ? "incomplete" : "no_power";
        Component text = Component.translatable("message.crazypc.radio",
                Component.translatable("block.crazypc." + r.kind().type),
                Component.translatable("message.crazypc.radio." + status),
                String.format(Locale.ROOT, "%,d", r.range()),
                String.format(Locale.ROOT, "%,d", r.energy.getAmountAsInt()));
        if (r.kind() != RadioKind.ENDER) return text;
        StringBuilder sb = new StringBuilder();
        r.fuel.forEach((item, n) -> sb.append(sb.isEmpty() ? "" : ", ").append(n).append("× ")
                .append(item.getName(item.getDefaultInstance()).getString()));
        return text.copy().append(Component.translatable("message.crazypc.radio.fuel",
                sb.isEmpty() ? Component.translatable("message.crazypc.radio.no_fuel") : Component.literal(sb.toString())));
    }
}
