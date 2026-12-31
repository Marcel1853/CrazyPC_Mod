package de.marcel1853.crazypc.suit;

import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.station.PlayerLocker;
import net.minecraft.ChatFormatting;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import de.marcel1853.crazypc.port.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;

import java.util.function.Consumer;

/** Ein Modul der Technik-Rüstung. */
public class SuitModuleItem extends de.marcel1853.crazypc.port.PortItem {
    public final SuitModule module;

    public SuitModuleItem(Properties p, SuitModule module) {
        super(p);
        this.module = module;
    }

    /** Lager-Verbindung: Rechtsklick auf das eigene Spieler-Lager meldet sie dort an. */
    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        if (module != SuitModule.LOCKER || !(context.getLevel().getBlockEntity(context.getClickedPos()) instanceof PlayerLocker l)) return InteractionResult.PASS;
        if (context.getPlayer() instanceof ServerPlayer p)
            p.displayClientMessage(Component.translatable(SuitLocker.link(p, stack, l) ? "message.crazypc.suit_locker_linked" : "message.crazypc.suit_locker_foreign"), true);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tip, TooltipFlag flag) {
        tip.accept(Component.translatable("tooltip.crazypc.suit_module_" + module.slot.getName()).withStyle(ChatFormatting.GRAY));
        if (module != SuitModule.LOCKER) return;
        GlobalPos at = stack.get(ModComponents.SUIT_LOCKER.get());
        tip.accept((at == null ? Component.translatable("tooltip.crazypc.suit_locker_none") : Component.translatable("tooltip.crazypc.suit_locker_at", at.pos().toShortString())).withStyle(ChatFormatting.GRAY));
    }
}
