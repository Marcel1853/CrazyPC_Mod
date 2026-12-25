package de.marcel1853.crazypc.client.os;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.blueprint.Graph;
import de.marcel1853.crazypc.blueprint.Node;
import de.marcel1853.crazypc.blueprint.NodeDef;
import de.marcel1853.crazypc.blueprint.NodeDef.Param;
import de.marcel1853.crazypc.blueprint.NodeDef.ParamKind;
import de.marcel1853.crazypc.blueprint.NodeDef.Pin;
import de.marcel1853.crazypc.client.Theme;
import net.minecraft.client.gui.Font;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;

/**
 * Maße und Zeichnen eines Bausteins in Weltkoordinaten. Aufbau von oben nach unten:
 * Kopf (Titel, Ablauf-Eingang links, Ablauf-Ausgang rechts), Einstellungen, Werteingänge, Ausgänge.
 * Einstellungen und offene Eingänge haben ein Feld, das rechts bündig in einer Spalte steht.
 */
final class NodeView {
    static final int HEAD = 16, ROW = 13, FIELD_H = 11;
    static final int BODY = 0xFF1C212B, HEAD_BG = 0xFF262C37, FIELD = 0xFF121620, FIELD_BORDER = 0xFF323A49;

    record Slot(Pin pin, boolean input, int cx, int cy) {
    }

    /** Anklickbares Feld: Einstellung (param = true) oder Standardwert eines offenen Eingangs. */
    record Chip(String key, boolean param, boolean choice, int x, int y, int w, int h, String text) {
        boolean hit(double wx, double wy) {
            return wx >= x && wx < x + w && wy >= y && wy < y + h;
        }
    }

    private record Label(String text, int x, int y, int color) {
    }

    final Node node;
    final int x, y, w, h;
    final List<Slot> slots = new ArrayList<>();
    final List<Chip> chips = new ArrayList<>();
    private final List<Label> labels = new ArrayList<>();

    NodeView(Node n, Graph g, Font font) {
        this.node = n;
        this.x = n.x;
        this.y = n.y;
        NodeDef d = n.def;
        List<Pin> ins = d.inputs(n), outs = d.outputs(n);
        Pin headIn = !ins.isEmpty() && ins.get(0).type().isExec() && ins.get(0).label().isEmpty() ? ins.get(0) : null;
        Pin headOut = null;
        for (Pin p : outs) {
            if (p.type().isExec() && p.label().isEmpty()) {
                headOut = p;
                break;
            }
        }
        List<Pin> valueIns = new ArrayList<>();
        for (Pin p : ins) if (p != headIn) valueIns.add(p);
        List<Pin> rowOuts = new ArrayList<>();
        for (Pin p : outs) if (p != headOut) rowOuts.add(p);

        // Spalten: Beschriftung links, Felder rechts
        int labelW = 0, fieldW = 40;
        for (Param p : d.params()) {
            labelW = Math.max(labelW, font.width(p.label()));
            fieldW = Math.max(fieldW, Math.min(90, font.width(shownParam(n, p)) + (p.kind() == ParamKind.CHOICE ? 16 : 10)));
        }
        for (Pin p : valueIns) {
            labelW = Math.max(labelW, font.width(p.label()));
            if (!p.type().isExec()) fieldW = Math.max(fieldW, Math.min(90, font.width(display(n.inputValue(p))) + 10));
        }
        int outW = 0;
        for (Pin p : rowOuts) outW = Math.max(outW, font.width(p.label()));
        int width = Math.max(font.width(n.displayTitle()) + 34, labelW + fieldW + 24);
        width = Math.max(width, outW + 24);
        this.w = Math.max(width, 112);
        int fx = Math.max(x + 14 + labelW, x + w - 7 - fieldW);
        int fw = x + w - 7 - fx;

        if (headIn != null) slots.add(new Slot(headIn, true, x, y + HEAD / 2));
        if (headOut != null) slots.add(new Slot(headOut, false, x + w, y + HEAD / 2));

        int ry = y + HEAD + 4;
        for (Param p : d.params()) {
            labels.add(new Label(p.label(), x + 8, ry + 2, Theme.MUTED));
            boolean choice = p.kind() == ParamKind.CHOICE;
            String v = shownParam(n, p);
            chips.add(new Chip(p.key(), true, choice, fx, ry, fw, FIELD_H, font.plainSubstrByWidth(v, fw - (choice ? 14 : 8))));
            ry += ROW;
        }
        for (Pin p : valueIns) {
            int cy = ry + FIELD_H / 2;
            slots.add(new Slot(p, true, x, cy));
            int lc = p.type().isExec() ? Theme.TEXT : Theme.mix(p.type().color, Theme.TEXT, 0.45);
            labels.add(new Label(p.label(), x + 8, ry + 2, lc));
            if (!p.type().isExec() && g.linkInto(n, p.key()) == null) {
                String v = display(n.inputValue(p));
                boolean bool = p.type() == NodeDef.PinType.BOOL;
                chips.add(new Chip(p.key(), false, bool, fx, ry, fw, FIELD_H, font.plainSubstrByWidth(v, fw - 8)));
            }
            ry += ROW;
        }
        if (!rowOuts.isEmpty() && (ry > y + HEAD + 4)) ry += 2;
        for (Pin p : rowOuts) {
            int cy = ry + FIELD_H / 2;
            slots.add(new Slot(p, false, x + w, cy));
            int lc = p.type().isExec() ? Theme.TEXT : Theme.mix(p.type().color, Theme.TEXT, 0.45);
            labels.add(new Label(p.label(), x + w - 8 - font.width(p.label()), ry + 2, lc));
            ry += ROW;
        }
        this.h = Math.max(ry - y + 3, HEAD + 8);
    }

    private static String display(String v) {
        return v.isEmpty() ? "–" : v.replace('\n', ' ');
    }

    static String shownParam(Node n, Param p) {
        String v = n.param(p.key());
        if (p.kind() == ParamKind.CODE) {
            String first = v.split("\n", 2)[0];
            return first.isBlank() ? "Code …" : first;
        }
        if (p.kind() == ParamKind.CHOICE) return tr(v);
        return v.isEmpty() ? "–" : v;
    }

    boolean contains(double wx, double wy) {
        return wx >= x - 4 && wx < x + w + 4 && wy >= y && wy < y + h;
    }

    boolean onHeader(double wx, double wy) {
        return contains(wx, wy) && wy < y + HEAD;
    }

    Slot slotAt(double wx, double wy) {
        Slot best = null;
        double bestD = 42;
        for (Slot s : slots) {
            double dx = wx - s.cx(), dy = wy - s.cy(), d = dx * dx + dy * dy;
            if (d < bestD) {
                best = s;
                bestD = d;
            }
        }
        return best;
    }

    Slot slot(String key, boolean input) {
        for (Slot s : slots) if (s.input() == input && s.pin().key().equals(key)) return s;
        return null;
    }

    Chip chipAt(double wx, double wy) {
        for (Chip c : chips) if (c.hit(wx, wy)) return c;
        return null;
    }

    // ==================================================================

    void draw(GuiGraphicsExtractor g, Font font, Graph graph, boolean selected, boolean hover, double wmx, double wmy) {
        int cat = node.def.category.color;
        g.fill(x + 2, y + 3, x + w + 2, y + h + 3, 0x50000000);
        int border = selected ? Theme.mix(cat, 0xFFFFFFFF, 0.25) : hover ? 0xFF4A5366 : 0xFF2E3542;
        Theme.card(g, x, y, w, h, 3, BODY, border);
        g.fill(x + 1, y + 1, x + w - 1, y + HEAD, Theme.mix(HEAD_BG, cat, 0.10));
        g.fill(x + 1, y + HEAD, x + w - 1, y + HEAD + 1, 0xFF151920);
        if (selected) g.fill(x + 1, y + 1, x + w - 1, y + 2, cat);
        Theme.round(g, x + 8, y + 6, 4, 4, 1, cat);
        String title = font.plainSubstrByWidth(node.displayTitle(), w - 30);
        g.text(font, title, x + 16, y + 4, Theme.TEXT, false);

        for (Label l : labels) g.text(font, l.text(), l.x(), l.y(), l.color(), false);
        for (Chip c : chips) {
            boolean hov = c.hit(wmx, wmy);
            Theme.card(g, c.x(), c.y(), c.w(), c.h(), 2, hov ? 0xFF1A2130 : FIELD, hov ? Theme.ACCENT : FIELD_BORDER);
            int tc = c.param() ? Theme.TEXT : Theme.mix(Theme.TEXT, Theme.MUTED, 0.3);
            if (c.choice() && c.param()) {
                g.text(font, c.text(), c.x() + 4, c.y() + 2, tc, false);
                g.text(font, "v", c.x() + c.w() - 8, c.y() + 1, Theme.MUTED, false);
            } else if (c.choice()) {
                // Ja/Nein-Feld: kleiner Schalter links, Wert rechts
                boolean on = c.text().equals("true");
                Theme.round(g, c.x() + 3, c.y() + 3, 3, 5, 1, on ? Theme.OK : Theme.BAD);
                g.text(font, c.text(), c.x() + c.w() - 4 - font.width(c.text()), c.y() + 2, tc, false);
            } else {
                g.text(font, c.text(), c.x() + c.w() - 4 - font.width(c.text()), c.y() + 2, tc, false);
            }
        }
        for (Slot s : slots) {
            Pin p = s.pin();
            boolean linked = s.input() ? !graph.linksInto(node, p.key()).isEmpty() : graph.hasLinkFrom(node, p.key());
            boolean hov = Math.abs(wmx - s.cx()) < 6 && Math.abs(wmy - s.cy()) < 6;
            drawPin(g, s.cx(), s.cy(), p.type(), linked, hov);
        }
    }

    static void drawPin(GuiGraphicsExtractor g, int cx, int cy, NodeDef.PinType type, boolean filled, boolean hover) {
        int c = hover ? Theme.mix(type.color, 0xFFFFFFFF, 0.5) : type.color;
        if (type.isExec()) {
            // Raute ◆
            for (int i = 0; i <= 3; i++) g.fill(cx - i, cy - 3 + i, cx + i + 1, cy - 2 + i, c);
            for (int i = 0; i < 3; i++) g.fill(cx - 2 + i, cy + 1 + i, cx + 3 - i, cy + 2 + i, c);
            if (!filled) g.fill(cx - 1, cy - 1, cx + 2, cy + 2, BODY);
        } else {
            Theme.round(g, cx - 3, cy - 3, 7, 7, 3, c);
            if (!filled) Theme.round(g, cx - 1, cy - 1, 3, 3, 1, BODY);
        }
    }
}
