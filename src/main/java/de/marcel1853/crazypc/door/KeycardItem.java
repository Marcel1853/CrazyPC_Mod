package de.marcel1853.crazypc.door;

import de.marcel1853.crazypc.computer.Ids;
import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.security.PlayerRef;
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
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/** Keycard: Ihre feste Nummer bekommt sie, wenn sie zum ersten Mal an einen Kartenleser gehalten wird. */
public class KeycardItem extends de.marcel1853.crazypc.port.PortItem {
    public KeycardItem(Properties properties) {
        super(properties);
    }

    /** An wen die Karte gebunden ist. */
    public static PlayerRef owner(ItemStack stack) {
        return stack.getOrDefault(ModComponents.CARD_OWNER.get(), PlayerRef.NONE);
    }

    /** Schleichen + Rechtsklick: Karte an sich binden, noch einmal löst sie wieder. */
    @Override
    public InteractionResult portUse(Level level, Player player, InteractionHand hand) {
        return bind(player, hand);
    }

    /** Schleichen + Rechtsklick mit einer Karte: an den Spieler binden oder wieder lösen. */
    public static InteractionResult bind(Player player, InteractionHand hand) {
        if (!player.isSecondaryUseActive()) return InteractionResult.PASS;
        if (!(player instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;
        ItemStack stack = player.getItemInHand(hand);
        PlayerRef owner = owner(stack);
        if (owner.is(player.getUUID())) {
            stack.remove(ModComponents.CARD_OWNER.get());
            DoorLock.say(sp, "card_unbound");
        } else if (!owner.isNone()) DoorLock.say(sp, "card_foreign", owner.name());
        else {
            if (stack.getCount() == 1) stack.set(ModComponents.CARD_OWNER.get(), PlayerRef.of(player));
            else {
                ItemStack one = stack.split(1);
                one.set(ModComponents.CARD_OWNER.get(), PlayerRef.of(player));
                player.getInventory().placeItemBackInInventory(one);
            }
            DoorLock.say(sp, "card_bound", player.getScoreboardName());
        }
        return InteractionResult.SUCCESS;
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
        player.getInventory().placeItemBackInInventory(one);
        return fresh;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tip, TooltipFlag flag) {
        Integer id = stack.get(ModComponents.CARD_ID.get());
        tip.accept((id == null ? Component.translatable("tooltip.crazypc.card_new") : Component.translatable("tooltip.crazypc.card_id", id)).withStyle(ChatFormatting.GRAY));
        PlayerRef owner = owner(stack);
        if (owner.isNone()) tip.accept(Component.translatable("tooltip.crazypc.card_bind").withStyle(ChatFormatting.DARK_GRAY));
        else tip.accept(Component.translatable("tooltip.crazypc.card_owner", owner.name()).withStyle(ChatFormatting.AQUA));
    }
}
