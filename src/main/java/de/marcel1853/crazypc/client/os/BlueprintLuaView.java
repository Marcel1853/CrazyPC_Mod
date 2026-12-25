package de.marcel1853.crazypc.client.os;

import de.marcel1853.crazypc.client.Theme;
import net.minecraft.client.gui.Font;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;

import java.util.List;

/** Reiter „Lua“: zeigt den aus dem Blueprint erzeugten Code (nur lesen) mit Syntaxfarben. */
final class BlueprintLuaView {
    private static final int LINE_H = CodeView.LINE_H;

    int x, y, w, h;
    private EditorBuffer buf = new EditorBuffer("");
    private final LuaHighlighter highlighter = new LuaHighlighter();
    private String text = "";
    private int scrollY, scrollX;

    void setText(String lua) {
        if (lua.equals(text)) return;
        text = lua;
        buf = new EditorBuffer(lua);
    }

    void render(GuiGraphicsExtractor g, Font font) {
        g.fill(x, y, x + w, y + h, CodeView.BG);
        highlighter.update(buf);
        int lines = buf.lines.size();
        int gutter = font.width(String.valueOf(lines)) + 14;
        int visible = (h - 8) / LINE_H;
        scrollY = Math.max(0, Math.min(scrollY, Math.max(0, lines - visible)));
        g.fill(x, y, x + gutter, y + h, CodeView.GUTTER_BG);
        g.fill(x + gutter, y, x + gutter + 1, y + h, 0xFF1A1F29);
        g.enableScissor(x, y, x + w, y + h);
        for (int i = scrollY; i < Math.min(lines, scrollY + visible + 1); i++) {
            int ly = y + 4 + (i - scrollY) * LINE_H;
            String num = String.valueOf(i + 1);
            g.text(font, num, x + gutter - 6 - font.width(num), ly + 1, 0xFF4A5366, false);
            String line = buf.lines.get(i);
            int tx = x + gutter + 6 - scrollX;
            int pos = 0;
            List<LuaHighlighter.Span> spans = highlighter.spans(buf, i);
            for (LuaHighlighter.Span s : spans) {
                if (s.start() > pos) tx = draw(g, font, line.substring(pos, s.start()), tx, ly, Theme.TEXT);
                tx = draw(g, font, line.substring(s.start(), Math.min(line.length(), s.end())), tx, ly, s.color());
                pos = Math.max(pos, s.end());
            }
            if (pos < line.length()) draw(g, font, line.substring(pos), tx, ly, Theme.TEXT);
        }
        g.disableScissor();
        if (lines > visible) {
            int barH = Math.max(12, h * visible / lines), by = y + (h - barH) * scrollY / Math.max(1, lines - visible);
            Theme.round(g, x + w - 4, by, 2, barH, 1, Theme.BORDER);
        }
    }

    private static int draw(GuiGraphicsExtractor g, Font font, String s, int x, int y, int color) {
        if (s.isEmpty()) return x;
        g.text(font, s, x, y + 1, color, false);
        return x + font.width(s);
    }

    void scroll(double amount, boolean horizontal) {
        if (horizontal) scrollX = Math.max(0, scrollX - (int) Math.signum(amount) * 24);
        else scrollY -= (int) Math.signum(amount) * 3;
    }
}
