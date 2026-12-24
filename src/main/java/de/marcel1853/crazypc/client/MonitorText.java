package de.marcel1853.crazypc.client;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.computer.Terminal;
import de.marcel1853.crazypc.computer.Unicode;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Fertig vorbereiteter Text eines Monitors: eine Zeile = ein Zeichenauftrag. Damit die Zeichen im Raster stehen,
 * füllt die Schrift crazypc:space die Lücken (Abstände in halben Pixeln). Wird nur neu gebaut, wenn sich der Text ändert.
 */
final class MonitorText {
    /** Hintergrundstreifen in Zellen: von, Zeile, bis (ohne), Farbe. */
    record Strip(int from, int row, int to, int color) {
    }

    record Line(int row, FormattedCharSequence text) {
    }

    /** crazypc:space: Zeichen U+E000 + n ist (n − 32) halbe Pixel breit, n = 0…255. */
    private static final int PAD = 0xE000, PAD_ZERO = 32, PAD_MAX = 223;
    private static final Style PAD_STYLE = Style.EMPTY.withFont(
            new FontDescription.Resource(Identifier.fromNamespaceAndPath(CrazyPC.MODID, "space")));
    private static final Map<Terminal, MonitorText> CACHE = new WeakHashMap<>();

    final List<Strip> strips = new ArrayList<>();
    final List<Line> lines = new ArrayList<>();
    private final int version, fontCheck;

    /** Nur im Render-Thread aufrufen. */
    static MonitorText get(Terminal t, Font font) {
        int check = font.width("iW@");   // andere Schrift (Ressourcenpaket, Unicode-Schrift) → neu bauen
        @Nullable MonitorText m = CACHE.get(t);
        if (m == null || m.version != t.version() || m.fontCheck != check) CACHE.put(t, m = new MonitorText(t, font, check));
        return m;
    }

    private MonitorText(Terminal t, Font font, int check) {
        version = t.version();
        fontCheck = check;
        int w = t.getWidth(), h = t.getHeight();
        boolean color = t.isColor();
        for (int row = 0; row < h; row++) {
            strips(t, row, w, color);
            line(t, font, row, w, color);
        }
    }

    private void strips(Terminal t, int row, int w, boolean color) {
        int start = 0, cur = t.bgAt(0, row);
        for (int col = 1; col <= w; col++) {
            int bg = col < w ? t.bgAt(col, row) : -1;
            if (bg == cur) continue;
            if ((cur & 15) != Terminal.BLACK) strips.add(new Strip(start, row, col, Terminal.displayColor(cur, color)));
            start = col;
            cur = bg;
        }
    }

    private void line(Terminal t, Font font, int row, int w, boolean color) {
        List<FormattedCharSequence> parts = new ArrayList<>();
        int pos = 0;   // Stift in halben Pixeln
        for (int col = 0; col < w; col++) {
            int c = Unicode.at(t, col, row);
            if (c < 0) continue;
            String s = Character.toString(c);
            int x = col * MonitorRenderer.CELL_W * 2 + MonitorRenderer.CELL_W * Unicode.width(c) - font.width(s) + 1;
            pad(parts, x - pos);
            parts.add(FormattedCharSequence.codepoint(c, Style.EMPTY.withColor(Terminal.displayColor(t.fgAt(col, row), color) & 0xFFFFFF)));
            pos = x + Math.round(font.getSplitter().stringWidth(s) * 2);
        }
        if (!parts.isEmpty()) lines.add(new Line(row, FormattedCharSequence.composite(parts)));
    }

    private static void pad(List<FormattedCharSequence> parts, int half) {
        while (half != 0) {
            int step = Math.clamp(half, -PAD_ZERO, PAD_MAX);
            parts.add(FormattedCharSequence.codepoint(PAD + PAD_ZERO + step, PAD_STYLE));
            half -= step;
        }
    }
}
