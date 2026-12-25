package de.marcel1853.crazypc.client.os;

import static de.marcel1853.crazypc.Lang.tr;

import com.mojang.blaze3d.platform.InputConstants;
import de.marcel1853.crazypc.client.Theme;
import net.minecraft.client.gui.Font;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/** Vorschlagsliste am Cursor (wie in VS Code) und darüber die Angaben der Funktion, die man gerade aufruft. */
final class EditorHints {
    private static final int ROW = 11, ROWS = 8, HELP_W = 150;

    private LuaCompletion.Result now = LuaCompletion.Result.NONE;
    private LuaCompletion.Call call;
    private int selected, scroll;
    private boolean moved;   // mit den Pfeiltasten ausgewählt
    private int x, y, w, h;

    boolean open() {
        return !now.items().isEmpty();
    }

    void close() {
        now = LuaCompletion.Result.NONE;
    }

    /** Alles zu, auch die Klammerhilfe. */
    void clear() {
        close();
        call = null;
    }

    /** Nach jeder Eingabe: Liste neu suchen (list) und Klammerhilfe anpassen. */
    void update(CodeView view, CodeView.Tab t, boolean list, boolean explicit) {
        EditorBuffer b = t.buf;
        if (!t.isLua() || b.hasSelection() || view.insideLongText(t)) {
            clear();
            return;
        }
        call = LuaCompletion.call(b.lines, b.line, b.col);
        now = list ? LuaCompletion.complete(b.lines, b.line, b.col, explicit) : LuaCompletion.Result.NONE;
        selected = scroll = 0;
        moved = false;
    }

    /** Tasten der offenen Liste; true, wenn verbraucht. */
    boolean keyPressed(EditorBuffer b, int k) {
        if (!open()) return false;
        switch (k) {
            case InputConstants.KEY_ESCAPE -> close();
            case InputConstants.KEY_DOWN -> move(1);
            case InputConstants.KEY_UP -> move(-1);
            case InputConstants.KEY_PAGEDOWN -> move(Math.min(ROWS, now.items().size() - 1 - selected));
            case InputConstants.KEY_PAGEUP -> move(-Math.min(ROWS, selected));
            case InputConstants.KEY_TAB -> accept(b);
            case InputConstants.KEY_RETURN, InputConstants.KEY_NUMPADENTER -> {
                // Nur ungefähr passend und nicht bewusst gewählt: Enter bleibt eine neue Zeile
                if (!moved && now.items().get(selected).rank() >= 2) {
                    close();
                    return false;
                }
                accept(b);
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    private void move(int d) {
        selected = Math.floorMod(selected + d, now.items().size());
        moved = true;
        scroll = Math.max(selected - ROWS + 1, Math.min(scroll, selected));
    }

    private void accept(EditorBuffer b) {
        LuaCompletion.Item i = now.items().get(selected);
        b.replaceBefore(now.from(), i.insert());
        close();
        call = LuaCompletion.call(b.lines, b.line, b.col);
    }

    boolean contains(double mx, double my) {
        return open() && mx >= x && mx < x + w && my >= y && my < y + h;
    }

    void click(EditorBuffer b, double my) {
        int i = scroll + (int) ((my - y - 2) / ROW);
        if (i < 0 || i >= now.items().size()) return;
        selected = i;
        accept(b);
    }

    boolean mouseScrolled(double mx, double my, double amount) {
        if (!contains(mx, my)) return false;
        scroll = Math.max(0, Math.min(Math.max(0, now.items().size() - ROWS), scroll - (int) Math.signum(amount) * 2));
        return true;
    }

    // ------------------------------------------------------------------ Zeichnen

    void render(GuiGraphicsExtractor g, Font font, CodeView view, CodeView.Tab t, int mx, int my) {
        if (!open() && call == null) return;
        int[] c = view.caret(font, t);
        if (c[1] < view.y || c[1] >= view.y + view.h) return;   // Cursor weggescrollt
        boolean above = false;
        if (open()) above = drawList(g, font, view, c, mx, my);
        if (call != null) drawCall(g, font, view, c, above);
    }

    /** Liefert true, wenn die Liste über der Zeile steht (unten kein Platz). */
    private boolean drawList(GuiGraphicsExtractor g, Font font, CodeView view, int[] c, int mx, int my) {
        List<LuaCompletion.Item> items = now.items();
        int rows = Math.min(ROWS, items.size());
        w = 60;
        for (LuaCompletion.Item i : items) w = Math.max(w, font.width(i.label()) + font.width(i.detail()) + 26);
        w = Math.min(w, Math.min(230, view.w - 8));
        h = rows * ROW + 4;
        boolean above = c[1] + CodeView.LINE_H + h > view.y + view.h && c[1] - h > view.y;
        x = Math.max(view.x + 2, Math.min(c[0] - font.width(now.word()) - 16, view.x + view.w - w - 4));
        y = above ? c[1] - h - 2 : Math.min(c[1] + CodeView.LINE_H, view.y + view.h - h);
        g.fill(x + 2, y + 2, x + w + 2, y + h + 2, 0x55000000);
        Theme.card(g, x, y, w, h, 3, Theme.PANEL, Theme.BORDER);
        for (int r = 0; r < rows; r++) {
            LuaCompletion.Item i = items.get(scroll + r);
            int ry = y + 2 + r * ROW;
            boolean hover = mx >= x && mx < x + w && my >= ry && my < ry + ROW;
            if (scroll + r == selected) g.fill(x + 2, ry, x + w - 2, ry + ROW, Theme.alpha(Theme.ACCENT, 0x44));
            else if (hover) g.fill(x + 2, ry, x + w - 2, ry + ROW, Theme.PANEL_LIGHT);
            drawKind(g, font, i.kind(), x + 4, ry + 2);
            int lw = font.width(i.label());
            g.text(font, i.label(), x + 16, ry + 2, Theme.TEXT, false);
            // der schon getippte Teil in Blau
            int at = i.label().toLowerCase(java.util.Locale.ROOT).indexOf(now.word().toLowerCase(java.util.Locale.ROOT));
            if (at >= 0 && !now.word().isEmpty()) {
                g.text(font, i.label().substring(at, at + now.word().length()), x + 16 + font.width(i.label().substring(0, at)), ry + 2, Theme.ACCENT, false);
            }
            g.text(font, font.plainSubstrByWidth(i.detail(), w - 24 - lw), x + 16 + lw, ry + 2, Theme.MUTED, false);
        }
        if (items.size() > ROWS) {
            int bar = Math.max(8, h * ROWS / items.size());
            g.fill(x + w - 3, y + 2 + (h - 4 - bar) * scroll / (items.size() - ROWS), x + w - 1, y + 2 + (h - 4 - bar) * scroll / (items.size() - ROWS) + bar, Theme.BORDER);
        }
        drawHelp(g, font, view, items.get(selected));
        return above;
    }

    /** Erklärung zum ausgewählten Eintrag neben der Liste. */
    private void drawHelp(GuiGraphicsExtractor g, Font font, CodeView view, LuaCompletion.Item i) {
        if (i.help().isEmpty()) return;
        List<FormattedCharSequence> text = font.split(Component.literal(i.help()), HELP_W - 12);
        int hw = 12, hh = text.size() * 10 + 6;
        for (FormattedCharSequence l : text) hw = Math.max(hw, font.width(l) + 12);
        int hx = x + w + 3, hy = Math.min(y + (selected - scroll) * ROW, view.y + view.h - hh - 2);
        if (hx + hw > view.x + view.w) hx = x - hw - 3;
        if (hx < view.x) return;
        Theme.card(g, hx, hy, hw, hh, 3, Theme.PANEL_LIGHT, Theme.BORDER);
        for (int k = 0; k < text.size(); k++) g.text(font, text.get(k), hx + 6, hy + 4 + k * 10, Theme.TEXT, false);
    }

    private static void drawKind(GuiGraphicsExtractor g, Font font, LuaCompletion.Kind kind, int x, int y) {
        String s = switch (kind) {
            case FUNCTION -> "f";
            case VALUE -> "=";
            case MODULE -> "m";
            case VARIABLE -> "x";
            case KEYWORD -> "k";
            case SNIPPET -> "+";
            case TEXT -> "\"";
        };
        int color = switch (kind) {
            case FUNCTION -> LuaHighlighter.FUNCTION;
            case VALUE -> LuaHighlighter.NUMBER;
            case MODULE -> LuaHighlighter.BUILTIN;
            case VARIABLE -> LuaHighlighter.TEXT;
            case KEYWORD -> LuaHighlighter.KEYWORD;
            case SNIPPET -> Theme.OK;
            case TEXT -> LuaHighlighter.STRING;
        };
        g.text(font, s, x + 4 - font.width(s) / 2, y, color, false);
    }

    /** Klammerhilfe: Funktion mit ihren Angaben, die aktuelle hervorgehoben. */
    private void drawCall(GuiGraphicsExtractor g, Font font, CodeView view, int[] c, boolean listAbove) {
        LuaLibrary.Entry e = call.entry();
        String[] args = e.args().split(", ");
        String head = e.full() + "(", help = e.text();
        int cw = Math.max(font.width(head + e.args() + ")"), font.width(help)) + 12, ch = 25;
        int cy = c[1] - ch - 2;
        if (listAbove || cy < view.y) {   // über der Zeile kein Platz
            if (open()) return;
            cy = c[1] + CodeView.LINE_H + 1;
        }
        int cx = Math.max(view.x + 2, Math.min(c[0] - 10, view.x + view.w - cw - 4));
        Theme.card(g, cx, cy, cw, ch, 3, Theme.PANEL, Theme.BORDER);
        int tx = cx + 6;
        g.text(font, head, tx, cy + 4, Theme.MUTED, false);
        tx += font.width(head);
        for (int i = 0; i < args.length; i++) {
            boolean here = i == call.arg() || i == args.length - 1 && call.arg() > i && args[i].equals("…");
            g.text(font, args[i], tx, cy + 4, here ? Theme.ACCENT : Theme.TEXT, false);
            tx += font.width(args[i]);
            String sep = i < args.length - 1 ? ", " : ")";
            g.text(font, sep, tx, cy + 4, Theme.MUTED, false);
            tx += font.width(sep);
        }
        g.text(font, help, cx + 6, cy + 14, Theme.MUTED, false);
    }

    /** Hinweis für die Startseite des Editors. */
    static String[] shortcut() {
        return new String[]{tr("Strg+Leertaste"), tr("Vorschläge zeigen")};
    }
}
