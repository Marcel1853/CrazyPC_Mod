package de.marcel1853.crazypc.client.os;

import static de.marcel1853.crazypc.Lang.tr;

import com.mojang.blaze3d.platform.InputConstants;
import de.marcel1853.crazypc.client.Theme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.List;

/**
 * Aufklappliste über dem Inhalt: Kontextmenü, Auswahl oder (mit Suchfeld) die Bausteinpalette.
 * Überschriften gliedern die Einträge; beim Suchen werden sie ausgeblendet.
 */
final class PopupList {
    static final int ROW = 12;

    record Item(String label, String hint, int color, boolean header, Runnable action) {
        static Item header(String label, int color) {
            return new Item(label, "", color, true, null);
        }

        static Item of(String label, int color, Runnable action) {
            return new Item(label, "", color, false, action);
        }

        static Item of(String label, String hint, int color, Runnable action) {
            return new Item(label, hint, color, false, action);
        }
    }

    private final List<Item> all;
    private final boolean search;
    private final String title;
    private List<Item> shown;
    private String query = "";
    private int selected, scroll;
    private int x, y, w, h, visibleRows, areaX, areaW;
    boolean closed;

    PopupList(String title, List<Item> items, boolean search) {
        this.title = title;
        this.all = items;
        this.search = search;
        filter();
    }

    /** Platziert die Liste bei (px, py), innerhalb der Fläche (ax, ay, aw, ah). */
    PopupList place(Font font, int px, int py, int ax, int ay, int aw, int ah) {
        int maxW = 90;
        for (Item it : all) maxW = Math.max(maxW, font.width(it.label()) + 22);
        if (title != null) maxW = Math.max(maxW, font.width(title) + 16);
        w = Math.min(maxW, 190);
        int head = headHeight();
        visibleRows = Math.max(3, Math.min(14, (ah - 8 - head) / ROW));
        h = head + Math.min(visibleRows, Math.max(1, shown.size())) * ROW + 4;
        if (search) h = head + visibleRows * ROW + 4; // feste Höhe, damit die Liste beim Tippen nicht springt
        areaX = ax;
        areaW = aw;
        x = Math.max(ax + 2, Math.min(px, ax + aw - w - 2));
        y = Math.max(ay + 2, Math.min(py, ay + ah - h - 2));
        return this;
    }

    private int headHeight() {
        return (title != null ? 13 : 2) + (search ? 16 : 0);
    }

    private void filter() {
        String q = query.toLowerCase();
        shown = new ArrayList<>();
        for (Item it : all) {
            if (q.isEmpty()) shown.add(it);
            else if (!it.header() && (it.label().toLowerCase().contains(q) || it.hint().toLowerCase().contains(q))) shown.add(it);
        }
        selected = -1;
        for (int i = 0; i < shown.size(); i++) {
            if (!shown.get(i).header()) {
                selected = i;
                break;
            }
        }
        scroll = 0;
    }

    void render(GuiGraphicsExtractor g, Font font, int mx, int my) {
        g.fill(x + 2, y + 3, x + w + 2, y + h + 3, 0x55000000);
        Theme.card(g, x, y, w, h, 4, Theme.PANEL, Theme.BORDER);
        int ty = y + 2;
        if (title != null) {
            g.text(font, title, x + 7, y + 4, Theme.MUTED, false);
            ty += 11;
        }
        if (search) {
            Theme.card(g, x + 4, ty, w - 8, 14, 3, Theme.SLOT, Theme.ACCENT);
            boolean empty = query.isEmpty();
            String q = empty ? tr("Suchen …") : query;
            String vis = font.plainSubstrByWidth(q, w - 18);
            if (!empty && vis.length() < q.length()) vis = q.substring(q.length() - vis.length());
            g.text(font, vis, x + 8, ty + 3, empty ? Theme.MUTED : Theme.TEXT, false);
            if (!empty || (Util.getMillis() / 500) % 2 == 0) {
                int cx = x + 8 + (empty ? 0 : font.width(vis));
                g.fill(cx, ty + 2, cx + 1, ty + 12, Theme.ACCENT);
            }
            ty += 16;
        }
        g.enableScissor(x + 1, ty, x + w - 1, y + h - 2);
        for (int i = scroll; i < Math.min(shown.size(), scroll + visibleRows); i++) {
            Item it = shown.get(i);
            int ry = ty + (i - scroll) * ROW;
            if (it.header()) {
                g.fill(x + 7, ry + 6, x + 10, ry + 7, it.color());
                g.text(font, it.label(), x + 13, ry + 2, it.color(), false);
                continue;
            }
            boolean hover = mx >= x && mx < x + w && my >= ry && my < ry + ROW;
            if (hover) selected = i;
            if (i == selected) Theme.round(g, x + 3, ry, w - 6, ROW, 2, Theme.alpha(Theme.ACCENT, 0x40));
            Theme.round(g, x + 8, ry + 4, 4, 4, 1, it.color());
            g.text(font, font.plainSubstrByWidth(it.label(), w - 22), x + 16, ry + 2, Theme.TEXT, false);
        }
        if (shown.isEmpty()) g.text(font, tr("Nichts gefunden"), x + 8, ty + 2, Theme.MUTED, false);
        g.disableScissor();
        if (shown.size() > visibleRows) {
            int trackH = visibleRows * ROW, barH = Math.max(8, trackH * visibleRows / shown.size());
            int by = ty + (trackH - barH) * scroll / Math.max(1, shown.size() - visibleRows);
            Theme.round(g, x + w - 4, by, 2, barH, 1, Theme.BORDER);
        }
        if (selected >= 0 && selected < shown.size() && !shown.get(selected).hint().isEmpty()) {
            String hint = shown.get(selected).hint();
            int right = areaX + areaW - (x + w) - 6, left = x - areaX - 6;
            boolean toLeft = right < Math.min(font.width(hint) + 10, 200) && left > right;
            int hw = Math.min(Math.min(200, font.width(hint) + 10), Math.max(40, toLeft ? left : right));
            int hx = toLeft ? x - hw - 4 : x + w + 4;
            int hy = ty + (selected - scroll) * ROW - 1;
            Theme.card(g, hx, hy, hw, 14, 3, Theme.PANEL_LIGHT, Theme.BORDER);
            g.text(font, font.plainSubstrByWidth(hint, hw - 10), hx + 5, hy + 3, Theme.MUTED, false);
        }
    }

    boolean contains(double mx, double my) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    /** Klick: Eintrag ausführen oder (außerhalb) schließen. Liefert true, wenn der Klick verbraucht wurde. */
    boolean mouseClicked(double mx, double my) {
        if (!contains(mx, my)) {
            closed = true;
            return false;
        }
        int ty = y + headHeight();
        int i = scroll + (int) Math.floor((my - ty) / ROW);
        if (my >= ty && i >= 0 && i < shown.size() && !shown.get(i).header()) choose(i);
        return true;
    }

    void mouseScrolled(double amount) {
        scroll = Math.max(0, Math.min(Math.max(0, shown.size() - visibleRows), scroll - (int) Math.signum(amount) * 2));
    }

    boolean keyPressed(KeyEvent e) {
        int k = e.key();
        if (k == InputConstants.KEY_ESCAPE) closed = true;
        else if (k == InputConstants.KEY_RETURN || k == InputConstants.KEY_NUMPADENTER) {
            if (selected >= 0) choose(selected);
        } else if (k == InputConstants.KEY_DOWN) move(1);
        else if (k == InputConstants.KEY_UP) move(-1);
        else if (search && k == InputConstants.KEY_BACKSPACE && !query.isEmpty()) {
            query = query.substring(0, query.length() - 1);
            filter();
        }
        return true;
    }

    boolean charTyped(CharacterEvent e) {
        if (!search || query.length() >= 30) return true;
        query += e.codepointAsString();
        filter();
        return true;
    }

    private void move(int d) {
        if (shown.isEmpty()) return;
        int i = selected;
        for (int n = 0; n < shown.size(); n++) {
            i = Math.floorMod(i + d, shown.size());
            if (!shown.get(i).header()) break;
        }
        selected = i;
        if (selected < scroll) scroll = selected;
        if (selected >= scroll + visibleRows) scroll = selected - visibleRows + 1;
    }

    private void choose(int i) {
        closed = true;
        shown.get(i).action().run();
    }
}
