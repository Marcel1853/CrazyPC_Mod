package de.marcel1853.crazypc.print;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.computer.PixelBuffer;
import de.marcel1853.crazypc.computer.Terminal;
import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.core.init.ModItems;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaTable;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;

/** Eine Druckseite: 128 × 128 Punkte in den Farben einer Minecraft-Karte, damit jeder Rahmen sie anzeigen kann. */
final class PrintPage {
    static final int SIDE = 128, MAX_TITLE = 48;
    private static final byte PAPER = MapColor.SNOW.getPackedId(MapColor.Brightness.HIGH);
    /** Nächste Kartenfarbe je Farbton (5 Bit je Kanal), 0 = noch nicht berechnet. */
    private static final byte[] NEAREST = new byte[1 << 15];

    final byte[] dots = new byte[SIDE * SIDE];

    PrintPage() {
        Arrays.fill(dots, PAPER);
    }

    static byte nearest(int argb) {
        int r = argb >> 16 & 255, g = argb >> 8 & 255, b = argb & 255, key = r >> 3 << 10 | g >> 3 << 5 | b >> 3;
        if (NEAREST[key] != 0) return NEAREST[key];
        int best = PAPER, dist = Integer.MAX_VALUE;
        for (int id = 4; id < 62 * 4; id++) {
            if (MapColor.byId(id >> 2) == MapColor.NONE) continue;
            int c = MapColor.getColorFromPackedId(id), dr = (c >> 16 & 255) - r, dg = (c >> 8 & 255) - g, db = (c & 255) - b;
            int d = dr * dr * 3 + dg * dg * 4 + db * db * 2;
            if (d < dist) {
                dist = d;
                best = id;
            }
        }
        return NEAREST[key] = (byte) best;
    }

    /** Bild wie bei gpu.drawImage: Zeilen aus 0–f, Leerzeichen bleibt Papier. So groß wie möglich und mittig. */
    PrintPage image(LuaTable rows) {
        int h = (int) rows.length(), w = 0;
        String[] lines = new String[Math.max(0, Math.min(h, SIDE + 1))];
        for (int i = 0; i < lines.length; i++) {
            if (!(rows.get(i + 1) instanceof String s)) throw new LuaError(tr("Bild: Zeile ") + (i + 1) + tr(" ist kein Text"));
            lines[i] = s;
            w = Math.max(w, s.length());
        }
        if (w == 0) throw new LuaError(tr("Das Bild ist leer"));
        if (w > SIDE || h > SIDE) throw new LuaError(tr("Das Bild ist zu groß, höchstens 128 × 128"));
        int scale = Math.min(SIDE / w, SIDE / h), x0 = (SIDE - w * scale) / 2, y0 = (SIDE - h * scale) / 2;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < lines[y].length(); x++) {
                int d = Character.digit(lines[y].charAt(x), 16);
                if (d < 0) continue;
                byte c = nearest(Terminal.PALETTE[d]);
                for (int sy = 0; sy < scale; sy++) Arrays.fill(dots, (y0 + y * scale + sy) * SIDE + x0 + x * scale, (y0 + y * scale + sy) * SIDE + x0 + (x + 1) * scale, c);
            }
        }
        return this;
    }

    /** Was die Grafikkarte gemalt hat, passend verkleinert oder vergrößert. */
    PrintPage screen(PixelBuffer p) {
        int[] argb;
        int w, h;
        synchronized (p) {
            w = p.width();
            h = p.height();
            argb = new int[w * h];
            for (int i = 0; i < argb.length; i++) {
                int c = p.get(i % w, i / w);
                argb[i] = c == PixelBuffer.CLEAR ? 0 : p.paletteColor(c);
            }
        }
        double step = Math.max(w, h) / (double) SIDE;
        int tw = Math.clamp((int) Math.round(w / step), 1, SIDE), th = Math.clamp((int) Math.round(h / step), 1, SIDE);
        int x0 = (SIDE - tw) / 2, y0 = (SIDE - th) / 2;
        for (int y = 0; y < th; y++) {
            for (int x = 0; x < tw; x++) {
                int c = average(argb, w, h, x * step, y * step, step);
                if (c != 0) dots[(y0 + y) * SIDE + x0 + x] = nearest(c);
            }
        }
        return this;
    }

    /** Mittlere Farbe des Feldes; durchsichtig, wenn dort überwiegend nichts gemalt ist. */
    private static int average(int[] argb, int w, int h, double fx, double fy, double step) {
        int x1 = Math.min(w - 1, (int) fx), y1 = Math.min(h - 1, (int) fy);
        int x2 = Math.clamp((int) Math.ceil(fx + step), x1 + 1, w), y2 = Math.clamp((int) Math.ceil(fy + step), y1 + 1, h);
        int r = 0, g = 0, b = 0, n = 0;
        for (int y = y1; y < y2; y++) {
            for (int x = x1; x < x2; x++) {
                int c = argb[y * w + x];
                if (c == 0) continue;
                r += c >> 16 & 255;
                g += c >> 8 & 255;
                b += c & 255;
                n++;
            }
        }
        return n * 2 < (x2 - x1) * (y2 - y1) ? 0 : 0xFF000000 | r / n << 16 | g / n << 8 | b / n;
    }

    /** Legt die Karte an und macht einen Ausdruck daraus. */
    ItemStack toItem(ServerLevel level, @Nullable PrintText text, @Nullable String title) {
        MapItemSavedData data = MapItemSavedData.createFresh(0, 0, (byte) 0, false, false, level.dimension()).locked();
        System.arraycopy(dots, 0, data.colors, 0, dots.length);
        MapId id = level.getFreeMapId();
        level.setMapData(id, data);
        ItemStack s = new ItemStack(ModItems.PRINTOUT.get());
        s.set(DataComponents.MAP_ID, id);
        s.set(DataComponents.TOOLTIP_DISPLAY, net.minecraft.world.item.component.TooltipDisplay.DEFAULT.withHidden(DataComponents.MAP_ID, true));   // Maßstab und Stufe sagen hier nichts
        if (text != null) s.set(ModComponents.PRINT_TEXT.get(), text);
        if (title != null && !title.isBlank()) s.set(DataComponents.ITEM_NAME, Component.literal(title.length() > MAX_TITLE ? title.substring(0, MAX_TITLE) : title));
        return s;
    }
}
