package de.marcel1853.crazypc.client.os;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.api.CrazyPcApi;
import de.marcel1853.crazypc.api.ProgramLanguage;
import de.marcel1853.crazypc.client.Theme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Util;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** Zeichnet eine Datei mit Zeilennummern und Syntaxfarben; rechnet Mausposition in Zeile/Spalte um. */
final class CodeView {
    static final int LINE_H = 10, PAD = 4, MAP_W = 70, MAP_LINE = 2;
    static int BG = 0xFF0D1016, GUTTER_BG = 0xFF0D1016, CURRENT_LINE = 0xFF151A23, SELECTION = 0x553DA9FC;

    static int[] colors() {
        return new int[]{BG, GUTTER_BG, CURRENT_LINE, SELECTION};
    }

    static void setColors(int[] c) {
        BG = c[0];
        GUTTER_BG = c[1];
        CURRENT_LINE = c[2];
        SELECTION = c[3];
    }

    /** Eine geöffnete Datei (Tab). */
    static final class Tab {
        final String path;
        EditorBuffer buf = new EditorBuffer("");
        boolean loading = true;
        int scrollY, scrollX;

        Tab(String path) {
            this.path = path;
        }

        String name() {
            return FsCache.name(path);
        }

        boolean isLua() {
            return path.endsWith(".lua");
        }

        /** Sprache einer anderen Mod oder null (Lua, Text). */
        @Nullable ProgramLanguage language() {
            return isLua() ? null : CrazyPcApi.languageOf(path);
        }

        boolean colored() {
            return isLua() || language() != null;
        }

        String languageName() {
            ProgramLanguage l = language();
            return isLua() ? "Lua" : l != null ? l.name() : "Text";
        }

        String commentMark() {
            ProgramLanguage l = language();
            return l == null ? "--" : l.style().lineComment();
        }
    }

    private final LuaHighlighter highlighter = new LuaHighlighter();
    int x, y, w, h;
    /** Code-Übersicht rechts (wie in VS Code); nur wenn genug Platz ist. */
    boolean mapVisible = true;
    private long lastEdit;

    void layout(int x, int y, int w, int h) {
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
    }

    /** Breite der Übersicht (0, wenn ausgeblendet oder zu wenig Platz). */
    int mapWidth() {
        return mapVisible && w > 260 ? MAP_W : 0;
    }

    /** Breite der Textfläche ohne Übersicht. */
    private int textW() {
        return w - mapWidth();
    }

    int visibleLines() {
        return Math.max(1, (h - PAD) / LINE_H);
    }

    private int gutter(Font font, Tab t) {
        return font.width(String.valueOf(t.buf.lines.size())) + 16;
    }

    private void highlight(Tab t) {
        ProgramLanguage l = t.language();
        highlighter.update(t.buf, l == null ? null : l.style());
    }

    void touched() {
        lastEdit = Util.getMillis();
    }

    void render(GuiGraphicsExtractor g, Font font, Tab t, int mx, int my) {
        EditorBuffer b = t.buf;
        g.fill(x, y, x + w, y + h, BG);
        if (t.loading) {
            g.centeredText(font, tr("Lädt …"), x + w / 2, y + h / 2 - 4, Theme.MUTED);
            return;
        }
        if (t.colored()) highlight(t);
        int gut = gutter(font, t);
        int textX = x + gut - t.scrollX;
        int first = t.scrollY, last = Math.min(b.lines.size() - 1, first + visibleLines());
        int[] sel = b.hasSelection() ? b.selection() : null;

        int tw = textW();
        g.enableScissor(x, y, x + tw, y + h);
        for (int i = first; i <= last; i++) {
            int ly = y + PAD + (i - first) * LINE_H;
            String l = b.lines.get(i);
            if (i == b.line && sel == null) g.fill(x + gut - 4, ly - 1, x + tw, ly + LINE_H - 1, CURRENT_LINE);
            // Auswahl
            if (sel != null && i >= sel[0] && i <= sel[2]) {
                int a = i == sel[0] ? sel[1] : 0, e = i == sel[2] ? sel[3] : l.length();
                int sx = textX + font.width(l.substring(0, a));
                int ex = textX + font.width(l.substring(0, e)) + (i < sel[2] ? 4 : 0);
                g.fill(Math.max(sx, x + gut - 2), ly - 1, ex, ly + LINE_H - 1, SELECTION);
            }
            // Einrückungslinien
            int ind = l.length() - l.stripLeading().length();
            for (int k = 2; k <= ind && !l.isBlank(); k += 2) {
                int gx = textX + font.width(" ".repeat(k - 2));
                if (gx > x + gut) g.fill(gx, ly - 1, gx + 1, ly + LINE_H - 1, 0xFF1E2430);
            }
            drawLine(g, font, t, i, l, textX, ly);
        }
        // Cursor
        boolean blink = (Util.getMillis() - lastEdit) < 500 || (Util.getMillis() / 500) % 2 == 0;
        if (blink && b.line >= first && b.line <= last) {
            int cx = textX + font.width(b.cur().substring(0, b.col));
            int cy = y + PAD + (b.line - first) * LINE_H;
            if (cx >= x + gut - 1) g.fill(cx, cy - 1, cx + 1, cy + LINE_H - 1, Theme.ACCENT);
        }
        g.disableScissor();

        // Zeilennummern über dem Text (damit horizontal gescrollter Text darunter verschwindet)
        g.fill(x, y, x + gut - 4, y + h, GUTTER_BG);
        for (int i = first; i <= last; i++) {
            int ly = y + PAD + (i - first) * LINE_H;
            String num = String.valueOf(i + 1);
            int c = i == b.line ? Theme.TEXT : 0xFF4A5263;
            g.text(font, num, x + gut - 10 - font.width(num), ly, c, false);
        }
        drawScrollbar(g, t);
        if (mapWidth() > 0) drawMap(g, t, mx, my);
    }

    // ---------------- Übersicht ----------------

    /** Erste Zeile, die in der Übersicht oben steht (bei langen Dateien wandert die Übersicht mit). */
    private int mapFirst(Tab t) {
        int n = t.buf.lines.size(), fit = (h - 4) / MAP_LINE;
        if (n <= fit) return 0;
        int max = Math.max(1, n - visibleLines());
        return (int) ((long) (n - fit) * Math.min(t.scrollY, max) / max);
    }

    private void drawMap(GuiGraphicsExtractor g, Tab t, int mx, int my) {
        int mx0 = x + w - MAP_W;
        EditorBuffer b = t.buf;
        g.fill(mx0, y, x + w, y + h, 0xFF0B0E13);
        g.fill(mx0, y, mx0 + 1, y + h, 0xFF1A1F29);
        int first = mapFirst(t), fit = (h - 4) / MAP_LINE;
        // sichtbarer Ausschnitt
        int vy = y + 2 + (t.scrollY - first) * MAP_LINE, vh = visibleLines() * MAP_LINE;
        boolean hover = mx >= mx0 && mx < x + w && my >= y && my < y + h;
        g.fill(mx0 + 1, Math.max(y, vy), x + w, Math.min(y + h, vy + vh), hover ? 0x33FFFFFF : 0x1EFFFFFF);
        g.enableScissor(mx0 + 1, y, x + w, y + h);
        int maxChars = MAP_W - 8;
        for (int i = first; i < Math.min(b.lines.size(), first + fit); i++) {
            String l = b.lines.get(i);
            if (l.isBlank()) continue;
            int ly = y + 2 + (i - first) * MAP_LINE;
            int lx = mx0 + 4;
            if (!t.colored()) {
                int s = l.length() - l.stripLeading().length();
                g.fill(lx + Math.min(s, maxChars), ly, lx + Math.min(l.length(), maxChars), ly + 1, 0x88A9B1C2);
                continue;
            }
            int pos = 0;
            for (LuaHighlighter.Span s : highlighter.spans(b, i)) {
                if (s.start() > pos) mapRun(g, l, pos, s.start(), lx, ly, maxChars, 0x88C9D1DE);
                mapRun(g, l, s.start(), s.end(), lx, ly, maxChars, Theme.alpha(s.color(), 0xCC));
                pos = s.end();
            }
            if (pos < l.length()) mapRun(g, l, pos, l.length(), lx, ly, maxChars, 0x88C9D1DE);
        }
        if (b.line >= first && b.line < first + fit) {
            int cy = y + 2 + (b.line - first) * MAP_LINE;
            g.fill(mx0 + 1, cy, mx0 + 3, cy + MAP_LINE, Theme.ACCENT);
        }
        g.disableScissor();
    }

    /** Zeichnet einen Textabschnitt als Balken (1 px je Zeichen, Leerzeichen bleiben frei). */
    private static void mapRun(GuiGraphicsExtractor g, String l, int from, int to, int lx, int ly, int maxChars, int color) {
        int a = -1;
        for (int i = from; i <= Math.min(to, maxChars); i++) {
            boolean ink = i < to && i < l.length() && l.charAt(i) != ' ';
            if (ink && a < 0) a = i;
            if (!ink && a >= 0) {
                g.fill(lx + a, ly, lx + i, ly + 1, color);
                a = -1;
            }
        }
    }

    boolean onMap(double mx, double my) {
        return mapWidth() > 0 && mx >= x + w - MAP_W && mx < x + w && my >= y && my < y + h;
    }

    /** Springt so, dass die angeklickte Zeile der Übersicht in der Mitte steht. */
    void mapJump(Tab t, double my) {
        int line = mapFirst(t) + (int) ((my - y - 2) / MAP_LINE);
        t.scrollY = line - visibleLines() / 2;
        clampScroll(t);
    }

    private void drawLine(GuiGraphicsExtractor g, Font font, Tab t, int i, String l, int textX, int ly) {
        if (!t.colored()) {
            g.text(font, l, textX, ly, Theme.TEXT, false);
            return;
        }
        List<LuaHighlighter.Span> spans = highlighter.spans(t.buf, i);
        int px = textX, pos = 0;
        for (LuaHighlighter.Span s : spans) {
            if (s.start() > pos) px += font.width(l.substring(pos, s.start()));
            String part = l.substring(s.start(), s.end());
            if (px < x + w) g.text(font, part, px, ly, s.color(), false);
            px += font.width(part);
            pos = s.end();
        }
    }

    private void drawScrollbar(GuiGraphicsExtractor g, Tab t) {
        int vis = visibleLines(), n = t.buf.lines.size();
        if (n <= vis) return;
        int max = Math.max(1, n - vis / 2);
        int bh = Math.max(12, h * vis / (n + vis));
        int by = y + (int) ((long) (h - bh) * Math.min(t.scrollY, max) / max);
        Theme.round(g, x + textW() - 4, by, 3, bh, 1, 0x663A4254);
    }

    /** Scrollt so, dass der Cursor sichtbar ist. */
    void reveal(Font font, Tab t) {
        EditorBuffer b = t.buf;
        int vis = visibleLines();
        if (b.line < t.scrollY) t.scrollY = b.line;
        if (b.line >= t.scrollY + vis) t.scrollY = b.line - vis + 1;
        clampScroll(t);
        int gut = gutter(font, t);
        int cx = font.width(b.cur().substring(0, b.col));
        int area = textW() - gut - 10;
        if (cx - t.scrollX > area) t.scrollX = cx - area;
        if (cx - t.scrollX < 0) t.scrollX = Math.max(0, cx - 20);
    }

    void clampScroll(Tab t) {
        int max = Math.max(0, t.buf.lines.size() - visibleLines() / 2);
        t.scrollY = Math.max(0, Math.min(max, t.scrollY));
    }

    void scroll(Tab t, double amount) {
        t.scrollY -= (int) Math.round(amount * 3);
        clampScroll(t);
    }

    /** {Zeile, Spalte} unter der Maus. */
    int[] hit(Font font, Tab t, double mx, double my) {
        EditorBuffer b = t.buf;
        int l = t.scrollY + (int) Math.floor((my - y - PAD + 1) / LINE_H);
        l = Math.max(0, Math.min(b.lines.size() - 1, l));
        String s = b.lines.get(l);
        double rel = mx - (x + gutter(font, t) - t.scrollX);
        int col = 0, acc = 0;
        while (col < s.length()) {
            int next = s.offsetByCodePoints(col, 1), cw = font.width(s.substring(col, next));
            if (acc + cw / 2.0 > rel) break;
            acc += cw;
            col = next;
        }
        return new int[]{l, col};
    }

    /** Bildschirmposition des Cursors (obere linke Ecke). */
    int[] caret(Font font, Tab t) {
        return new int[]{x + gutter(font, t) - t.scrollX + font.width(t.buf.cur().substring(0, t.buf.col)), y + PAD + (t.buf.line - t.scrollY) * LINE_H};
    }

    /** Steht der Cursor in einem Kommentar oder Text über mehrere Zeilen? */
    boolean insideLongText(Tab t) {
        highlight(t);
        return highlighter.stateAfter(t.buf, t.buf.line, t.buf.col) != 0;
    }

    boolean contains(double mx, double my) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
