package de.marcel1853.crazypc.security;

import de.marcel1853.crazypc.door.KeycardItem;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/** Karte für den Sicherheitsblock: Ein Spieler bindet sie an sich, der Besitzer des Netzes steckt sie ein. */
public class SecurityCardItem extends Item {
    public SecurityCardItem(Properties properties) {
        super(properties);
    }

    /** Gebundene Sicherheitskarte? */
    static boolean isBound(ItemStack s) {
        return s.getItem() instanceof SecurityCardItem && !KeycardItem.owner(s).isNone();
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        return KeycardItem.bind(player, hand);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tip, TooltipFlag flag) {
        PlayerRef owner = KeycardItem.owner(stack);
        if (owner.isNone()) tip.accept(Component.translatable("tooltip.crazypc.card_bind").withStyle(ChatFormatting.DARK_GRAY));
        else tip.accept(Component.translatable("tooltip.crazypc.card_owner", owner.name()).withStyle(ChatFormatting.AQUA));
    }
}
