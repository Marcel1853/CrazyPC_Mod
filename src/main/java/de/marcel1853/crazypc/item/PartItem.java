package de.marcel1853.crazypc.item;

import de.marcel1853.crazypc.computer.PartKind;
import de.marcel1853.crazypc.computer.ProgramMedia;
import de.marcel1853.crazypc.core.init.ModComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import de.marcel1853.crazypc.port.TooltipDisplay;

import java.util.function.Consumer;

/** Ein Computerteil (CPU, RAM, Speicher, Kühlung, Grafik- und Soundkarte). */
public class PartItem extends de.marcel1853.crazypc.port.PortItem {
    public final PartKind kind;

    public PartItem(PartKind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tip, TooltipFlag flag) {
        ChatFormatting g = ChatFormatting.GRAY;
        if (kind.creative()) tip.accept(Component.translatable("tooltip.crazypc.creative_part").withStyle(ChatFormatting.LIGHT_PURPLE));
        switch (kind.slot) {
            case CPU -> {
                tip.accept(Component.translatable("tooltip.crazypc.cpu_speed", kind.stepsPerTick).withStyle(g));
                tip.accept(Component.translatable("tooltip.crazypc.energy_range", fmt(kind.feIdle), fmt(kind.feIdle + kind.feLoad)).withStyle(g));
                tip.accept(Component.translatable("tooltip.crazypc.heat", fmt(kind.heat)).withStyle(g));
            }
            case RAM -> {
                tip.accept(Component.translatable("tooltip.crazypc.ram_size", kind.tableLimit * 48 / 1024).withStyle(g));
                tip.accept(Component.translatable("tooltip.crazypc.energy", fmt(kind.feIdle)).withStyle(g));
            }
            case STORAGE -> {
                tip.accept(Component.translatable("tooltip.crazypc.capacity", kind.capacity / 1024).withStyle(g));
                tip.accept(Component.translatable("tooltip.crazypc.access", kind.accessCost).withStyle(g));
                tip.accept(Component.translatable("tooltip.crazypc.energy", fmt(kind.feIdle)).withStyle(g));
                ProgramMedia.tooltip(stack, tip);
                Integer id = stack.get(ModComponents.DRIVE_ID.get());
                if (id != null) tip.accept(Component.translatable("tooltip.crazypc.drive_id", id).withStyle(ChatFormatting.DARK_GRAY));
            }
            case GPU -> {
                tip.accept(Component.translatable("tooltip.crazypc.gpu_pixels", kind.cellW, kind.cellH).withStyle(g));
                tip.accept(Component.translatable("tooltip.crazypc.gpu_colors", kind.tier >= 3 ? 255 : 16).withStyle(g));
                tip.accept(Component.translatable("tooltip.crazypc.gpu_monitors", kind.maxMonitors).withStyle(g));
                tip.accept(Component.translatable("tooltip.crazypc.gpu_holo", kind.holoParts).withStyle(g));
                tip.accept(Component.translatable("tooltip.crazypc.energy_range", fmt(kind.feIdle), fmt(kind.feIdle + kind.feLoad)).withStyle(g));
                tip.accept(Component.translatable("tooltip.crazypc.heat", fmt(kind.heat)).withStyle(g));
            }
            case SOUND -> {
                tip.accept(Component.translatable("tooltip.crazypc.sound_boxes", kind.maxSpeakers, kind.maxSubwoofers).withStyle(g));
                tip.accept(Component.translatable("tooltip.crazypc.energy_range", fmt(kind.feIdle),
                        fmt(kind.feIdle + kind.feLoad * (kind.maxSpeakers + kind.maxSubwoofers))).withStyle(g));
                tip.accept(Component.translatable("tooltip.crazypc.heat", fmt(kind.heat)).withStyle(g));
            }
            case COOLING -> {
                if (kind == de.marcel1853.crazypc.computer.PartKind.WATER_BLOCK) {
                    tip.accept(Component.translatable("tooltip.crazypc.water_block",
                            fmt(de.marcel1853.crazypc.conduit.CoolingLoops.MAX_PER_BLOCK)).withStyle(g));
                    tip.accept(Component.translatable("tooltip.crazypc.water_block_hint").withStyle(ChatFormatting.DARK_GRAY));
                    return;
                }
                tip.accept(Component.translatable("tooltip.crazypc.cooling", fmt(kind.cooling)).withStyle(g));
                tip.accept(Component.translatable("tooltip.crazypc.energy", fmt(kind.feIdle)).withStyle(g));
            }
        }
    }

    private static String fmt(double d) {
        return d == Math.floor(d) ? Integer.toString((int) d) : String.format(java.util.Locale.ROOT, "%.2f", d);
    }
}
