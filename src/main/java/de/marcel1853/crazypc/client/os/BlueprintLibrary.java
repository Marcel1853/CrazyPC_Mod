package de.marcel1853.crazypc.client.os;

import static de.marcel1853.crazypc.Lang.tr;

import com.mojang.blaze3d.platform.InputConstants;
import de.marcel1853.crazypc.blueprint.Node;
import de.marcel1853.crazypc.blueprint.NodeDef;
import de.marcel1853.crazypc.client.Theme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * Bausteinbibliothek links: Suchfeld, aufklappbare Kategorien und die Variablen des Blueprints.
 * Bausteine werden auf die Fläche gezogen oder per Klick in der Mitte eingefügt.
 */
final class BlueprintLibrary {
    static final int WIDTH = 136, ROW = 13;

    private final BlueprintApp app;
    int x, y, w, h;
    boolean collapsed;
    private String query = "";
    boolean focused;
    private final Set<NodeDef.Category> open = EnumSet.of(NodeDef.Category.EVENT, NodeDef.Category.CUSTOM);
    private int scroll;
    // Ziehen eines Bausteins
    NodeDef dragDef;
    private double pressX, pressY;
    boolean dragging;

    private record Row(NodeDef.Category category, NodeDef def, int count) {
    }

    BlueprintLibrary(BlueprintApp app) {
        this.app = app;
    }

    private List<Row> rows() {
        List<Row> rows = new ArrayList<>();
        String q = query.toLowerCase();
        for (NodeDef.Category c : NodeDef.Category.values()) {
            List<NodeDef> defs = new ArrayList<>();
            for (NodeDef d : app.lib.all()) {
                if (d.category != c) continue;
                if (!q.isEmpty() && !d.title().toLowerCase().contains(q) && !d.description().toLowerCase().contains(q)) continue;
                defs.add(d);
            }
            if (defs.isEmpty() && (!q.isEmpty() || c != NodeDef.Category.CUSTOM)) continue;
            rows.add(new Row(c, null, defs.size()));
            if (!q.isEmpty() || open.contains(c)) for (NodeDef d : defs) rows.add(new Row(c, d, 0));
        }
        return rows;
    }

    private Set<String> variables() {
        Set<String> names = new TreeSet<>();
        for (Node n : app.graph.nodes()) {
            if (n.def.id.equals("ac_setvar") || n.def.id.equals("da_getvar")) names.add(n.param("name"));
        }
        return names;
    }

    private int listTop() {
        return y + 34;
    }

    private int varTop() {
        return y + h - 16 - Math.min(4, Math.max(1, variables().size())) * 11 - 4;
    }

    void render(GuiGraphicsExtractor g, Font font, int mx, int my) {
        if (collapsed) return;
        g.fill(x, y, x + w, y + h, Theme.PANEL);
        g.fill(x + w - 1, y, x + w, y + h, Theme.BORDER);
        // Suchfeld
        boolean hoverSearch = OsApp.in(mx, my, x + 6, y + 6, w - 12, 15);
        Theme.card(g, x + 6, y + 6, w - 12, 15, 3, Theme.SLOT, focused ? Theme.ACCENT : hoverSearch ? 0xFF3A4354 : Theme.BORDER);
        String shown = query.isEmpty() && !focused ? tr("Bausteine suchen …") : query;
        String vis = font.plainSubstrByWidth(shown, w - 24);
        g.text(font, vis, x + 11, y + 10, query.isEmpty() && !focused ? Theme.MUTED : Theme.TEXT, false);
        if (focused && (Util.getMillis() / 500) % 2 == 0) {
            int cx = x + 11 + font.width(vis);
            g.fill(cx, y + 9, cx + 1, y + 19, Theme.ACCENT);
        }
        g.text(font, tr("BIBLIOTHEK"), x + 8, y + 25, Theme.alpha(Theme.MUTED, 0xCC), false);

        int top = listTop(), bottom = varTop() - 4;
        List<Row> rows = rows();
        int maxScroll = Math.max(0, rows.size() * ROW - (bottom - top));
        scroll = Math.max(0, Math.min(scroll, maxScroll));
        g.enableScissor(x, top, x + w - 1, bottom);
        int ry = top - scroll;
        for (Row r : rows) {
            if (ry + ROW > top - ROW && ry < bottom) {
                boolean hover = OsApp.in(mx, my, x, ry, w - 1, ROW) && my >= top && my < bottom;
                if (r.def() == null) {
                    int c = r.category().color;
                    boolean isOpen = !query.isEmpty() || open.contains(r.category());
                    if (hover) g.fill(x + 1, ry, x + w - 1, ry + ROW, Theme.PANEL_LIGHT);
                    if (isOpen) g.fill(x + 1, ry + 1, x + 3, ry + ROW - 1, c);
                    Icons.chevron(g, x + 8, ry + 4, isOpen, Theme.MUTED);
                    g.text(font, r.category().label().toUpperCase(), x + 17, ry + 3, hover ? Theme.TEXT : Theme.mix(Theme.TEXT, Theme.MUTED, 0.3), false);
                    String cnt = String.valueOf(r.count());
                    g.text(font, cnt, x + w - 8 - font.width(cnt), ry + 3, Theme.alpha(Theme.MUTED, 0xAA), false);
                } else {
                    if (hover) Theme.card(g, x + 12, ry, w - 18, ROW, 2, Theme.alpha(r.category().color, 0x22), Theme.alpha(r.category().color, 0x88));
                    g.fill(x + 15, ry + 3, x + 17, ry + ROW - 3, r.category().color);
                    g.text(font, font.plainSubstrByWidth(r.def().title(), w - 36), x + 21, ry + 3, hover ? Theme.TEXT : Theme.mix(Theme.TEXT, Theme.MUTED, 0.2), false);
                    if (hover) {
                        g.text(font, "+", x + w - 14, ry + 3, Theme.ACCENT, false);
                        if (!dragging && !r.def().description().isEmpty()) app.tooltip(r.def().description(), mx, my);
                    }
                }
            }
            ry += ROW;
        }
        g.disableScissor();
        if (maxScroll > 0) {
            int trackH = bottom - top, barH = Math.max(10, trackH * trackH / (trackH + maxScroll));
            int by = top + (trackH - barH) * scroll / maxScroll;
            Theme.round(g, x + w - 4, by, 2, barH, 1, Theme.BORDER);
        }

        // Variablen
        int vt = varTop();
        g.fill(x + 6, vt - 2, x + w - 6, vt - 1, Theme.BORDER);
        g.text(font, tr("VARIABLEN"), x + 8, vt + 2, Theme.alpha(Theme.MUTED, 0xCC), false);
        Set<String> vars = variables();
        int vy = vt + 14;
        if (vars.isEmpty()) g.text(font, tr("Noch keine Variablen"), x + 10, vy, Theme.alpha(Theme.MUTED, 0x99), false);
        int i = 0;
        for (String v : vars) {
            if (i++ >= 4) break;
            boolean hover = OsApp.in(mx, my, x + 6, vy - 1, w - 12, 11);
            Theme.round(g, x + 10, vy + 2, 4, 4, 1, NodeDef.Category.DATA.color);
            g.text(font, font.plainSubstrByWidth(v, w - 40), x + 18, vy, hover ? Theme.TEXT : Theme.MUTED, false);
            if (hover) app.tooltip(tr("Klicken: „Variable lesen“ einfügen"), mx, my);
            vy += 11;
        }
    }

    /** Griff zum Ein-/Ausklappen der Bibliothek (am rechten Rand des Panels bzw. am linken Rand der Fläche). */
    int handleX() {
        return collapsed ? x : x + w;
    }

    void drawHandle(GuiGraphicsExtractor g, Font font, int mx, int my, int midY) {
        int hx = handleX();
        boolean hover = OsApp.in(mx, my, hx, midY - 12, 8, 24);
        Theme.card(g, hx, midY - 12, 8, 24, 2, hover ? Theme.PANEL_LIGHT : Theme.PANEL, Theme.BORDER);
        g.text(font, collapsed ? "›" : "‹", hx + 2, midY - 4, hover ? Theme.TEXT : Theme.MUTED, false);
    }

    boolean clickHandle(double mx, double my, int midY) {
        if (!OsApp.in(mx, my, handleX(), midY - 12, 8, 24)) return false;
        collapsed = !collapsed;
        focused = false;
        return true;
    }

    boolean contains(double mx, double my) {
        return !collapsed && mx >= x && mx < x + w && my >= y && my < y + h;
    }

    boolean mouseClicked(double mx, double my) {
        if (!contains(mx, my)) {
            focused = false;
            return false;
        }
        focused = OsApp.in(mx, my, x + 6, y + 6, w - 12, 15);
        if (focused) return true;
        int top = listTop(), bottom = varTop() - 4;
        if (my >= top && my < bottom) {
            int idx = (int) ((my - top + scroll) / ROW);
            List<Row> rows = rows();
            if (idx >= 0 && idx < rows.size()) {
                Row r = rows.get(idx);
                if (r.def() == null) {
                    if (!open.remove(r.category())) open.add(r.category());
                } else {
                    dragDef = r.def();
                    pressX = mx;
                    pressY = my;
                    dragging = false;
                }
            }
            return true;
        }
        int vy = varTop() + 14, i = 0;
        for (String v : variables()) {
            if (i++ >= 4) break;
            if (my >= vy - 1 && my < vy + 10) {
                app.edits.addVariableGetter(v);
                return true;
            }
            vy += 11;
        }
        return true;
    }

    void mouseDragged(double mx, double my) {
        if (dragDef != null && Math.hypot(mx - pressX, my - pressY) > 4) dragging = true;
    }

    /** Loslassen: auf der Fläche an der Stelle einfügen, sonst (einfacher Klick) in der Mitte. */
    boolean mouseReleased(double mx, double my) {
        if (dragDef == null) return false;
        NodeDef d = dragDef;
        dragDef = null;
        BlueprintCanvas c = app.canvas;
        if (dragging && c.contains(mx, my)) app.edits.add(d, (int) c.wx(mx) - 20, (int) c.wy(my) - 6);
        else if (!dragging) app.edits.add(d, c.centerX() - 50, c.centerY() - 20);
        dragging = false;
        return true;
    }

    void drawDragGhost(GuiGraphicsExtractor g, Font font, int mx, int my) {
        if (dragDef == null || !dragging) return;
        int gw = font.width(dragDef.title()) + 22;
        Theme.card(g, mx - 6, my - 7, gw, 15, 3, Theme.alpha(NodeView.BODY, 0xDD), dragDef.category.color);
        Theme.round(g, mx, my - 2, 4, 4, 1, dragDef.category.color);
        g.text(font, dragDef.title(), mx + 8, my - 3, Theme.TEXT, false);
    }

    void mouseScrolled(double amount) {
        scroll -= (int) Math.signum(amount) * ROW * 2;
    }

    boolean keyPressed(KeyEvent e) {
        if (!focused) return false;
        int k = e.key();
        if (k == InputConstants.KEY_ESCAPE || k == InputConstants.KEY_RETURN) focused = false;
        else if (k == InputConstants.KEY_BACKSPACE && !query.isEmpty()) query = query.substring(0, query.length() - 1);
        scroll = 0;
        return true;
    }

    boolean charTyped(CharacterEvent e) {
        if (!focused) return false;
        if (query.length() < 24) query += e.codepointAsString();
        scroll = 0;
        return true;
    }
}
