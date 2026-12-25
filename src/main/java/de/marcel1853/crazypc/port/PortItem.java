package de.marcel1853.crazypc.port;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Item mit den Methoden neuerer Minecraft-Versionen. */
public class PortItem extends Item {
    public PortItem(Properties p) {
        super(p);
    }

    @Override
    public final InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        InteractionResult r = portUse(level, player, hand);
        return new InteractionResultHolder<>(r, player.getItemInHand(hand));
    }

    public InteractionResult portUse(Level level, Player player, InteractionHand hand) {
        return super.use(level, player, hand).getResult();
    }

    @Override
    public final void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        appendHoverText(stack, ctx, TooltipDisplay.DEFAULT, lines::add, flag);
    }

    public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
    }
}
