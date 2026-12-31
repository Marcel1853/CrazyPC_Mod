package de.marcel1853.crazypc.item;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.block.ComputerUnit;
import de.marcel1853.crazypc.block.MonitorBlockEntity;
import de.marcel1853.crazypc.block.ServerRackBlock;
import de.marcel1853.crazypc.block.ServerRackBlockEntity;
import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.Interfaces;
import de.marcel1853.crazypc.config.OsSettings.Style;
import de.marcel1853.crazypc.core.init.ModComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import de.marcel1853.crazypc.port.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Oberflächen- oder App-Stick: Rechtsklick auf einen Computer installiert, was darauf ist, der Stick bleibt erhalten.
 * Zwei Sticks lassen sich im Inventar aufeinanderlegen (Rechtsklick), dann hat einer alles von beiden.
 */
public class InterfaceItem extends de.marcel1853.crazypc.port.PortItem {
    public InterfaceItem(Properties properties) {
        super(properties);
    }

    public static int mask(ItemStack stack) {
        return stack.getOrDefault(ModComponents.INTERFACES.get(), 0);
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext ctx) {
        Level level = ctx.getLevel();
        BlockEntity be = level.getBlockEntity(ctx.getClickedPos());
        if (!(be instanceof ComputerBlockEntity || be instanceof ServerRackBlockEntity || be instanceof MonitorBlockEntity)) return InteractionResult.PASS;
        if (!(ctx.getPlayer() instanceof ServerPlayer player)) return InteractionResult.SUCCESS;
        ComputerUnit unit = unit(be, ctx);
        if (unit == null) {
            player.displayClientMessage(Component.translatable("message.crazypc.no_computer"), true);
            return InteractionResult.SUCCESS;
        }
        if (!de.marcel1853.crazypc.security.Security.check(player, unit.getBlockPos())) return InteractionResult.SUCCESS;
        int fresh = mask(stack) & ~unit.interfaces;
        if (fresh != 0) {
            unit.interfaces |= fresh;
            unit.onComputerStateChanged();   // speichern und offene Fenster aktualisieren
            level.playSound(null, ctx.getClickedPos(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.4f, 1.6f);
        }
        player.displayClientMessage(fresh == 0 ? Component.translatable("message.crazypc.interface_there")
                : Component.translatable("message.crazypc.interface_installed", names(fresh)), true);
        return InteractionResult.SUCCESS;
    }

    private static @Nullable ComputerUnit unit(BlockEntity be, UseOnContext ctx) {
        if (be instanceof ComputerBlockEntity c) return c.unit();
        if (be instanceof ServerRackBlockEntity rack) {
            BlockPos pos = ctx.getClickedPos();
            return rack.unit(ServerRackBlock.bayAt(new BlockHitResult(ctx.getClickLocation(), ctx.getClickedFace(), pos, false), pos));
        }
        if (be instanceof MonitorBlockEntity m) for (Computer c : m.getAttachedComputers()) if (c.host instanceof ComputerUnit u) return u;
        return null;
    }

    private static Component names(int mask) {
        MutableComponent out = Component.empty();
        List<Component> list = contents(mask);
        for (int i = 0; i < list.size(); i++) out.append(i == 0 ? "" : ", ").append(list.get(i));
        return out;
    }

    /** Alles, was in der Maske steckt: Oberflächen, dann Apps. */
    private static List<Component> contents(int mask) {
        List<Component> out = new ArrayList<>();
        for (Style s : Interfaces.list(mask)) out.add(name(s));
        if ((mask & Interfaces.PLANS) != 0) out.add(Component.translatable("interface.crazypc.plans"));
        return out;
    }

    private static Component name(Style s) {
        return Component.translatable("interface.crazypc." + switch (s) {
            case KLASSISCH -> "classic";
            case STARTSEITE -> "home";
            case SCHREIBTISCH -> "desk";
            case KOMMANDOZENTRALE -> "command";
        });
    }

    // ------------------------------------------------------------------ Zusammenlegen im Inventar

    @Override
    public boolean overrideOtherStackedOnMe(ItemStack self, ItemStack other, Slot slot, ClickAction click, Player player,
                                            net.minecraft.world.entity.SlotAccess carried) {
        if (click != ClickAction.SECONDARY || !slot.allowModification(player) || !merge(self, other)) return false;
        player.playSound(SoundEvents.ITEM_PICKUP, 0.5f, 1.4f);
        return true;
    }

    /** Den Inhalt von {@code from} auf {@code to} kopieren; der zweite Stick ist danach verbraucht. */
    public static boolean merge(ItemStack to, ItemStack from) {
        if (!(from.getItem() instanceof InterfaceItem) || (mask(to) | mask(from)) == mask(to)) return false;
        to.set(ModComponents.INTERFACES.get(), mask(to) | mask(from));
        from.shrink(1);
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tip, TooltipFlag flag) {
        for (Component c : contents(mask(stack))) tip.accept(Component.literal("• ").append(c).withStyle(ChatFormatting.AQUA));
        tip.accept(Component.translatable("tooltip.crazypc.interface_use").withStyle(ChatFormatting.GRAY));
        if (mask(stack) != Interfaces.EVERYTHING) tip.accept(Component.translatable("tooltip.crazypc.interface_merge").withStyle(ChatFormatting.GRAY));
    }
}
