package de.marcel1853.crazypc.suit;

import de.marcel1853.crazypc.computer.ProgramMedia;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

import java.util.function.Consumer;

/** Ein Teil der Technik-Rüstung. */
public class SuitItem extends Item {
    public final EquipmentSlot slot;
    /** Helm mit Bildschirm statt Visier. */
    public final boolean screen;

    public SuitItem(Properties properties, EquipmentSlot slot, boolean screen) {
        super(properties);
        this.slot = slot;
        this.screen = screen;
    }

    /** Der Balken zeigt den Strom, kaputt geht die Rüstung nicht. */
    @Override
    public boolean isBarVisible(ItemStack stack) {
        return slot == EquipmentSlot.CHEST;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13f * Suit.get(stack) / Suit.CAPACITY);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        int p = Suit.percent(stack);
        return p > 50 ? 0x57a5ff : p > 20 ? 0xffb84d : 0xff5555;
    }

    /** Haltbarkeit und Reparatur wären hier wirkungslos. */
    @Override
    public boolean supportsEnchantment(ItemStack stack, Holder<Enchantment> enchantment) {
        return !enchantment.is(Enchantments.UNBREAKING) && !enchantment.is(Enchantments.MENDING) && super.supportsEnchantment(stack, enchantment);
    }

    @Override
    public boolean overrideOtherStackedOnMe(ItemStack self, ItemStack other, Slot at, ClickAction click, Player player, SlotAccess hand) {
        return click == ClickAction.SECONDARY && SuitDrive.click(self, other, at, player, hand);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tip, TooltipFlag flag) {
        if (slot == EquipmentSlot.CHEST) battery(stack, tip);
        SuitModules.tooltip(stack, slot, tip);
    }

    private static void battery(ItemStack stack, Consumer<Component> tip) {
        tip.accept(Component.translatable("tooltip.crazypc.suit_charge", Suit.percent(stack)).withStyle(ChatFormatting.GRAY));
        ItemStack drive = SuitDrive.get(stack);
        tip.accept(Component.translatable(drive.isEmpty() ? "tooltip.crazypc.suit_drive_empty" : "tooltip.crazypc.suit_drive", drive.getHoverName()).withStyle(ChatFormatting.GRAY));
        if (!drive.isEmpty()) ProgramMedia.tooltip(drive, tip);
    }
}
