package de.marcel1853.crazypc.client.wiki;

import de.marcel1853.crazypc.client.Theme;
import de.marcel1853.crazypc.client.os.LuaHighlighter;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static de.marcel1853.crazypc.client.wiki.WikiLayout.LINE;

/** Größere Bausteine einer Wiki-Seite: Hinweiskästen, Tabellen, Codeblöcke (wie im Editor) und Item-Karten. */
final class WikiParts {
    private WikiParts() {
    }

    /** „Tipp: …“, „Achtung: …“, „Gefahr: …“ oder „Hinweis: …“ (englisch Tip, Warning, Danger, Note) als getönter Kasten. */
    static int callout(Font font, List<WikiLayout.Op> ops, String text, int y, int width) {
        String label = WikiPages.tr("wiki.crazypc.note");
        int colon = text.indexOf(':');
        if (colon > 0 && colon < 12) {
            label = text.substring(0, colon).strip();
            text = text.substring(colon + 1).strip();
        }
        int color = switch (label.toLowerCase(Locale.ROOT)) {
            case "tipp", "tip" -> Theme.OK;
            case "achtung", "wichtig", "warning", "important" -> Theme.WARN;
            case "gefahr", "danger" -> Theme.BAD;
            default -> Theme.ACCENT;
        };
        int start = ops.size();
        Component l = Component.literal(label).withStyle(ChatFormatting.BOLD);
        ops.add(new WikiLayout.Card(9, y + 6, 6, 6, 3, color, color));
        ops.add(new WikiLayout.Text(19, y + 5, l, color, null, font.width(l)));
        int end = WikiLayout.wrap(font, ops, text, 9, y + 18, width - 8, WikiLayout.BODY, false) + LINE + 4;
        ops.add(start, new WikiLayout.Fill(1, y + 3, 3, end - 3, color));
        ops.add(start, new WikiLayout.Card(0, y, width, end - y, 5, Theme.alpha(color, 0x16), Theme.alpha(color, 0x55)));
        return end;
    }

    /** Tabelle: erste Zeile als Kopf, Trennzeilen ({@code |---|}) werden übersprungen, Zeilen abwechselnd getönt. */
    static int table(Font font, List<WikiLayout.Op> ops, String text, int y, int width) {
        List<String[]> rows = new ArrayList<>();
        int cols = 0;
        for (String line : text.split("\n")) {
            String l = line.strip();
            if (l.matches("[|:\\- ]+")) continue;
            if (l.startsWith("|")) l = l.substring(1);
            if (l.endsWith("|")) l = l.substring(0, l.length() - 1);
            String[] cells = l.split("\\|", -1);
            for (int i = 0; i < cells.length; i++) cells[i] = cells[i].strip();
            rows.add(cells);
            cols = Math.max(cols, cells.length);
        }
        if (rows.isEmpty()) return y;
        // Spaltenbreiten nach Inhalt, auf die volle Breite verteilt
        int[] natural = new int[cols];
        for (String[] r : rows) {
            for (int c = 0; c < r.length; c++) natural[c] = Math.max(natural[c], font.width(plain(r[c])) + 14);
        }
        int total = 0;
        for (int n : natural) total += n;
        int[] cw = new int[cols];
        int used = 0;
        for (int c = 0; c < cols; c++) {
            cw[c] = c == cols - 1 ? width - used : Math.max(28, natural[c] * width / Math.max(1, total));
            used += cw[c];
        }
        int start = ops.size(), ry = y;
        for (int r = 0; r < rows.size(); r++) {
            boolean head = r == 0;
            int rowStart = ops.size(), bottom = ry, cx = 0;
            for (int c = 0; c < cols; c++) {
                String cell = c < rows.get(r).length ? rows.get(r)[c] : "";
                int last = WikiLayout.wrap(font, ops, cell, cx + 7, ry + 5, cx + cw[c] - 5, head ? Theme.TEXT : WikiLayout.BODY, head);
                bottom = Math.max(bottom, last + LINE + 3);
                cx += cw[c];
            }
            if (head) ops.add(rowStart, new WikiLayout.Fill(1, ry + 1, width - 1, bottom, Theme.PANEL_LIGHT));
            else if (r % 2 == 0) ops.add(rowStart, new WikiLayout.Fill(1, ry, width - 1, bottom, 0x08FFFFFF));
            if (r > 0) ops.add(rowStart, new WikiLayout.Fill(1, ry, width - 1, ry + 1, Theme.BORDER));
            ry = bottom;
        }
        int sx = 0;
        for (int c = 0; c < cols - 1; c++) {
            sx += cw[c];
            ops.add(new WikiLayout.Fill(sx, y + 1, sx + 1, ry, Theme.alpha(Theme.BORDER, 0x99)));
        }
        ops.add(start, new WikiLayout.Card(0, y, width, ry - y + 1, 4, Theme.SLOT, Theme.BORDER));
        return ry + 1;
    }

    private static String plain(String s) {
        return s.replace("**", "").replace("`", "").replaceAll("\\[([^]]*)]\\([^)]*\\)", "$1");
    }

    /**
     * Codeblock wie im CrazyOS-Editor: Kopfleiste mit Sprache und Knopf zum Kopieren, Zeilennummern, Lua-Syntaxfarben.
     * {@code shell}-Blöcke zeigen stattdessen eine Eingabeaufforderung vor jeder Zeile.
     */
    static int code(Font font, List<WikiLayout.Op> ops, String text, int y, int width) {
        int nl = text.indexOf('\n');
        String lang = (nl < 0 ? text : text.substring(0, nl)).strip().toLowerCase(Locale.ROOT);
        String[] lines = nl < 0 ? new String[0] : text.substring(nl + 1).split("\n", -1);
        boolean shell = lang.equals("shell") || lang.equals("terminal");
        String shown = shell ? "Terminal" : lang.isEmpty() || lang.equals("lua") ? "Lua" : lang;
        int h = 15 + lines.length * LINE + 7;
        ops.add(new WikiLayout.Card(0, y, width, h, 5, Theme.SCREEN, Theme.BORDER));
        ops.add(new WikiLayout.Fill(1, y + 1, width - 1, y + 13, Theme.PANEL));
        ops.add(new WikiLayout.Fill(1, y + 13, width - 1, y + 14, Theme.BORDER));
        int[] dots = {Theme.BAD, Theme.WARN, Theme.OK};
        for (int i = 0; i < 3; i++) ops.add(new WikiLayout.Card(7 + i * 7, y + 5, 4, 4, 2, Theme.alpha(dots[i], 0xCC), Theme.alpha(dots[i], 0xCC)));
        Component tag = Component.literal(shown);
        ops.add(new WikiLayout.Text(32, y + 3, tag, Theme.MUTED, null, font.width(tag)));
        if (lines.length > 0) ops.add(new WikiLayout.Copy(width - 4, y + 2, String.join("\n", lines)));
        int gutter = shell ? 14 : font.width(String.valueOf(lines.length)) + 12, state = 0;
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].replace("\t", "  ");
            int ly = y + 18 + i * LINE, lx = gutter + 2;
            Component num = Component.literal(shell ? ">" : String.valueOf(i + 1));
            ops.add(new WikiLayout.Text(gutter - 5 - font.width(num), ly, num, shell ? Theme.OK : 0xFF4A5366, null, font.width(num)));
            if (shell) {
                piece(font, ops, line, lx, ly, Theme.TEXT, width - 6);
                continue;
            }
            List<LuaHighlighter.Span> spans = new ArrayList<>();
            state = LuaHighlighter.scanLine(line, state, spans);
            int pos = 0;
            for (LuaHighlighter.Span s : spans) {
                if (s.start() > pos) lx = piece(font, ops, line.substring(pos, s.start()), lx, ly, Theme.TEXT, width - 6);
                lx = piece(font, ops, line.substring(s.start(), Math.min(line.length(), s.end())), lx, ly, s.color(), width - 6);
                pos = Math.max(pos, s.end());
            }
            if (pos < line.length()) piece(font, ops, line.substring(pos), lx, ly, Theme.TEXT, width - 6);
        }
        if (!shell) ops.add(new WikiLayout.Fill(gutter - 1, y + 15, gutter, y + h - 3, Theme.alpha(Theme.BORDER, 0x88)));
        return y + h;
    }

    private static int piece(Font font, List<WikiLayout.Op> ops, String s, int x, int y, int color, int right) {
        if (s.isEmpty() || x >= right) return x;
        String fit = font.plainSubstrByWidth(s, right - x);
        Component c = Component.literal(fit);
        int w = font.width(c);
        ops.add(new WikiLayout.Text(x, y, c, color, null, w));
        return x + w;
    }

    /** Item-Karten mit Bild und Namen, als Raster über die volle Breite. */
    static int items(Font font, List<WikiLayout.Op> ops, String ids, int y, int width) {
        List<ItemStack> stacks = new ArrayList<>();
        for (String id : ids.split("\\s+")) {
            ItemStack s = WikiLayout.stack(id);
            if (s != null) stacks.add(s);
        }
        if (stacks.isEmpty()) return y;
        int cols = Math.max(1, Math.min(stacks.size(), width / 104)), gap = 5;
        int cw = (width - (cols - 1) * gap) / cols, h = 24;
        for (int i = 0; i < stacks.size(); i++) {
            int x = (i % cols) * (cw + gap), cy = y + (i / cols) * (h + gap);
            ItemStack s = stacks.get(i);
            ops.add(new WikiLayout.Card(x, cy, cw, h, 4, Theme.PANEL, Theme.BORDER));
            ops.add(new WikiLayout.Card(x + 3, cy + 3, 18, 18, 3, Theme.SLOT, Theme.SLOT));
            ops.add(new WikiLayout.Item(x + 4, cy + 4, s, 1f, true));
            String name = font.plainSubstrByWidth(s.getHoverName().getString(), cw - 30);
            Component n = Component.literal(name);
            ops.add(new WikiLayout.Text(x + 26, cy + 8, n, Theme.TEXT, null, font.width(n)));
        }
        int rowsN = (stacks.size() + cols - 1) / cols;
        return y + rowsN * (h + gap) - gap;
    }

    static final String HOLOGRAM = "hologram:";

    /** Drei Knöpfe für den Bauplan als Hologramm. */
    static int plan(Font font, List<WikiLayout.Op> ops, int y, int width) {
        String[] what = {"steps", "all", "remove"};
        int gap = 4, w = (width - gap * 2) / 3, h = 20;
        for (int i = 0; i < 3; i++) {
            int x = i * (w + gap);
            Component t = Component.literal(font.plainSubstrByWidth(WikiPages.tr("wiki.crazypc.plan_" + what[i]), w - 6));
            ops.add(new WikiLayout.Card(x, y, w, h, 5, Theme.PANEL_LIGHT, i < 2 ? Theme.ACCENT : Theme.BORDER));
            ops.add(new WikiLayout.Area(x, y, x + w, y + h, HOLOGRAM + what[i]));
            ops.add(new WikiLayout.Text(x + (w - font.width(t)) / 2, y + 6, t, i < 2 ? Theme.TEXT : Theme.MUTED, null, font.width(t)));
        }
        return y + h;
    }
}
