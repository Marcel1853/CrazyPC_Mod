package de.marcel1853.crazypc.enet;

import de.marcel1853.crazypc.block.FacingEntityBlock;
import de.marcel1853.crazypc.conduit.ConduitTarget;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.core.init.ModItems;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Funkmodul, Funkantenne, Sockel des Sendemasts und Ender-Sender. Rechtsklick zeigt den Zustand, beim Ender-Sender
 * öffnet er ein Fenster ({@link EnderMenu}); dort füllt ein Treibstoff-Item nach, Schleichen + Rechtsklick mit leerer Hand holt den Treibstoff wieder heraus.
 */
public class RadioBlock extends FacingEntityBlock implements ConduitTarget {
    public static final BooleanProperty ON = BooleanProperty.create("on");

    public final RadioKind kind;

    public RadioBlock(Properties properties, RadioKind kind) {
        super(properties);
        this.kind = kind;
        registerDefaultState(defaultBlockState().setValue(ON, false));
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
            r.setNet(NetId.own(level.getServer(), p.getUUID()));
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
    protected InteractionResult portUseItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        if (kind != RadioKind.ENDER) return de.marcel1853.crazypc.port.PortBlock.TRY_WITH_EMPTY_HAND;
        if (EnetFuel.kind(stack) == null) {
            if (!stack.is(ModItems.DIMENSION_SHARD.get())) return de.marcel1853.crazypc.port.PortBlock.TRY_WITH_EMPTY_HAND;
            if (player instanceof ServerPlayer sp) sp.displayClientMessage(Component.translatable("message.crazypc.shard_unbound"), true);
            return InteractionResult.SUCCESS;
        }
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof RadioBlockEntity r) {
            List<ItemStack> back = new ArrayList<>();
            int n = r.addFuel(stack, back);
            if (n > 0) {
                if (!player.getAbilities().instabuild) stack.shrink(n);
                level.playSound(null, pos, SoundEvents.END_PORTAL_FRAME_FILL, SoundSource.BLOCKS, 0.6f, 1.2f);
            }
            for (ItemStack s : back) Block.popResource(level, pos.above(), s);
            if (player instanceof ServerPlayer sp) sp.displayClientMessage(describe(r), true);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof RadioBlockEntity r) {
            if (kind == RadioKind.ENDER && player.isShiftKeyDown()) {
                for (ItemStack s : r.takeAllFuel()) Block.popResource(level, pos.above(), s);
            } else if (kind == RadioKind.ENDER && player instanceof ServerPlayer sp) {
                EnderMenu.open(sp, r);
                return InteractionResult.SUCCESS;
            } else if (player instanceof ServerPlayer sp) {
                RadioStatusMenu.open(sp, r);
                return InteractionResult.SUCCESS;
            }
            if (player instanceof ServerPlayer sp) sp.displayClientMessage(describe(r), true);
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
        if (r.secured()) text = text.copy().append(Component.translatable("message.crazypc.radio.secured"));
        if (r.kind() != RadioKind.ENDER) return text;
        EnetFuel.Kind k = r.tank.kind();
        var target = r.target();
        if (k == null || target == null) return text.copy().append(Component.translatable("message.crazypc.radio.no_target"));
        return text.copy().append(Component.translatable("message.crazypc.radio.target", DimensionNames.name(target), r.tank.count(), k.stack(1).getHoverName()));
    }
}
