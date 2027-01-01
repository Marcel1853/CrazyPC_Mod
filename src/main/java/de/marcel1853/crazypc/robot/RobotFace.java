package de.marcel1853.crazypc.robot;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.computer.PixelBuffer;
import de.marcel1853.crazypc.computer.Terminal;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaTable;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.List;

/**
 * Was der Roboter auf seinem Bildschirm zeigt: ein fertiges Gesicht oder ein eigenes Bild aus {@link #WIDTH} × {@link #HEIGHT} Punkten.
 * Eigene Bilder: je Punkt eine Ziffer 0–f wie bei paintutils, Leerzeichen = durchsichtig.
 */
public final class RobotFace {
    public static final int WIDTH = 26, HEIGHT = 22;
    /** Der Roboter sucht sich das Gesicht selbst aus. */
    public static final RobotFace AUTO = new RobotFace("auto");
    public static final List<String> NAMES = List.of("normal", "work", "tired", "error", "off");
    private static final String DIGITS = "0123456789abcdef";

    public final String name;
    /** Nur beim eigenen Bild, sonst leer. */
    public final String pixels;
    public final int[] colors;

    private RobotFace(String name) {
        this(name, "", new int[0]);
    }

    private RobotFace(String name, String pixels, int[] colors) {
        this.name = name;
        this.pixels = pixels;
        this.colors = colors;
    }

    public boolean own() {
        return !pixels.isEmpty();
    }

    public boolean same(RobotFace f) {
        return name.equals(f.name) && pixels.equals(f.pixels) && Arrays.equals(colors, f.colors);
    }

    /** Aus dem gespeicherten oder übertragenen Zustand; Unbekanntes wird zu „auto“. */
    public static RobotFace load(String name, String pixels, int @Nullable [] colors) {
        if (pixels.length() == WIDTH * HEIGHT && colors != null && colors.length == 16) return new RobotFace("own", pixels, colors);
        return NAMES.contains(name) ? new RobotFace(name) : AUTO;
    }

    public static RobotFace named(String name) {
        if (!name.equals("auto") && !NAMES.contains(name)) throw new LuaError(tr("Dieses Gesicht gibt es nicht: ") + name + " (auto, " + String.join(", ", NAMES) + ")");
        return load(name, "", null);
    }

    /** Eigenes Gesicht: Zeilen als Text oder als Bild aus paintutils; kleinere Bilder landen in der Mitte. */
    public static RobotFace own(LuaTable rows, @Nullable LuaTable colors) {
        int h = rows.length();
        if (h == 0 || h > HEIGHT) throw size();
        String[] lines = new String[h];
        int w = 1;
        for (int y = 0; y < h; y++) {
            lines[y] = line(rows.get(y + 1), WIDTH);
            w = Math.max(w, lines[y].length());
        }
        if (w > WIDTH) throw size();
        char[] px = new char[WIDTH * HEIGHT];
        Arrays.fill(px, ' ');
        int left = (WIDTH - w) / 2, top = (HEIGHT - h) / 2;
        for (int y = 0; y < h; y++)
            for (int x = 0; x < lines[y].length(); x++) {
                char c = Character.toLowerCase(lines[y].charAt(x));
                if (DIGITS.indexOf(c) >= 0) px[(top + y) * WIDTH + left + x] = c;
            }
        int[] palette = Arrays.copyOf(Terminal.PALETTE, 16);
        for (int i = 0; colors != null && i < 16; i++)
            if (colors.get(DIGITS.substring(i, i + 1)) instanceof Number n) palette[i] = 0xFF000000 | n.intValue() & 0xFFFFFF;
        return new RobotFace("own", new String(px), palette);
    }

    /** Eine Bildzeile als Ziffern; auch für das Gesicht der Rüstung. */
    public static String line(Object row, int width) {
        if (row instanceof String s) return s;
        if (!(row instanceof LuaTable t)) throw new LuaError(tr("Ein Gesicht besteht aus Zeilen mit Ziffern 0–f"));
        StringBuilder out = new StringBuilder();
        for (int x = 1; x <= Math.min(t.length(), width + 1); x++) {   // Farben wie colors.red, 0 = leer
            int c = t.get(x) instanceof Number n ? n.intValue() : 0;
            out.append(c <= 0 ? ' ' : DIGITS.charAt(Math.min(15, Integer.numberOfTrailingZeros(c))));
        }
        return out.toString();
    }

    private static LuaError size() {
        return new LuaError(tr("Ein Gesicht hat höchstens 26 × 22 Punkte"));
    }

    /** Für die Anzeige auf dem Client. */
    public PixelBuffer image() {
        PixelBuffer p = new PixelBuffer(WIDTH, HEIGHT, 1, 1);
        for (int i = 0; i < 16; i++) p.setPaletteColor(i, colors[i]);
        for (int i = 0; i < pixels.length(); i++) {
            int c = DIGITS.indexOf(pixels.charAt(i));
            if (c >= 0) p.set(i % WIDTH, i / WIDTH, c);
        }
        return p;
    }
}
