package de.marcel1853.crazypc.block;

import de.marcel1853.crazypc.conduit.ConduitTarget;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.item.ServerBladeItem;
import de.marcel1853.crazypc.netdev.BridgeAccess;
import de.marcel1853.crazypc.netdev.NetDevice;
import de.marcel1853.crazypc.netdev.NetDeviceBlock;
import de.marcel1853.crazypc.netdev.NetDeviceKind;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * Server-Rack mit vier Einschüben übereinander (oben = Einschub 1). Rechtsklick mit einem Einschub setzt ihn ein,
 * Rechtsklick öffnet CrazyOS des Einschubs, auf den man zielt, Schleichen + Rechtsklick seine Teile
 * (dort kann man ihn auch herausnehmen). Netzwerkgeräte (Switch, Router …) passen ebenfalls in die Schächte.
 */
public class ServerRackBlock extends FacingEntityBlock implements ConduitTarget {
    @SuppressWarnings("unchecked")
    public static final EnumProperty<BladeState>[] BAYS = new EnumProperty[ServerRackBlockEntity.BAYS];

    static {
        for (int i = 0; i < BAYS.length; i++) BAYS[i] = EnumProperty.create("bay" + i, BladeState.class);
    }

    /** Zwei Racks verschmelzen zu einer Wand, wenn sie in dieselbe Richtung schauen. */
    public static boolean joins(BlockState a, BlockState b) {
        return a.getBlock() instanceof ServerRackBlock && b.getBlock() instanceof ServerRackBlock
                && a.getValue(FACING) == b.getValue(FACING);
    }

    public ServerRackBlock(Properties properties) {
        super(properties);
        BlockState s = defaultBlockState();
        for (EnumProperty<BladeState> p : BAYS) s = s.setValue(p, BladeState.EMPTY);
        registerDefaultState(s);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        for (EnumProperty<BladeState> p : BAYS) builder.add(p);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockState state = super.getStateForPlacement(ctx);
        // Serverwand höchstens 10 × 10 × 10
        if (state != null && !Multiblock.fits(ctx.getLevel(), ctx.getClickedPos(), state, ServerRackBlock::joins)) return null;
        return state;
    }

    @Override
    public boolean connectsPower(BlockState state) {
        return true;
    }

    @Override
    public boolean connectsWater(BlockState state) {
        return true;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, net.minecraft.world.entity.@Nullable LivingEntity by, ItemStack stack) {
        super.setPlacedBy(level, pos, state, by, stack);
        if (by instanceof ServerPlayer p && level.getBlockEntity(pos) instanceof de.marcel1853.crazypc.conduit.WiredNetworks.ComputerContainer cc)
            cc.setNetOwner(de.marcel1853.crazypc.security.PlayerRef.of(p));
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ServerRackBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModBlockEntities.SERVER_RACK.get(), ServerRackBlockEntity::serverTick);
    }

    /** Welcher Einschub liegt auf Höhe des Treffpunkts? (0 = oben) */
    public static int bayAt(BlockHitResult hit, BlockPos pos) {
        double y = hit.getLocation().y - pos.getY();
        int bay = (int) Math.floor((15.0 / 16.0 - y) / (3.5 / 16.0));
        return Math.max(0, Math.min(ServerRackBlockEntity.BAYS - 1, bay));
    }

    @Override
    protected InteractionResult portUseItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        if (stack.is(net.minecraft.world.item.Items.DIAMOND) && level.getBlockEntity(pos) instanceof ServerRackBlockEntity rack) {   // Funkbrücke privat machen
            NetDevice d = rack.device(bayAt(hit, pos));
            if (d != null && d.kind == NetDeviceKind.BRIDGE) {
                if (player instanceof ServerPlayer sp) BridgeAccess.lock(d, sp, stack);
                return InteractionResult.SUCCESS;
            }
        }
        if (!(stack.getItem() instanceof ServerBladeItem) && NetDeviceBlock.kindOf(stack) == null) return de.marcel1853.crazypc.port.PortBlock.TRY_WITH_EMPTY_HAND;
        if (!(level.getBlockEntity(pos) instanceof ServerRackBlockEntity be)) return InteractionResult.PASS;
        int bay = bayAt(hit, pos);
        if (!be.isFree(bay)) bay = be.firstFreeBay();
        if (bay < 0) {
            if (player instanceof ServerPlayer sp) sp.displayClientMessage(Component.translatable("message.crazypc.rack_full"), true);
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide()) {
            ItemStack one = stack.copyWithCount(1);
            // Mit Inhalt auch im Kreativmodus verbrauchen, sonst gäbe es dieselbe Festplatte zweimal
            boolean used = !player.isCreative() || !one.getComponentsPatch().isEmpty();
            if (be.insert(bay, one)) {
                if (used) stack.shrink(1);
                if (player instanceof ServerPlayer sp && be.device(bay) != null) BridgeAccess.own(be.device(bay), sp);
            }
            level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.7f, 1.3f);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide() || !(player instanceof ServerPlayer sp) || !(level.getBlockEntity(pos) instanceof ServerRackBlockEntity be)) {
            return InteractionResult.SUCCESS;
        }
        int bay = bayAt(hit, pos);
        ComputerUnit unit = be.unit(bay);
        if (be.device(bay) != null) {
            be.openParts(sp, bay);
        } else if (unit == null) {
            sp.displayClientMessage(Component.translatable("message.crazypc.rack_bay_empty", bay + 1), true);
        } else if (player.isShiftKeyDown()) {
            be.openParts(sp, bay);
        } else {
            unit.openTerminal(sp);
        }
        return InteractionResult.SUCCESS;
    }
}
