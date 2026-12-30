package de.marcel1853.crazypc.ticket;

import de.marcel1853.crazypc.core.init.ModComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import de.marcel1853.crazypc.port.TooltipDisplay;

import java.util.function.Consumer;

/** Fahrschein aus dem Ticketautomaten: Einzelfahrschein oder Tageskarte. */
public class TicketItem extends de.marcel1853.crazypc.port.PortItem {
    public TicketItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tip, TooltipFlag flag) {
        Ticket t = stack.get(ModComponents.TICKET.get());
        if (t == null) {
            tip.accept(Component.translatable("tooltip.crazypc.ticket_blank").withStyle(ChatFormatting.GRAY));
            return;
        }
        tip.accept(Component.literal(t.name()).withStyle(ChatFormatting.AQUA));
        if (!t.area().isEmpty()) tip.accept(Component.translatable("tooltip.crazypc.ticket_area", t.area()).withStyle(ChatFormatting.GRAY));
        if (!t.seller().isNone()) tip.accept(Component.translatable("tooltip.crazypc.ticket_seller", t.seller().name()).withStyle(ChatFormatting.DARK_GRAY));
        if (!t.day() || context.level() == null) return;
        long left = t.until() - context.level().getGameTime();
        tip.accept(left <= 0 ? Component.translatable("tooltip.crazypc.ticket_expired").withStyle(ChatFormatting.RED)
                : Component.translatable("tooltip.crazypc.ticket_left", (left + 1199) / 1200).withStyle(ChatFormatting.GRAY));
    }
}
