package de.marcel1853.crazypc.plan;

import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.core.init.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import de.marcel1853.crazypc.port.TooltipDisplay;

import java.util.function.Consumer;

/** Gedruckter Bauplan für genau ein Bauwerk. */
public class BuildPlanItem extends de.marcel1853.crazypc.port.PortItem {
    public BuildPlanItem(Item.Properties properties) {
        super(properties);
    }

    public static ItemStack create(PlanInfo info) {
        ItemStack s = new ItemStack(ModItems.BUILDING_PLAN.get());
        s.set(ModComponents.PLAN.get(), info);
        return s;
    }

    @Override
    public Component getName(ItemStack stack) {
        PlanInfo p = stack.get(ModComponents.PLAN.get());
        return p == null || p.name().isEmpty() ? super.getName(stack) : Component.translatable("item.crazypc.building_plan.named", p.name());
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> tip, TooltipFlag flag) {
        PlanInfo p = stack.get(ModComponents.PLAN.get());
        if (p == null) {
            tip.accept(Component.translatable("tooltip.crazypc.building_plan.empty").withStyle(ChatFormatting.GRAY));
            return;
        }
        tip.accept(Component.translatable("tooltip.crazypc.building_plan.size", p.size()).withStyle(ChatFormatting.GRAY));
        tip.accept(Component.translatable("tooltip.crazypc.building_plan.blocks", p.blocks()).withStyle(ChatFormatting.GRAY));
    }
}
