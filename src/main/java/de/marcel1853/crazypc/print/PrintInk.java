package de.marcel1853.crazypc.print;

import de.marcel1853.crazypc.computer.Terminal;
import de.marcel1853.crazypc.core.init.ModComponents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;

/**
 * Farbtanks des Druckers, einer je Minecraft-Farbe außer Weiß (das ist das Papier). Jede Farbe auf einer Seite kostet
 * eine Einheit. Fehlt eine, wird sie gemischt – aus Schwarz, Rot, Gelb und Blau entsteht jede andere.
 */
final class PrintInk {
    static final int COLORS = 16, MAX = 512;
    /** Bedarf eines Bauplans: jede Farbe aus ihrem eigenen Tank, Mischen gilt nicht. */
    private static final int PURE = 1 << COLORS, PLAN = PURE | (1 << COLORS) - 2;
    /** Weniger Punkte als das sind nur Übergänge und zählen nicht. */
    private static final int MIN_DOTS = 32;
    /** Mischung je Farbe in der Reihenfolge von {@link DyeColor}; leer = Grundfarbe. */
    private static final int[][] MIX = {{}, {14, 4}, {14, 11}, {11}, {}, {13}, {14}, {15}, {15}, {11, 13}, {14, 11}, {}, {14, 13}, {11, 4}, {}, {}};
    /** Kartenfarbe → Tinte, −1 = noch nicht berechnet. */
    private static final byte[] INK_OF = new byte[256];

    static {
        Arrays.fill(INK_OF, (byte) -1);
    }

    final int[] level = new int[COLORS];

    static @Nullable DyeColor color(ItemStack s) {
        if (s.is(Items.INK_SAC) || s.is(Items.GLOW_INK_SAC)) return DyeColor.BLACK;
        return s.getItem() instanceof net.minecraft.world.item.DyeItem d ? d.getDyeColor() : null;
    }

    boolean accepts(ItemStack s) {
        DyeColor c = color(s);
        return c != null && c != DyeColor.WHITE && level[c.getId()] < MAX;
    }

    void fill(ItemStack s) {
        level[color(s).getId()] += s.getCount() * Printer.PAGES_PER_INK;
    }

    private static int nearest(int rgb) {
        int best = 0, dist = Integer.MAX_VALUE;
        for (int i = 0; i < COLORS; i++) {
            int c = de.marcel1853.crazypc.port.PortUtil.mapColor(PrintPage.nearest(Terminal.PALETTE[i]) & 255);
            int r = (c >> 16 & 255) - (rgb >> 16 & 255), g = (c >> 8 & 255) - (rgb >> 8 & 255), b = (c & 255) - (rgb & 255), d = r * r * 3 + g * g * 4 + b * b * 2;
            if (d < dist) {
                dist = d;
                best = i;
            }
        }
        return best;
    }

    /** Farben einer Seite als Bits. */
    static int needs(Level level, ItemStack page) {
        if (page.has(ModComponents.PLAN.get())) return PLAN;
        int[] dots = new int[COLORS];
        MapItemSavedData data = page.has(DataComponents.MAP_ID) ? level.getMapData(page.get(DataComponents.MAP_ID)) : null;
        if (data != null) for (byte b : data.colors) {
            int i = b & 255;
            if (INK_OF[i] < 0) INK_OF[i] = (byte) (i < 4 ? 0 : nearest(de.marcel1853.crazypc.port.PortUtil.mapColor(i)));
            dots[INK_OF[i]]++;
        }
        int bits = 0;
        for (int i = 1; i < COLORS; i++) if (dots[i] >= MIN_DOTS) bits |= 1 << i;
        PrintText text = page.get(ModComponents.PRINT_TEXT.get());
        return text == null ? bits : bits | 1 << nearest(text.color()) & ~1;
    }

    private static boolean take(int color, int[] left) {
        if (left[color] > 0) {
            left[color]--;
            return true;
        }
        for (int part : MIX[color]) if (!take(part, left)) return false;
        return MIX[color].length > 0;
    }

    /** Die erste Farbe, für die Tinte fehlt, sonst −1. Mit {@code use} wird die Tinte verbraucht. */
    int missing(int needs, boolean use) {
        int[] left = level.clone();
        // vorhandene Farben zuerst, damit eine Mischung sie nicht wegnimmt
        int mixed = 0;
        for (int i = 0; i < COLORS; i++) {
            if ((needs >> i & 1) == 0) continue;
            if (left[i] > 0) left[i]--;
            else if ((needs & PURE) != 0) return i;
            else mixed |= 1 << i;
        }
        for (int i = 0; i < COLORS; i++) if ((mixed >> i & 1) != 0 && !take(i, left)) return i;
        if (use) System.arraycopy(left, 0, level, 0, COLORS);
        return -1;
    }
}
