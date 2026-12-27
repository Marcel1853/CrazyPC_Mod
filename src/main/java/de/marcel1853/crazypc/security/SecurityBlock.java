package de.marcel1853.crazypc.security;

import de.marcel1853.crazypc.block.FacingEntityBlock;
import de.marcel1853.crazypc.conduit.ConduitTarget;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.door.KeycardItem;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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

/** Sicherheitsblock: bestimmt, welche Spieler die Geräte in seinem Netz benutzen dürfen. Nur der Besitzer öffnet ihn. */
public class SecurityBlock extends FacingEntityBlock implements ConduitTarget {
    public static final BooleanProperty ON = BooleanProperty.create("on");

    public SecurityBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(ON, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(ON);
    }

    @Override
    public boolean connectsPower(BlockState state) {
        return true;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SecurityBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModBlockEntities.SECURITY.get(), SecurityBlockEntity::serverTick);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
        super.setPlacedBy(level, pos, state, by, stack);
        if (by instanceof ServerPlayer p && level.getBlockEntity(pos) instanceof SecurityBlockEntity be) be.setOwner(PlayerRef.of(p));
    }

    /** Rechtsklick mit einer gebundenen Sicherheitskarte steckt sie gleich ein. */
    @Override
    protected InteractionResult portUseItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        if (!SecurityCardItem.isBound(stack)) return de.marcel1853.crazypc.port.PortBlock.TRY_WITH_EMPTY_HAND;
        if (player instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof SecurityBlockEntity be) {
            if (be.mayManage(sp) && !be.owner().isNone()) say(sp, stack, be);
            else Security.deny(sp);
        }
        return InteractionResult.SUCCESS;
    }

    /** Karte einstecken und das Ergebnis über der Schnellleiste melden. */
    static void say(ServerPlayer p, ItemStack card, SecurityBlockEntity be) {
        String name = KeycardItem.owner(card).name(), problem = be.insert(card);
        p.displayClientMessage(Component.translatable("message.crazypc." + (problem == null ? "security_card_in" : problem), name), true);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof SecurityBlockEntity be) {
            if (be.owner().isNone()) be.setOwner(PlayerRef.of(sp));   // von keinem Spieler gesetzt: gehört dem Ersten, der ihn öffnet
            if (be.mayManage(sp)) SecurityMenu.open(sp, pos);
            else Security.deny(sp);
        }
        return InteractionResult.SUCCESS;
    }
}
