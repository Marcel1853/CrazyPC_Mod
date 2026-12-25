package de.marcel1853.crazypc.conduit;

import de.marcel1853.crazypc.core.init.ModComponents;
import net.minecraft.ChatFormatting;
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

import java.util.function.Consumer;

/**
 * Schraubenschlüssel: Rechtsklick auf einen Geräteanschluss öffnet sein Fenster (das macht {@link ConduitBlock}),
 * Schleichen + Rechtsklick baut die angezielte Leitung aus dem Bündel aus. Rechtsklick auf einen Block neben einer
 * Redstone-Leitung schließt sie an diesen Block an. Schleichen + Rechtsklick in die Luft wechselt, welche Leitungen man sieht.
 */
public class WrenchItem extends de.marcel1853.crazypc.port.PortItem {
    public WrenchItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Player player = ctx.getPlayer();
        // Auf einen Block neben einer Redstone-Leitung: die Leitung an ihn anschließen
        if (player != null && ctx.getLevel().getBlockEntity(ctx.getClickedPos().relative(ctx.getClickedFace())) instanceof ConduitBlockEntity beside
                && ConduitBlock.attachRedstone(ctx.getLevel(), beside, ctx.getClickedFace().getOpposite(), player)) return InteractionResult.SUCCESS;
        if (player == null || !player.isSecondaryUseActive()
                || !(ctx.getLevel().getBlockEntity(ctx.getClickedPos()) instanceof ConduitBlockEntity be)) return InteractionResult.PASS;
        int type = ConduitBlock.aimed(ctx.getLevel(), ctx.getClickedPos(), player);
        return type < 0 ? InteractionResult.PASS : ConduitItem.takeOut(ctx.getLevel(), ctx.getClickedPos(), be, type, player);
    }

    @Override
    public InteractionResult portUse(Level level, Player player, InteractionHand hand) {
        if (!player.isSecondaryUseActive()) return InteractionResult.PASS;
        ItemStack stack = player.getItemInHand(hand);
        int next = (Facades.view(stack) + 1) % Facades.VIEWS.length;
        stack.set(ModComponents.WRENCH_VIEW.get(), next);
        if (player instanceof ServerPlayer sp) sp.displayClientMessage(Component.translatable("message.crazypc.wrench_view", viewName(next)), true);
        return InteractionResult.SUCCESS;
    }

    private static Component viewName(int view) {
        return Component.translatable("message.crazypc.view_" + Facades.VIEW_NAMES[view]);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tip, TooltipFlag flag) {
        tip.accept(Component.translatable("message.crazypc.wrench_view", viewName(Facades.view(stack))).withStyle(ChatFormatting.GRAY));
        tip.accept(Component.translatable("tooltip.crazypc.wrench_view").withStyle(ChatFormatting.DARK_GRAY));
    }
}
