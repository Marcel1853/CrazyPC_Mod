package de.marcel1853.crazypc.client.wiki;

import com.mojang.blaze3d.platform.InputConstants;
import de.marcel1853.crazypc.client.Theme;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;
import de.marcel1853.crazypc.port.CharacterEvent;
import de.marcel1853.crazypc.port.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Linke Leiste des Wikis: Suchfeld und Seitenliste nach Kategorien, mit Symbolen und Kategoriefarben. */
final class WikiSidebar {
    static final int WIDTH = 124;
    private static final int ROW = 14;

    private final Font font;
    private String search = "";
    private boolean focus;
    private int scroll, contentHeight, x, y, h;
    private final List<Hit> hits = new ArrayList<>();
    /** Voller Name der abgeschnittenen Seite unter der Maus; zeichnen muss ihn das Fenster (es kennt seinen Maßstab). */
    String hoverText;
    private final Map<String, ItemStack> icons = new HashMap<>();

    private record Hit(int y0, int y1, String target) {
    }

    WikiSidebar(Font font) {
        this.font = font;
    }

    boolean focused() {
        return focus;
    }

    private List<WikiPages.Page> filtered(String category) {
        String q = search.strip().toLowerCase(Locale.ROOT);
        List<WikiPages.Page> list = new ArrayList<>();
        for (WikiPages.Page p : WikiPages.all().values()) {
            if (p.category().equals(category) && (q.isEmpty() || p.searchText().contains(q))) list.add(p);
        }
        return list;
    }

    void render(GuiGraphicsExtractor g, int x, int y, int h, String current, int mx, int my) {
        this.x = x;
        this.y = y;
        this.h = h;
        g.fill(x, y, x + WIDTH, y + h, Theme.PANEL);
        g.fill(x + WIDTH - 1, y, x + WIDTH, y + h, Theme.BORDER);
        // Suchfeld mit Lupe
        int sx = x + 6, sy = y + 6, sw = WIDTH - 12;
        Theme.card(g, sx, sy, sw, 16, 4, Theme.SLOT, focus ? Theme.ACCENT : Theme.BORDER);
        int c = focus ? Theme.ACCENT : Theme.MUTED;
        g.fill(sx + 5, sy + 4, sx + 9, sy + 5, c);
        g.fill(sx + 5, sy + 9, sx + 9, sy + 10, c);
        g.fill(sx + 4, sy + 5, sx + 5, sy + 9, c);
        g.fill(sx + 9, sy + 5, sx + 10, sy + 9, c);
        g.fill(sx + 10, sy + 10, sx + 12, sy + 12, c);
        boolean empty = search.isEmpty();
        String shown = font.plainSubstrByWidth(empty && !focus ? WikiPages.tr("wiki.crazypc.search") : search, sw - 24);
        g.text(font, shown, sx + 16, sy + 4, empty && !focus ? Theme.MUTED : Theme.TEXT, false);
        if (focus && (System.currentTimeMillis() / 500) % 2 == 0) {
            int cx = sx + 16 + font.width(shown);
            g.fill(cx, sy + 3, cx + 1, sy + 13, Theme.ACCENT);
        }
        // Liste
        int top = y + 28, bottom = y + h - 4;
        hits.clear();
        hoverText = null;
        g.enableScissor(x, top, x + WIDTH - 1, bottom);
        int ry = top - scroll;
        for (String cat : WikiPages.categories()) {
            List<WikiPages.Page> list = filtered(cat);
            if (list.isEmpty()) continue;
            int color = WikiPages.categoryColor(cat);
            Theme.round(g, x + 9, ry + 4, 4, 4, 2, color);
            g.text(font, Component.literal(cat.toUpperCase(Locale.ROOT)).withStyle(ChatFormatting.BOLD), x + 17, ry + 2, Theme.MUTED, false);
            ry += ROW;
            for (WikiPages.Page p : list) {
                boolean sel = p.id().equals(current);
                boolean hover = mx >= x && mx < x + WIDTH - 1 && my >= Math.max(ry, top) && my < Math.min(ry + ROW, bottom);
                if (sel) {
                    Theme.round(g, x + 4, ry, WIDTH - 9, ROW, 3, Theme.alpha(color, 0x30));
                    g.fill(x + 4, ry + 2, x + 6, ry + ROW - 2, color);
                } else if (hover) {
                    Theme.round(g, x + 4, ry, WIDTH - 9, ROW, 3, Theme.PANEL_LIGHT);
                }
                ItemStack icon = icon(p);
                // helles Plättchen hinter dem Symbol: die dunklen Geräte verschwinden sonst im dunklen Hintergrund
                if (icon != null) Theme.round(g, x + 9, ry + 1, 12, 12, 3, Theme.alpha(color, 0x48));
                if (icon != null) {
                    g.pose().pushMatrix();
                    g.pose().translate(x + 10, ry + 2);
                    g.pose().scale(0.625f, 0.625f);
                    g.item(icon, 0, 0);
                    g.pose().popMatrix();
                } else {
                    Theme.round(g, x + 12, ry + 5, 4, 4, 2, Theme.alpha(color, 0x99));
                }
                String title = p.title();
                boolean cut = font.width(title) > WIDTH - 30;
                if (cut) title = font.plainSubstrByWidth(title, WIDTH - 30 - font.width("…")) + "…";
                g.text(font, title, x + 24, ry + 3, sel ? Theme.TEXT : 0xFFB9C1CE, false);
                if (cut && hover) hoverText = p.title();
                hits.add(new Hit(Math.max(ry, top), Math.min(ry + ROW, bottom), p.id()));
                ry += ROW;
            }
            ry += 6;
        }
        if (ry == top - scroll) {
            g.text(font, WikiPages.tr("wiki.crazypc.nothing_found"), x + 10, ry + 4, Theme.MUTED, false);
            g.text(font, WikiPages.tr("wiki.crazypc.esc_clears"), x + 10, ry + 16, Theme.alpha(Theme.MUTED, 0xAA), false);
        }
        g.disableScissor();
        contentHeight = ry + scroll - top;
    }

    private ItemStack icon(WikiPages.Page p) {
        ItemStack s = icons.computeIfAbsent(p.id() + "|" + p.icon(), k -> {
            ItemStack st = WikiLayout.stack(p.icon());
            return st == null ? ItemStack.EMPTY : st;
        });
        return s.isEmpty() ? null : s;
    }

    /** Klick: Seitenname, "" für „verbraucht“ oder null (nicht in der Leiste). */
    String click(double mx, double my) {
        if (mx < x || mx >= x + WIDTH || my < y || my >= y + h) {
            focus = false;
            return null;
        }
        focus = mx >= x + 6 && mx < x + WIDTH - 6 && my >= y + 6 && my < y + 22;
        if (focus) return "";
        for (Hit hit : hits) {
            if (my >= hit.y0() && my < hit.y1()) return hit.target();
        }
        return "";
    }

    boolean scroll(double mx, double amount) {
        if (mx >= x + WIDTH) return false;
        scroll = Math.max(0, Math.min(scroll - (int) (amount * 24), Math.max(0, contentHeight - (h - 32))));
        return true;
    }

    /** Esc: Suche leeren; liefert false, wenn es nichts zu leeren gab. */
    boolean escape() {
        if (!focus && search.isEmpty()) return false;
        focus = false;
        search = "";
        scroll = 0;
        return true;
    }

    void focus() {
        focus = true;
    }

    /** Tasten bei aktivem Suchfeld; liefert bei Enter den ersten Treffer, sonst null. */
    String key(KeyEvent e) {
        if (e.key() == InputConstants.KEY_BACKSPACE && !search.isEmpty()) search = search.substring(0, search.length() - 1);
        if (e.key() != InputConstants.KEY_RETURN && e.key() != InputConstants.KEY_NUMPADENTER) return null;
        for (String cat : WikiPages.categories()) {
            List<WikiPages.Page> list = filtered(cat);
            if (!list.isEmpty()) {
                focus = false;
                return list.get(0).id();
            }
        }
        return null;
    }

    boolean type(CharacterEvent e) {
        int cp = e.codepoint();
        if (cp < 32 || cp == 127 || (!focus && cp == ' ')) return false;
        focus = true;
        if (search.length() < 40) search += e.codepointAsString();
        scroll = 0;
        return true;
    }
}
