package de.marcel1853.crazypc.item;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.core.init.ModComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;
import de.marcel1853.crazypc.port.TooltipDisplay;

import java.util.function.Consumer;

/**
 * Server-Einschub (Blade): ein Computer ohne Bildschirm für das Server-Rack. Seine Teile, seine Computer-ID
 * und sein Name bleiben im Item gespeichert, wenn man ihn herausnimmt.
 */
public class ServerBladeItem extends de.marcel1853.crazypc.port.PortItem {
    public ServerBladeItem(Properties properties) {
        super(properties);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
        Integer id = stack.get(ModComponents.BLADE_ID.get());
        String label = stack.get(ModComponents.BLADE_LABEL.get());
        if (label != null) out.accept(Component.literal(tr("„") + label + "“").withStyle(ChatFormatting.AQUA));
        if (id != null) out.accept(Component.translatable("tooltip.crazypc.blade_id", id).withStyle(ChatFormatting.GRAY));
        ItemContainerContents parts = stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
        long n = parts.nonEmptyStream().count();
        out.accept(Component.translatable(n == 0 ? "tooltip.crazypc.blade_empty" : "tooltip.crazypc.blade_parts", n)
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
