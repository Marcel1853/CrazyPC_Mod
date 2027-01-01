package de.marcel1853.crazypc.plan;

import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.core.init.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import de.marcel1853.crazypc.port.TooltipDisplay;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;

/**
 * Gedruckter Bauplan für genau ein Bauwerk. In der Hand zeigt er es als Hologramm (siehe client/plan/PlanHologram);
 * wo es festgesetzt ist, steht auf dem Blatt.
 */
public class BuildPlanItem extends de.marcel1853.crazypc.port.PortItem {
    /** So weit darf die Ecke eines Bauwerks vom Spieler weg sein. */
    private static final int REACH = 600;

    public BuildPlanItem(Item.Properties properties) {
        super(properties);
    }

    public static ItemStack create(PlanInfo info) {
        ItemStack s = new ItemStack(ModItems.BUILDING_PLAN.get());
        s.set(ModComponents.PLAN.get(), info);
        return s;
    }

    /** Setzt den Plan in der Hand fest; {@code at} null löst ihn wieder. */
    public static void place(Player player, InteractionHand hand, @Nullable BlockPos at, int turn) {
        ItemStack s = player.getItemInHand(hand);
        if (!s.has(ModComponents.PLAN.get())) return;
        if (at == null) s.remove(ModComponents.PLAN_PLACE.get());
        else if (at.closerThan(player.blockPosition(), REACH)) s.set(ModComponents.PLAN_PLACE.get(), new PlanPlace(player.level().dimension(), at.immutable(), turn & 3));
    }

    /** Der Rechtsklick gehört dem Hologramm: festsetzen oder das Fenster mit dem Material öffnen. */
    @Override
    public InteractionResult portUse(Level level, Player player, InteractionHand hand) {
        if (!player.getItemInHand(hand).has(ModComponents.PLAN.get())) return InteractionResult.PASS;
        if (level.isClientSide()) de.marcel1853.crazypc.client.plan.PlanHologram.click(hand);
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        return ctx.getPlayer() == null ? InteractionResult.PASS : portUse(ctx.getLevel(), ctx.getPlayer(), ctx.getHand());
    }

    /** Beim Verschieben soll das Blatt nicht jedes Mal neu in die Hand springen. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack before, ItemStack now, boolean slotChanged) {
        return slotChanged || !before.is(now.getItem());
    }

    @Override
    public Component getName(ItemStack stack) {
        PlanInfo p = stack.get(ModComponents.PLAN.get());
        return p == null || p.name().isEmpty() ? super.getName(stack) : Component.translatable("item.crazypc.building_plan.named", p.label());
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
        PlanPlace place = stack.get(ModComponents.PLAN_PLACE.get());
        tip.accept(place == null ? Component.translatable("tooltip.crazypc.building_plan.use").withStyle(ChatFormatting.DARK_GRAY)
                : Component.translatable("tooltip.crazypc.building_plan.placed", place.at().toShortString()).withStyle(ChatFormatting.AQUA));
    }
}
