package de.marcel1853.crazypc.train;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.phys.Vec3;

import java.util.function.Consumer;

/** Lok oder Waggon als Item: Klick auf eine Schiene stellt sie auf, Klick daneben öffnet die Auswahl des Aussehens. */
public abstract class RailVehicleItem extends Item {
    protected RailVehicleItem(Properties properties) {
        super(properties);
    }

    public abstract boolean wagon();

    /** Baut das Fahrzeug an dieser Stelle; Name, Richtung und das Einsetzen in die Welt kommen danach. */
    protected abstract AbstractMinecart build(ServerLevel level, Vec3 at, ItemStack item, Player player);

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        BlockPos pos = ctx.getClickedPos();
        if (!BaseRailBlock.isRail(ctx.getLevel(), pos)) return InteractionResult.PASS;
        if (!(ctx.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        ItemStack item = ctx.getItemInHand();
        AbstractMinecart c = build(level, new Vec3(pos.getX() + 0.5, pos.getY() + 0.0625, pos.getZ() + 0.5), item, ctx.getPlayer());
        Direction look = ctx.getHorizontalDirection();
        c.setYRot((wagon() ? Wagon.along(level, pos, look) : look).toYRot());
        Component name = item.get(DataComponents.CUSTOM_NAME);
        if (name != null) c.setCustomName(name);
        level.addFreshEntity(c);
        item.consume(1, ctx.getPlayer());
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) de.marcel1853.crazypc.client.TrainLookScreen.open(hand);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
        out.accept(Component.translatable("tooltip.crazypc.train_look", TrainLook.of(stack).title(wagon())).withStyle(ChatFormatting.GRAY));
        out.accept(Component.translatable("tooltip.crazypc.train_look.use").withStyle(ChatFormatting.DARK_GRAY));
    }
}
