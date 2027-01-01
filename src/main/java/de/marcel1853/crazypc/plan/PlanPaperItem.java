package de.marcel1853.crazypc.plan;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import de.marcel1853.crazypc.port.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/** Blaupausenpapier: zum Drucken, und in der Hand nimmt es ein eigenes Bauwerk über zwei Ecken auf (siehe client/plan/PlanFrame). */
public class PlanPaperItem extends de.marcel1853.crazypc.port.PortItem {
    public PlanPaperItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult portUse(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) de.marcel1853.crazypc.client.plan.PlanFrame.click();
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        return ctx.getPlayer() == null ? InteractionResult.PASS : portUse(ctx.getLevel(), ctx.getPlayer(), ctx.getHand());
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> tip, TooltipFlag flag) {
        tip.accept(Component.translatable("tooltip.crazypc.plan_paper.print").withStyle(ChatFormatting.GRAY));
        tip.accept(Component.translatable("tooltip.crazypc.plan_paper.capture").withStyle(ChatFormatting.DARK_GRAY));
    }
}
