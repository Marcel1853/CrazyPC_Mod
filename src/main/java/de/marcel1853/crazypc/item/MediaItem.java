package de.marcel1853.crazypc.item;

import de.marcel1853.crazypc.computer.ProgramMedia;
import de.marcel1853.crazypc.core.init.ModComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import de.marcel1853.crazypc.port.TooltipDisplay;

import java.util.function.Consumer;

/** Speichermedium fürs Laufwerk: Diskette (128 KB) oder USB-Stick (512 KB, 2 MB, 8 MB). */
public class MediaItem extends de.marcel1853.crazypc.port.PortItem {
    public final Media media;

    public MediaItem(Properties properties, Media media) {
        super(properties);
        this.media = media;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tip, TooltipFlag flag) {
        long kb = media.capacity / 1024;
        Component size = kb >= 1024 ? Component.translatable("tooltip.crazypc.capacity_mb", kb / 1024)
                : Component.translatable("tooltip.crazypc.capacity", kb);
        tip.accept(size.copy().withStyle(ChatFormatting.GRAY));
        ProgramMedia.tooltip(stack, tip);
        Integer id = stack.get(ModComponents.DRIVE_ID.get());
        if (id != null) tip.accept(Component.translatable("tooltip.crazypc.drive_id", id).withStyle(ChatFormatting.DARK_GRAY));
    }
}
