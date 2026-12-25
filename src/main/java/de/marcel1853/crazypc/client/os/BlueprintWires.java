package de.marcel1853.crazypc.client.os;

import de.marcel1853.crazypc.blueprint.Graph;
import de.marcel1853.crazypc.blueprint.NodeDef;
import de.marcel1853.crazypc.client.Theme;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;

/**
 * Verbindungslinien im Blueprint-Editor. Doppelklick auf eine Linie setzt einen Knickpunkt (beliebig viele),
 * Ziehen verschiebt ihn, Rechtsklick entfernt ihn.
 */
final class BlueprintWires {
    /** Gerades Stück direkt am Anschluss. */
    private static final int STUB = 10;

    /** Stelle auf einer Linie: index = Knickpunkt oder (bei leg) Abschnitt, in den ein neuer Punkt käme. */
    private record Hit(Graph.Link link, int index) {
    }

    private final BlueprintCanvas canvas;
    private Graph.Link dragLink;
    private int[] dragPoint;
    private boolean saved;

    BlueprintWires(BlueprintCanvas canvas) {
        this.canvas = canvas;
    }

    // ---------------- Zeichnen ----------------

    void render(GuiGraphicsExtractor g, Graph graph, double wmx, double wmy) {
        Hit hover = pointAt(graph, wmx, wmy);
        for (Graph.Link l : graph.links) {
            NodeView.Slot[] ends = ends(l);
            if (ends == null) continue;
            boolean hl = canvas.selected == null || canvas.selected.id == l.fromNode() || canvas.selected.id == l.toNode();
            int color = color(ends[0].pin().type(), hl);
            for (List<int[]> leg : legs(ends[0].cx(), ends[0].cy(), ends[1].cx(), ends[1].cy(), l.bends())) draw(g, leg, color);
            for (int[] p : l.bends()) {
                boolean on = p == dragPoint || dragPoint == null && hover != null && hover.link == l && l.bends().get(hover.index) == p;
                int r = on ? 4 : 3;
                g.fill(p[0] - r, p[1] - r, p[0] + r, p[1] + r, on ? Theme.TEXT : color);
                g.fill(p[0] - r + 1, p[1] - r + 1, p[0] + r - 1, p[1] + r - 1, on ? color : BlueprintCanvas.BG);
            }
        }
    }

    /** Linie ohne Knickpunkte, z. B. beim Ziehen einer neuen Verbindung. */
    static void drawWire(GuiGraphicsExtractor g, int ax, int ay, int bx, int by, NodeDef.PinType type) {
        for (List<int[]> leg : legs(ax, ay, bx, by, List.of())) draw(g, leg, color(type, true));
    }

    private static int color(NodeDef.PinType type, boolean highlight) {
        int c = type.isExec() ? 0xFFE6EAF2 : type.color;
        return highlight ? c : Theme.mix(c, BlueprintCanvas.BG, 0.55);
    }

    private static void draw(GuiGraphicsExtractor g, List<int[]> line, int color) {
        for (int i = 1; i < line.size(); i++) seg(g, line.get(i - 1)[0], line.get(i - 1)[1], line.get(i)[0], line.get(i)[1], color);
    }

    /** Strich, 2 Pixel dick. */
    private static void seg(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int c) {
        if (x0 == x1 || y0 == y1) {
            g.fill(Math.min(x0, x1) - 1, Math.min(y0, y1) - 1, Math.max(x0, x1) + 1, Math.max(y0, y1) + 1, c);
            return;
        }
        int n = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
        for (int i = 0; i <= n; i++) {
            int px = x0 + (x1 - x0) * i / n, py = y0 + (y1 - y0) * i / n;
            g.fill(px - 1, py - 1, px + 1, py + 1, c);
        }
    }

    // ---------------- Verlauf ----------------

    /** Eckpunkte je Abschnitt zwischen zwei Knickpunkten: gerade Stücke und 45°-Schrägen. */
    private static List<List<int[]>> legs(int ax, int ay, int bx, int by, List<int[]> bends) {
        List<List<int[]>> out = new ArrayList<>();
        if (bends.isEmpty()) {
            List<int[]> leg = new ArrayList<>();
            leg.add(new int[]{ax, ay});
            if (bx - ax >= 2 * STUB) leg(leg, ax + STUB, ay, bx - STUB, by);
            else {   // rückwärts: außen herum
                int mid = Math.abs(by - ay) < 30 ? Math.max(ay, by) + 30 : (ay + by) / 2;
                leg.add(new int[]{ax + STUB, ay});
                leg.add(new int[]{ax + STUB, mid});
                leg.add(new int[]{bx - STUB, mid});
                leg.add(new int[]{bx - STUB, by});
            }
            leg.add(new int[]{bx, by});
            out.add(leg);
            return out;
        }
        int px = ax + STUB, py = ay;
        for (int i = 0; i <= bends.size(); i++) {
            boolean last = i == bends.size();
            int qx = last ? bx - STUB : bends.get(i)[0], qy = last ? by : bends.get(i)[1];
            List<int[]> leg = new ArrayList<>();
            if (i == 0) leg.add(new int[]{ax, ay});
            leg(leg, px, py, qx, qy);
            if (last) leg.add(new int[]{bx, by});
            out.add(leg);
            px = qx;
            py = qy;
        }
        return out;
    }

    /** Gerade, Schräge, Gerade: entlang der längeren Richtung, die Schräge in der Mitte. */
    private static void leg(List<int[]> out, int x0, int y0, int x1, int y1) {
        int dx = x1 - x0, dy = y1 - y0, sx = Integer.signum(dx), sy = Integer.signum(dy);
        int diag = Math.min(Math.abs(dx), Math.abs(dy)), rest = (Math.max(Math.abs(dx), Math.abs(dy)) - diag) / 2;
        boolean flat = Math.abs(dx) >= Math.abs(dy);
        int mx = x0 + (flat ? sx * rest : 0), my = y0 + (flat ? 0 : sy * rest);
        out.add(new int[]{x0, y0});
        out.add(new int[]{mx, my});
        out.add(new int[]{mx + sx * diag, my + sy * diag});
        out.add(new int[]{x1, y1});
    }

    /** Ausgang und Eingang einer Verbindung oder null, wenn einer fehlt. */
    private NodeView.Slot[] ends(Graph.Link l) {
        NodeView a = canvas.view(l.fromNode()), b = canvas.view(l.toNode());
        if (a == null || b == null) return null;
        NodeView.Slot sa = a.slot(l.fromPin(), false), sb = b.slot(l.toPin(), true);
        return sa == null || sb == null ? null : new NodeView.Slot[]{sa, sb};
    }

    // ---------------- Eingabe (Weltkoordinaten) ----------------

    private double reach() {
        return Math.max(5, 5 / canvas.zoom());
    }

    private Hit pointAt(Graph graph, double x, double y) {
        double r = reach();
        for (int k = graph.links.size() - 1; k >= 0; k--) {
            Graph.Link l = graph.links.get(k);
            for (int i = 0; i < l.bends().size(); i++) {
                int[] p = l.bends().get(i);
                if (Math.abs(p[0] - x) <= r && Math.abs(p[1] - y) <= r) return new Hit(l, i);
            }
        }
        return null;
    }

    private Hit legAt(Graph graph, double x, double y) {
        Hit best = null;
        double d = reach();
        for (Graph.Link l : graph.links) {
            NodeView.Slot[] e = ends(l);
            if (e == null) continue;
            List<List<int[]>> legs = legs(e[0].cx(), e[0].cy(), e[1].cx(), e[1].cy(), l.bends());
            for (int i = 0; i < legs.size(); i++) {
                List<int[]> leg = legs.get(i);
                for (int k = 1; k < leg.size(); k++) {
                    double now = distance(leg.get(k - 1), leg.get(k), x, y);
                    if (now > d) continue;
                    d = now;
                    best = new Hit(l, i);
                }
            }
        }
        return best;
    }

    private static double distance(int[] a, int[] b, double x, double y) {
        double dx = b[0] - a[0], dy = b[1] - a[1], len = dx * dx + dy * dy;
        double t = len == 0 ? 0 : Math.max(0, Math.min(1, ((x - a[0]) * dx + (y - a[1]) * dy) / len));
        return Math.hypot(a[0] + t * dx - x, a[1] + t * dy - y);
    }

    boolean overPoint(Graph graph, double x, double y) {
        return dragPoint == null && pointAt(graph, x, y) != null;
    }

    /** Linksklick: Knickpunkt greifen, bei Doppelklick auf die Linie einen neuen setzen. */
    boolean press(Graph graph, double x, double y, boolean doubleClick, BlueprintEdits edits) {
        Hit h = pointAt(graph, x, y);
        saved = false;
        if (h == null && doubleClick && (h = legAt(graph, x, y)) != null) {
            edits.checkpoint();
            saved = true;
            h.link.bends().add(h.index, new int[]{snap(x), snap(y)});
            edits.changed();
        }
        if (h == null) return false;
        dragLink = h.link;
        dragPoint = h.link.bends().get(h.index);
        return true;
    }

    boolean drag(double x, double y, BlueprintEdits edits) {
        if (dragPoint == null) return false;
        int nx = snap(x), ny = snap(y);
        // an den Nachbarpunkten ausrichten, damit gerade Linien auch gerade werden
        NodeView.Slot[] e = ends(dragLink);
        int i = dragLink.bends().indexOf(dragPoint), last = dragLink.bends().size() - 1;
        if (e != null && i >= 0) {
            int[] before = i > 0 ? dragLink.bends().get(i - 1) : new int[]{e[0].cx() + STUB, e[0].cy()};
            int[] after = i < last ? dragLink.bends().get(i + 1) : new int[]{e[1].cx() - STUB, e[1].cy()};
            for (int[] p : new int[][]{before, after}) {
                if (Math.abs(p[0] - x) <= 5) nx = p[0];
                if (Math.abs(p[1] - y) <= 5) ny = p[1];
            }
        }
        if (nx == dragPoint[0] && ny == dragPoint[1]) return true;
        if (!saved) edits.checkpoint();
        saved = true;
        dragPoint[0] = nx;
        dragPoint[1] = ny;
        edits.changed();
        return true;
    }

    void release() {
        dragLink = null;
        dragPoint = null;
    }

    /** Rechtsklick auf einen Knickpunkt entfernt ihn. */
    boolean remove(Graph graph, double x, double y, BlueprintEdits edits) {
        Hit h = pointAt(graph, x, y);
        if (h == null) return false;
        edits.checkpoint();
        h.link.bends().remove(h.index);
        edits.changed();
        return true;
    }

    private static int snap(double v) {
        return (int) Math.round(v / 8) * 8;
    }
}
