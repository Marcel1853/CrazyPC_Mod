package de.marcel1853.crazypc.tablet;

import de.marcel1853.crazypc.config.CrazyConfig;
import de.marcel1853.crazypc.core.init.ModComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Akku des Tablets: wird leer, solange sein Bildschirm offen ist, und lädt in der Powercell. */
public final class TabletBattery {
    /** Reicht für gut 20 Minuten Bildschirm. */
    public static final int CAPACITY = 100_000, USE = 4;
    /** Laden in FE je Tick: leer bis voll in 10 Sekunden. */
    public static final int CHARGE = 500;

    /** Wer gerade über ein Tablet zuschaut, und bis wann schon abgerechnet ist. */
    private record View(BlockPos pos, long paid) {
    }

    private static final Map<UUID, View> VIEWS = new ConcurrentHashMap<>();

    private TabletBattery() {
    }

    public static int get(ItemStack tablet) {
        return Math.max(0, Math.min(CAPACITY, tablet.getOrDefault(ModComponents.TABLET_CHARGE.get(), CAPACITY)));
    }

    public static void set(ItemStack tablet, int charge) {
        tablet.set(ModComponents.TABLET_CHARGE.get(), Math.max(0, Math.min(CAPACITY, charge)));
    }

    /** Ist Strom in der Konfiguration ausgeschaltet, braucht auch das Tablet keinen. */
    public static boolean usable(ItemStack tablet) {
        return !CrazyConfig.energyEnabled() || get(tablet) > 0;
    }

    /** Bildschirm über das Tablet geöffnet: ab jetzt wird abgerechnet. */
    public static void opened(ServerPlayer p, BlockPos pos) {
        VIEWS.put(p.getUUID(), new View(pos.immutable(), p.level().getGameTime()));
    }

    /** Bildschirm am Gerät selbst geöffnet oder Spieler weg: das Tablet ist aus. */
    public static void closed(UUID player) {
        VIEWS.remove(player);
    }

    /** Verbrauch abrechnen; false = der Akku ist gerade leer geworden. */
    static boolean pay(ServerPlayer p, BlockPos pos) {
        View v = VIEWS.get(p.getUUID());
        if (v == null || !v.pos().equals(pos) || !CrazyConfig.energyEnabled()) return true;
        long now = p.level().getGameTime(), ticks = now - v.paid();
        if (ticks >= 0 && ticks < 20) return true;
        VIEWS.put(p.getUUID(), new View(v.pos(), now));
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            TabletLink link = s.get(ModComponents.TABLET.get());
            if (link == null || !link.pos().pos().equals(pos) || get(s) <= 0) continue;
            set(s, get(s) - USE * (int) Math.max(20, Math.min(40, ticks)));
            if (get(s) > 0) return true;
        }
        VIEWS.remove(p.getUUID());
        return false;
    }

    /** Welt geschlossen, siehe {@link de.marcel1853.crazypc.core.WorldMemory}. */
    public static void forgetAll() {
        VIEWS.clear();
    }
}
