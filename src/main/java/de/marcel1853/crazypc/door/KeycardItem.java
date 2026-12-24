package de.marcel1853.crazypc.door;

import de.marcel1853.crazypc.computer.Ids;
import de.marcel1853.crazypc.core.init.ModComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

/** Keycard: Ihre feste Nummer bekommt sie, wenn sie zum ersten Mal an einen Kartenleser gehalten wird. */
public class KeycardItem extends Item {
    public KeycardItem(Properties properties) {
        super(properties);
    }

    /** Nummer der Karte; aus einem Stapel neuer Karten wird dafür eine herausgenommen. */
    static int id(ServerPlayer player, ItemStack stack) {
        Integer id = stack.get(ModComponents.CARD_ID.get());
        if (id != null) return id;
        int fresh = Ids.next(player.level().getServer(), "keycard") + 1;
        if (stack.getCount() == 1) {
            stack.set(ModComponents.CARD_ID.get(), fresh);
            return fresh;
        }
        ItemStack one = stack.split(1);
        one.set(ModComponents.CARD_ID.get(), fresh);
        player.handleExtraItemsCreatedOnUse(one);
        return fresh;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tip, TooltipFlag flag) {
        Integer id = stack.get(ModComponents.CARD_ID.get());
        tip.accept((id == null ? Component.translatable("tooltip.crazypc.card_new") : Component.translatable("tooltip.crazypc.card_id", id)).withStyle(ChatFormatting.GRAY));
    }
}
