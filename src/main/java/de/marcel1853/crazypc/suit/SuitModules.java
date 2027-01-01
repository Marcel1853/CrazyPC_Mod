package de.marcel1853.crazypc.suit;

import de.marcel1853.crazypc.config.CrazyConfig;
import de.marcel1853.crazypc.core.init.ModComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Eingesteckte Module eines Rüstungsteils: jedes höchstens einmal, einzeln an- und abschaltbar. */
public final class SuitModules {
    private SuitModules() {
    }

    public static List<ItemStack> list(ItemStack piece) {
        return new ArrayList<>(piece.getOrDefault(ModComponents.SUIT_MODULES.get(), ItemContainerContents.EMPTY).nonEmptyItemCopyStream().toList());
    }

    private static void save(ItemStack piece, List<ItemStack> modules) {
        if (modules.isEmpty()) piece.remove(ModComponents.SUIT_MODULES.get());
        else piece.set(ModComponents.SUIT_MODULES.get(), ItemContainerContents.fromItems(modules));
    }

    public static boolean has(ItemStack piece, SuitModule m) {
        ItemContainerContents c = piece.get(ModComponents.SUIT_MODULES.get());
        if (c == null) return false;
        for (var t : c.nonEmptyItems()) if (SuitModule.of(t.item().value()) == m) return true;
        return false;
    }

    private static int off(ItemStack piece) {
        return piece.getOrDefault(ModComponents.SUIT_OFF.get(), 0);
    }

    public static boolean on(ItemStack piece, SuitModule m) {
        return (off(piece) & 1 << m.ordinal()) == 0 && has(piece, m);
    }

    /** false, wenn es nicht hineinpasst oder schon steckt. */
    public static boolean insert(ItemStack piece, ItemStack module) {
        SuitModule m = SuitModule.of(module);
        if (m == null || !(piece.getItem() instanceof SuitItem i) || i.slot != m.slot || has(piece, m)) return false;
        List<ItemStack> all = list(piece);
        all.add(module.split(1));
        save(piece, all);
        piece.remove(ModComponents.SUIT_OFF.get());
        return true;
    }

    /** Das zuletzt eingesteckte; leer, wenn keins steckt. */
    public static ItemStack removeLast(ItemStack piece) {
        List<ItemStack> all = list(piece);
        if (all.isEmpty()) return ItemStack.EMPTY;
        ItemStack out = all.removeLast();
        save(piece, all);
        return out;
    }

    /** An- oder abschalten; false, wenn es nicht eingesteckt ist. */
    public static boolean set(ServerPlayer p, SuitModule m, boolean on) {
        ItemStack piece = p.getItemBySlot(m.slot);
        if (!Suit.wears(p, m.slot) || !has(piece, m)) return false;
        int mask = off(piece), now = on ? mask & ~(1 << m.ordinal()) : mask | 1 << m.ordinal();
        if (now == mask) return true;
        if (now == 0) piece.remove(ModComponents.SUIT_OFF.get());
        else piece.set(ModComponents.SUIT_OFF.get(), now);
        SuitPower.update(p);
        return true;
    }

    /** Taste im Spiel: umschalten, der Sensor sucht stattdessen einmal. */
    static void key(ServerPlayer p, SuitModule m) {
        if (p.isSpectator()) return;
        if (!Suit.wears(p, m.slot) || !has(p.getItemBySlot(m.slot), m)) {
            say(p, Component.translatable("message.crazypc.suit_missing", name(m)));
        } else if (!CrazyConfig.suitModule(m.id)) {
            say(p, Component.translatable("message.crazypc.suit_forbidden", name(m)));
        } else if (m == SuitModule.SCANNER || m == SuitModule.LOCKER) {
            String problem = m == SuitModule.SCANNER ? OreScan.start(p) : SuitLocker.open(p);
            if (problem != null) say(p, Component.translatable(problem));
        } else {
            boolean on = !on(p.getItemBySlot(m.slot), m);
            set(p, m, on);
            say(p, Component.translatable(on ? "message.crazypc.suit_on" : "message.crazypc.suit_off", name(m)));
        }
    }

    private static void say(ServerPlayer p, Component text) {
        p.sendOverlayMessage(text);
    }

    static Component name(SuitModule m) {
        return Component.translatable(m == SuitModule.GLIDER ? "item.minecraft.elytra" : "item.crazypc.suit_" + m.id);
    }

    static void tooltip(ItemStack piece, EquipmentSlot slot, Consumer<Component> tip) {
        boolean any = false;
        for (SuitModule m : SuitModule.ALL) {
            if (m.slot != slot || !has(piece, m)) continue;
            any = true;
            boolean on = on(piece, m);
            tip.accept(Component.literal(on ? "● " : "○ ").append(name(m)).withStyle(on ? ChatFormatting.AQUA : ChatFormatting.DARK_GRAY));
        }
        if (!any) tip.accept(Component.translatable("tooltip.crazypc.suit_modules_empty").withStyle(ChatFormatting.DARK_GRAY));
    }

    /** Verbrauch aller laufenden Module je Tick. */
    static int use(ServerPlayer p) {
        int n = 0;
        for (SuitModule m : SuitModule.ALL) if (m.use > 0 && m.active(p)) n += m.use;
        return n + (p.isFallFlying() && SuitModule.GLIDER.active(p) ? SuitEffects.GLIDE_USE : 0);
    }
}
