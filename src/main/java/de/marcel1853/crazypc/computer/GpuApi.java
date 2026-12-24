package de.marcel1853.crazypc.computer;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.lua.Lua;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaFunction;
import de.marcel1853.crazypc.lua.LuaTable;

import static de.marcel1853.crazypc.lua.Args.*;

/**
 * Lua-API „gpu“: Pixelgrafik auf dem eigenen Bildschirm oder einem Monitor.
 * Koordinaten beginnen bei 1. Farben: colors.* (16 Grundfarben) oder gpu.color(i) für Palettenplatz i (0–254, GPU 3).
 */
final class GpuApi {
    /** gpu.color(i) liefert COLOR_BASE + i, damit es sich nicht mit colors.* (Zweierpotenzen) verwechseln lässt. */
    private static final int COLOR_BASE = 65536;

    private GpuApi() {
    }

    private static void reg(LuaTable t, String name, LuaFunction.Body body) {
        t.put(name, LuaFunction.of(name, body));
    }

    /** Farbe aus einem Argument → Palettenindex 0–254. */
    private static int color(Gpu gpu, Object[] a, int i, String fname) {
        long n = (long) checkNumber(a, i, fname);
        if (n >= COLOR_BASE) {
            int idx = (int) (n - COLOR_BASE);
            int max = gpu.tier() >= 3 ? PixelBuffer.CLEAR - 1 : 15;
            if (idx > max) throw new LuaError(tr("Farbe ") + idx + tr(" gibt es erst mit Grafikkarte Stufe 3"));
            return idx;
        }
        if (n > 0 && n <= 32768 && Long.bitCount(n) == 1) return Long.numberOfTrailingZeros(n);
        throw new LuaError("bad argument #" + (i + 1) + " to '" + fname + tr("' (Farbe erwartet, z. B. colors.red)"));
    }

    /** Palettenindex → Lua-Farbwert (colors.* für 0–15). */
    private static Object toLua(int idx) {
        if (idx == PixelBuffer.CLEAR) return null;
        return idx < 16 ? (double) (1 << idx) : (double) (COLOR_BASE + idx);
    }

    static LuaTable create(Computer c) {
        Gpu gpu = c.gpu;
        LuaTable api = new LuaTable();
        reg(api, "getTier", (s, a) -> ret((double) gpu.tier()));
        reg(api, "getMaxMonitors", (s, a) -> {
            Hardware hw = c.hardware();
            return ret((double) (hw == null ? 1 : hw.maxMonitors()));
        });
        reg(api, "getUsage", (s, a) -> ret(Math.round(gpu.load() * 1000) / 10.0));
        reg(api, "bind", (s, a) -> {
            gpu.requireKind();
            gpu.bind(arg(a, 0) == null ? null : checkString(a, 0, "bind"));
            return Lua.NONE;
        });
        reg(api, "getBound", (s, a) -> ret(gpu.bound()));
        reg(api, "getResolution", (s, a) -> {
            PixelBuffer p = gpu.pixels();
            return ret((double) p.width(), (double) p.height());
        });
        reg(api, "getCellSize", (s, a) -> {
            PixelBuffer p = gpu.pixels();
            return ret((double) p.cellW(), (double) p.cellH());
        });
        reg(api, "clear", (s, a) -> {
            PixelBuffer p = gpu.pixels();
            int col = arg(a, 0) == null ? PixelBuffer.CLEAR : color(gpu, a, 0, "clear");
            gpu.charge(p.width() * p.height() / 8);
            p.clear(col);
            gpu.changed();
            return Lua.NONE;
        });
        reg(api, "setPixel", (s, a) -> {
            PixelBuffer p = gpu.pixels();
            int col = color(gpu, a, 2, "setPixel");
            gpu.charge(1);
            p.set(checkInt(a, 0, "setPixel") - 1, checkInt(a, 1, "setPixel") - 1, col);
            gpu.changed();
            return Lua.NONE;
        });
        reg(api, "getPixel", (s, a) -> ret(toLua(gpu.pixels().get(checkInt(a, 0, "getPixel") - 1, checkInt(a, 1, "getPixel") - 1))));
        reg(api, "fillRect", (s, a) -> {
            PixelBuffer p = gpu.pixels();
            int col = color(gpu, a, 4, "fillRect");
            int n = p.fill(checkInt(a, 0, "fillRect") - 1, checkInt(a, 1, "fillRect") - 1, checkInt(a, 2, "fillRect"), checkInt(a, 3, "fillRect"), col);
            gpu.charge(n);
            gpu.changed();
            return Lua.NONE;
        });
        reg(api, "drawRect", (s, a) -> {
            PixelBuffer p = gpu.pixels();
            int x = checkInt(a, 0, "drawRect") - 1, y = checkInt(a, 1, "drawRect") - 1;
            int w = checkInt(a, 2, "drawRect"), h = checkInt(a, 3, "drawRect"), col = color(gpu, a, 4, "drawRect");
            int n = p.fill(x, y, w, 1, col) + p.fill(x, y + h - 1, w, 1, col) + p.fill(x, y, 1, h, col) + p.fill(x + w - 1, y, 1, h, col);
            gpu.charge(n);
            gpu.changed();
            return Lua.NONE;
        });
        reg(api, "drawLine", (s, a) -> {
            PixelBuffer p = gpu.pixels();
            int col = color(gpu, a, 4, "drawLine");
            int n = p.line(checkInt(a, 0, "drawLine") - 1, checkInt(a, 1, "drawLine") - 1,
                    checkInt(a, 2, "drawLine") - 1, checkInt(a, 3, "drawLine") - 1, col);
            gpu.charge(n);
            gpu.changed();
            return Lua.NONE;
        });
        reg(api, "drawCircle", (s, a) -> {
            PixelBuffer p = gpu.pixels();
            int col = color(gpu, a, 3, "drawCircle");
            int n = p.circle(checkInt(a, 0, "drawCircle") - 1, checkInt(a, 1, "drawCircle") - 1,
                    checkInt(a, 2, "drawCircle"), col, optBoolean(a, 4, false));
            gpu.charge(n);
            gpu.changed();
            return Lua.NONE;
        });
        reg(api, "drawImage", (s, a) -> {
            // Bild als Tabelle von Zeilen; jedes Zeichen = eine der 16 Grundfarben wie bei term.blit ("0"–"f"), " " = durchsichtig; optional vergrößert
            PixelBuffer p = gpu.pixels();
            int x0 = checkInt(a, 0, "drawImage") - 1, y0 = checkInt(a, 1, "drawImage") - 1;
            LuaTable rows = checkTable(a, 2, "drawImage");
            int scale = Math.max(1, Math.min(64, optInt(a, 3, "drawImage", 1)));
            int n = 0;
            for (int r = 1; r <= rows.length(); r++) {
                Object row = rows.get(r);
                if (!(row instanceof String line)) throw new LuaError(tr("drawImage: Zeile ") + r + tr(" ist kein Text"));
                for (int i = 0; i < line.length(); i++) {
                    int d = Character.digit(line.charAt(i), 16);
                    if (d >= 0) n += p.fill(x0 + i * scale, y0 + (r - 1) * scale, scale, scale, d);
                }
            }
            gpu.charge(n);
            gpu.changed();
            return Lua.NONE;
        });
        reg(api, "color", (s, a) -> {
            int i = checkInt(a, 0, "color");
            if (i < 0 || i >= PixelBuffer.CLEAR) throw new LuaError(tr("Palettenplatz 0–254 erwartet"));
            return ret(toLua(i));
        });
        reg(api, "setPaletteColor", (s, a) -> {
            if (gpu.tier() < 2) throw new LuaError(tr("Eigene Farben gibt es erst mit Grafikkarte Stufe 2"));
            int idx = color(gpu, a, 0, "setPaletteColor");
            int rgb = a.length >= 4
                    ? (clamp(checkInt(a, 1, "setPaletteColor")) << 16) | (clamp(checkInt(a, 2, "setPaletteColor")) << 8) | clamp(checkInt(a, 3, "setPaletteColor"))
                    : checkInt(a, 1, "setPaletteColor");
            gpu.pixels().setPaletteColor(idx, rgb);
            gpu.changed();
            return Lua.NONE;
        });
        reg(api, "getPaletteColor", (s, a) -> {
            int c0 = gpu.pixels().paletteColor(color(gpu, a, 0, "getPaletteColor"));
            return ret((double) ((c0 >> 16) & 255), (double) ((c0 >> 8) & 255), (double) (c0 & 255));
        });
        reg(api, "resetPalette", (s, a) -> {
            gpu.pixels().resetPalette();
            gpu.changed();
            return Lua.NONE;
        });
        return api;
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(255, v));
    }
}
