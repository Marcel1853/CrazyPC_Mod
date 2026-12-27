package de.marcel1853.crazypc.keyboard;

import de.marcel1853.crazypc.block.ComputerUnit;
import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.security.Security;
import de.marcel1853.crazypc.tablet.TabletLink;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import de.marcel1853.crazypc.port.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

import java.util.function.Consumer;

/** Funktastatur: mit Schleichen + Rechtsklick an einen Computer (oder seinen Monitor) binden, danach aus der Hand tippen. */
public class WirelessKeyboardItem extends de.marcel1853.crazypc.port.PortItem {
    public WirelessKeyboardItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (ctx.getPlayer() == null || !ctx.getPlayer().isShiftKeyDown()) return InteractionResult.PASS;
        BlockPos pos = ctx.getClickedPos();
        ComputerUnit unit = ComputerUnit.shownAt(ctx.getLevel(), pos, new BlockHitResult(ctx.getClickLocation(), ctx.getClickedFace(), pos, false));
        if (unit == null) return InteractionResult.PASS;
        if (ctx.getPlayer() instanceof ServerPlayer p) pair(p, ctx.getItemInHand(), unit);
        return InteractionResult.SUCCESS;
    }

    public static boolean pair(ServerPlayer p, ItemStack stack, ComputerUnit unit) {
        if (!Security.check(p, unit.getBlockPos())) return false;
        stack.set(ModComponents.KEYBOARD.get(), new TabletLink(GlobalPos.of(p.level().dimension(), unit.getBlockPos().immutable()), unit.hostSlot(), unit.getComputer().getId()));
        say(p, "paired", unit.getComputer().getId());
        return true;
    }

    @Override
    public InteractionResult portUse(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer p) open(p, player.getItemInHand(hand));
        return InteractionResult.SUCCESS;
    }

    public static boolean open(ServerPlayer p, ItemStack stack) {
        TabletLink link = stack.get(ModComponents.KEYBOARD.get());
        ComputerUnit unit = link == null ? null : KeyboardLink.bound(p, link);
        if (unit == null || !KeyboardLink.near(p, unit.getBlockPos())) {
            say(p, link == null ? "unpaired" : "no_link", KeyboardLink.RANGE);
            return false;
        }
        if (!Security.check(p, unit.getBlockPos())) return false;
        KeyboardLink.start(p, unit, null);
        return true;
    }

    private static void say(ServerPlayer p, String key, Object... args) {
        p.displayClientMessage(Component.translatable("message.crazypc.keyboard_" + key, args), true);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tip, TooltipFlag flag) {
        TabletLink link = stack.get(ModComponents.KEYBOARD.get());
        tip.accept((link == null ? Component.translatable("tooltip.crazypc.keyboard_new") : Component.translatable("tooltip.crazypc.keyboard_link", link.computer()))
                .withStyle(ChatFormatting.GRAY));
    }
}
