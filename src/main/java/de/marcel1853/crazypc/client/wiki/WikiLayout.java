package de.marcel1853.crazypc.client.wiki;

import de.marcel1853.crazypc.client.Theme;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Setzt eine Wiki-Seite für eine bestimmte Breite im Stil von CrazyOS: Kopfkarte mit Symbol, Einleitung,
 * Abschnitte, Listen und am Ende „Zurück / Weiter“. Hinweise, Tabellen, Code und Items setzt {@link WikiParts}.
 * Ergebnis: einfache Zeichenbefehle mit Koordinaten relativ zur Seite (0, 0).
 */
final class WikiLayout {
    static final int LINE = 11;
    static final int BODY = 0xFFD3D9E4, LEAD = 0xFFAEB7C8, CODE_COLOR = 0xFFFFD27A, LINK_COLOR = 0xFF6CC4FF;

    private WikiLayout() {
    }

    sealed interface Op permits Text, Fill, Card, Item, Area, Copy {
    }

    /** Text; {@code link} ist das Ziel eines Links oder null. */
    record Text(int x, int y, Component text, int color, String link, int w, float scale) implements Op {
        Text(int x, int y, Component text, int color, String link, int w) {
            this(x, y, text, color, link, w, 1f);
        }
    }

    record Fill(int x0, int y0, int x1, int y1, int color) implements Op {
    }

    /** Abgerundete Karte wie in CrazyOS ({@link Theme#card}). */
    record Card(int x, int y, int w, int h, int r, int fill, int border) implements Op {
    }

    /** Item-Bild; {@code tip}: Namen beim Darüberfahren als Tooltip zeigen. */
    record Item(int x, int y, ItemStack stack, float scale, boolean tip) implements Op {
    }

    /** Klickbare Fläche (z. B. „Weiter“-Karte); hellt beim Darüberfahren auf. */
    record Area(int x0, int y0, int x1, int y1, String link) implements Op {
    }

    /** Knopf „Kopieren“ im Kopf eines Codeblocks, rechtsbündig an {@code right}. */
    record Copy(int right, int y, String code) implements Op {
    }

    record Result(List<Op> ops, int height) {
    }

    enum Style { NORMAL, BOLD, CODE, LINK }

    record Run(String text, Style style, String link) {
    }

    static Result layout(Font font, WikiPages.Page page, int width) {
        List<Op> ops = new ArrayList<>();
        int accent = WikiPages.categoryColor(page.category());
        int y = 0;
        boolean afterTitle = false;
        for (WikiPages.Block b : page.blocks()) {
            boolean lead = afterTitle;
            afterTitle = false;
            switch (b.kind()) {
                case TITLE -> {
                    y = hero(font, ops, page, b.text(), accent, y, width);
                    afterTitle = true;
                }
                case HEADING -> {
                    y += 8;
                    MutableComponent t = Component.literal(b.text()).withStyle(ChatFormatting.BOLD);
                    int tw = font.width(t);
                    ops.add(new Text(0, y, t, Theme.TEXT, null, tw));
                    ops.add(new Fill(0, y + 12, width, y + 13, Theme.BORDER));
                    ops.add(new Fill(0, y + 12, Math.min(width, tw + 6), y + 13, accent));
                    y += 19;
                }
                case PARAGRAPH -> y = wrap(font, ops, b.text(), 0, y, width, lead ? LEAD : BODY, false) + LINE + (lead ? 9 : 6);
                case BULLET -> {
                    ops.add(new Card(3, y + 3, 4, 4, 1, accent, accent));
                    y = wrap(font, ops, b.text(), 12, y, width, BODY, false) + LINE + 3;
                }
                case NUMBERED -> {
                    String[] p = b.text().split("\\|", 2);
                    ops.add(new Card(0, y - 1, 11, 11, 3, Theme.alpha(accent, 0x33), Theme.alpha(accent, 0x99)));
                    Component n = Component.literal(p[0]);
                    ops.add(new Text(6 - font.width(n) / 2, y + 1, n, Theme.TEXT, null, font.width(n)));
                    y = wrap(font, ops, p.length > 1 ? p[1] : "", 16, y, width, BODY, false) + LINE + 5;
                }
                case CALLOUT -> y = WikiParts.callout(font, ops, b.text(), y, width) + 8;
                case TABLE -> y = WikiParts.table(font, ops, b.text(), y, width) + 8;
                case CODE -> y = WikiParts.code(font, ops, b.text(), y, width) + 8;
                case ITEMS -> y = WikiParts.items(font, ops, b.text(), y, width) + 8;
                case PLAN -> y = WikiParts.plan(font, ops, y, width) + 8;
            }
        }
        y = footer(font, ops, page, y, width);
        return new Result(ops, y);
    }

    /** Kopfkarte: Symbol in einem getönten Feld, großer Titel, Kategorie darunter. */
    private static int hero(Font font, List<Op> ops, WikiPages.Page page, String title, int accent, int y, int width) {
        int h = 42;
        ops.add(new Card(0, y, width, h, 6, Theme.PANEL, Theme.BORDER));
        ops.add(new Fill(5, y + 1, width - 5, y + 2, Theme.alpha(accent, 0xCC)));
        ops.add(new Card(9, y + 9, 26, 26, 5, Theme.alpha(accent, 0x2A), Theme.alpha(accent, 0x80)));
        ItemStack icon = stack(page.icon());
        if (icon != null) {
            ops.add(new Item(14, y + 14, icon, 1f, false));
        } else {
            Component letter = Component.literal(title.substring(0, 1)).withStyle(ChatFormatting.BOLD);
            ops.add(new Text(22 - font.width(letter), y + 15, letter, accent, null, font.width(letter), 2f));
        }
        MutableComponent t = Component.literal(title).withStyle(ChatFormatting.BOLD);
        float scale = font.width(t) * 1.5f <= width - 52 ? 1.5f : 1f;
        ops.add(new Text(44, y + (scale > 1 ? 9 : 11), t, Theme.TEXT, null, (int) (font.width(t) * scale), scale));
        Component cat = Component.literal(page.category().toUpperCase(Locale.ROOT));
        ops.add(new Text(44, y + 27, cat, accent, null, font.width(cat)));
        return y + h + 10;
    }

    /** „Zurück / Weiter“-Karten zu den Nachbarseiten im Index. */
    private static int footer(Font font, List<Op> ops, WikiPages.Page page, int y, int width) {
        WikiPages.Page prev = WikiPages.neighbour(page.id(), -1), next = WikiPages.neighbour(page.id(), 1);
        if (prev == null && next == null) return y;
        y += 6;
        ops.add(new Fill(0, y, width, y + 1, Theme.BORDER));
        y += 8;
        int cw = (width - 6) / 2, h = 28;
        if (prev != null) navCard(font, ops, prev, WikiPages.tr("wiki.crazypc.back"), 0, y, cw, h, false);
        if (next != null) navCard(font, ops, next, WikiPages.tr("wiki.crazypc.next"), width - cw, y, cw, h, true);
        return y + h + 4;
    }

    private static void navCard(Font font, List<Op> ops, WikiPages.Page target, String label, int x, int y, int w, int h, boolean right) {
        int accent = WikiPages.categoryColor(target.category());
        ops.add(new Card(x, y, w, h, 5, Theme.PANEL, Theme.BORDER));
        ops.add(new Area(x, y, x + w, y + h, target.id()));
        Component l = Component.literal(label);
        Component t = Component.literal(font.plainSubstrByWidth(target.title(), w - 14)).withStyle(ChatFormatting.BOLD);
        int lx = right ? x + w - 7 - font.width(l) : x + 7, tx = right ? x + w - 7 - font.width(t) : x + 7;
        ops.add(new Text(lx, y + 5, l, Theme.MUTED, null, font.width(l)));
        ops.add(new Text(tx, y + 16, t, accent, null, font.width(t)));
    }

    static ItemStack stack(String id) {
        if (id == null || id.isEmpty()) return null;
        ResourceLocation key = ResourceLocation.tryParse(id.contains(":") ? id : "crazypc:" + id);
        if (key == null) return null;
        return BuiltInRegistries.ITEM.getOptional(key).map(ItemStack::new).orElse(null);
    }

    /**
     * Umbricht formatierten Text ab (x0, y) bis zur rechten Kante {@code right} und liefert die y-Position
     * der letzten Zeile. {@code bold}: alles fett (Tabellenköpfe).
     */
    static int wrap(Font font, List<Op> ops, String text, int x0, int y, int right, int color, boolean bold) {
        int space = font.width(" "), x = x0;
        boolean pendingSpace = false;
        for (Run run : inline(text)) {
            String[] words = run.text().split(" ", -1);
            for (int i = 0; i < words.length; i++) {
                if (i > 0) pendingSpace = true;
                String word = words[i];
                if (word.isEmpty()) continue;
                MutableComponent c = Component.literal(word);
                int col = color;
                if (bold || run.style() == Style.BOLD) {
                    c.withStyle(ChatFormatting.BOLD);
                    if (!bold) col = Theme.TEXT;
                }
                if (run.style() == Style.CODE) col = CODE_COLOR;
                if (run.style() == Style.LINK) {
                    c.withStyle(ChatFormatting.UNDERLINE);
                    col = LINK_COLOR;
                }
                int w = font.width(c);
                int gap = pendingSpace && x > x0 ? space : 0;
                if (x + gap + w > right && x > x0) {
                    x = x0;
                    y += LINE;
                    gap = 0;
                }
                x += gap;
                if (run.style() == Style.CODE) ops.add(new Card(x - 2, y - 2, w + 4, 11, 2, Theme.SLOT, Theme.BORDER));
                ops.add(new Text(x, y, c, col, run.link(), w));
                x += w;
                pendingSpace = false;
            }
        }
        return y;
    }

    /** {@code **fett**}, {@code `Code`} und {@code [Text](seite)} → Abschnitte. */
    static List<Run> inline(String s) {
        List<Run> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        int i = 0;
        while (i < s.length()) {
            char ch = s.charAt(i);
            int end;
            if (s.startsWith("**", i) && (end = s.indexOf("**", i + 2)) > 0) {
                flush(out, cur);
                out.add(new Run(s.substring(i + 2, end), Style.BOLD, null));
                i = end + 2;
            } else if (ch == '`' && (end = s.indexOf('`', i + 1)) > 0) {
                flush(out, cur);
                out.add(new Run(s.substring(i + 1, end), Style.CODE, null));
                i = end + 1;
            } else if (ch == '[' && (end = linkMiddle(s, i)) > 0) {
                int close = s.indexOf(')', end);
                flush(out, cur);
                out.add(new Run(s.substring(i + 1, end), Style.LINK, s.substring(end + 2, close).strip()));
                i = close + 1;
            } else {
                cur.append(ch);
                i++;
            }
        }
        flush(out, cur);
        return out;
    }

    /** Position von „](“ eines Links ab {@code [} bei i, oder -1 (z. B. bei „[1]“ ohne Ziel). */
    private static int linkMiddle(String s, int i) {
        int mid = s.indexOf("](", i), nextOpen = s.indexOf('[', i + 1);
        if (mid < 0 || s.indexOf(')', mid) < 0 || (nextOpen >= 0 && nextOpen < mid)) return -1;
        return mid;
    }

    private static void flush(List<Run> out, StringBuilder cur) {
        if (cur.isEmpty()) return;
        out.add(new Run(cur.toString(), Style.NORMAL, null));
        cur.setLength(0);
    }
}
