package de.marcel1853.crazypc.client.os;

import static de.marcel1853.crazypc.Lang.tr;

import com.mojang.blaze3d.platform.InputConstants;
import de.marcel1853.crazypc.blueprint.Graph;
import de.marcel1853.crazypc.blueprint.Node;
import de.marcel1853.crazypc.client.Theme;
import net.minecraft.client.gui.Font;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;

import java.util.HashMap;
import java.util.Map;

/** Die Zeichenfläche des Blueprint-Editors: Raster, Bausteine, Verbindungen, Zoom, Verschieben, Übersicht. */
final class BlueprintCanvas {
    static final float[] ZOOMS = {0.5f, 0.6f, 0.75f, 0.85f, 1f, 1.15f, 1.3f, 1.5f};
    static final int GRID = 16, DEFAULT_ZOOM = 4;
    static final int BG = 0xFF101319;

    private final BlueprintApp app;
    final BlueprintMinimap minimap = new BlueprintMinimap(this);
    private final BlueprintWires wires = new BlueprintWires(this);
    int x, y, w, h;
    float offX = 60, offY = 60;
    int zoomIndex = DEFAULT_ZOOM;
    Node selected;

    private final Map<Integer, NodeView> views = new HashMap<>();
    private Node dragNode;
    private double dragDX, dragDY;
    private boolean dragMoved, panning, rightPending, minimapDrag;
    private double panStartX, panStartY, panMouseX, panMouseY;
    private Node linkNode;
    private NodeView.Slot linkSlot;
    private double linkMouseX, linkMouseY;

    BlueprintCanvas(BlueprintApp app) {
        this.app = app;
    }

    float zoom() {
        return ZOOMS[zoomIndex];
    }

    double wx(double mx) {
        return (mx - x - offX) / zoom();
    }

    double wy(double my) {
        return (my - y - offY) / zoom();
    }

    int centerX() {
        return (int) wx(x + w / 2.0);
    }

    int centerY() {
        return (int) wy(y + h / 2.0);
    }

    boolean contains(double mx, double my) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    NodeView view(Node n) {
        return views.get(n.id);
    }

    NodeView view(int id) {
        return views.get(id);
    }

    // ==================================================================
    // Zeichnen
    // ==================================================================

    void render(GuiGraphicsExtractor g, Font font, Graph graph, int mx, int my) {
        g.fill(x, y, x + w, y + h, BG);
        g.enableScissor(x, y, x + w, y + h);
        drawGrid(g);
        views.clear();
        for (Node n : graph.nodes()) views.put(n.id, new NodeView(n, graph, font));

        float z = zoom();
        boolean inCanvas = contains(mx, my) && !app.popupOpen() && !minimap.contains(mx, my);
        double wmx = inCanvas ? wx(mx) : -1e6, wmy = inCanvas ? wy(my) : -1e6;
        g.pose().pushMatrix();
        g.pose().translate(x + offX, y + offY);
        g.pose().scale(z, z);
        wires.render(g, graph, wmx, wmy);
        Node hoverNode = null;
        for (Node n : graph.nodes()) if (views.get(n.id).contains(wmx, wmy)) hoverNode = n;
        for (Node n : graph.nodes()) {
            if (n != selected) views.get(n.id).draw(g, font, graph, false, n == hoverNode, wmx, wmy);
        }
        if (selected != null && views.containsKey(selected.id)) views.get(selected.id).draw(g, font, graph, true, false, wmx, wmy);
        if (linkSlot != null) {
            NodeView v = views.get(linkNode.id);
            NodeView.Slot s = v == null ? null : v.slot(linkSlot.pin().key(), linkSlot.input());
            if (s != null) {
                int ex = (int) wx(linkMouseX), ey = (int) wy(linkMouseY);
                if (s.input()) BlueprintWires.drawWire(g, ex, ey, s.cx(), s.cy(), s.pin().type());
                else BlueprintWires.drawWire(g, s.cx(), s.cy(), ex, ey, s.pin().type());
            }
        }
        g.pose().popMatrix();
        g.disableScissor();

        if (graph.nodes().isEmpty()) {
            g.centeredText(font, tr("Bausteine aus der Bibliothek hierher ziehen"), x + w / 2, y + h / 2 - 10, Theme.MUTED);
            g.centeredText(font, tr("oder Rechtsklick / Leertaste"), x + w / 2, y + h / 2 + 2, Theme.alpha(Theme.MUTED, 0xAA));
        }
        minimap.render(g, font, graph);
        if (inCanvas && hoverNode != null && views.get(hoverNode.id).onHeader(wmx, wmy) && dragNode == null && linkSlot == null) {
            String d = hoverNode.def.description();
            if (!d.isEmpty()) app.tooltip(d, mx, my);
        } else if (inCanvas && hoverNode == null && linkSlot == null && wires.overPoint(graph, wmx, wmy)) {
            app.tooltip(tr("Ziehen verschiebt, Rechtsklick entfernt den Knickpunkt"), mx, my);
        }
    }

    private void drawGrid(GuiGraphicsExtractor g) {
        float step = GRID * zoom();
        double startX = ((offX % step) + step) % step, startY = ((offY % step) + step) % step;
        int ix0 = (int) Math.floor(-offX / step), iy0 = (int) Math.floor(-offY / step);
        int ix = 0;
        for (double gx = startX; gx < w; gx += step, ix++) {
            int iy = 0;
            for (double gy = startY; gy < h; gy += step, iy++) {
                boolean big = Math.floorMod(ix0 + ix + 1, 4) == 0 && Math.floorMod(iy0 + iy + 1, 4) == 0;
                int px = x + (int) gx, py = y + (int) gy;
                g.fill(px, py, px + 1, py + 1, big ? 0xFF2A3140 : 0xFF1C212B);
            }
        }
    }

    // ==================================================================
    // Eingabe
    // ==================================================================

    private NodeView topViewAt(Graph graph, double wx, double wy) {
        if (selected != null) {
            NodeView v = views.get(selected.id);
            if (v != null && v.contains(wx, wy)) return v;
        }
        NodeView hit = null;
        for (Node n : graph.nodes()) {
            NodeView v = views.get(n.id);
            if (v != null && v.contains(wx, wy)) hit = v;
        }
        return hit;
    }

    private NodeView.Slot slotAt(Graph graph, double wx, double wy, Node[] owner) {
        for (Node n : graph.nodes()) {
            NodeView v = views.get(n.id);
            if (v == null) continue;
            NodeView.Slot s = v.slotAt(wx, wy);
            if (s != null) {
                owner[0] = n;
                return s;
            }
        }
        return null;
    }

    boolean mouseClicked(Graph graph, double mx, double my, int button, boolean doubleClick) {
        if (button == InputConstants.MOUSE_BUTTON_LEFT && minimap.click(graph, mx, my)) {
            minimapDrag = true;
            return true;
        }
        double wx = wx(mx), wy = wy(my);
        Node[] owner = new Node[1];
        if (button == InputConstants.MOUSE_BUTTON_MIDDLE) {
            startPan(mx, my);
            return true;
        }
        NodeView.Slot slot = slotAt(graph, wx, wy, owner);
        BlueprintEdits ed = app.edits;
        if (button == InputConstants.MOUSE_BUTTON_RIGHT) {
            if (slot != null) {
                ed.disconnect(owner[0], slot);
                return true;
            }
            NodeView v = topViewAt(graph, wx, wy);
            if (v != null) {
                selected = v.node;
                ed.nodeMenu(v.node, mx, my);
            } else if (!wires.remove(graph, wx, wy, ed)) {
                startPan(mx, my);
                panning = false; // erst beim Bewegen verschieben, sonst Palette
                rightPending = true;
            }
            return true;
        }
        if (button != InputConstants.MOUSE_BUTTON_LEFT) return false;
        if (slot != null) {
            // Vom belegten Werteingang aus: Verbindung lösen und am anderen Ende weiterziehen
            if (slot.input() && !slot.pin().type().isExec()) {
                Graph.Link l = graph.linkInto(owner[0], slot.pin().key());
                if (l != null && views.get(l.fromNode()) != null) {
                    ed.checkpoint();
                    graph.links.remove(l);
                    ed.changed();
                    startLink(graph.node(l.fromNode()), views.get(l.fromNode()).slot(l.fromPin(), false), mx, my);
                    return true;
                }
            }
            startLink(owner[0], slot, mx, my);
            return true;
        }
        NodeView v = topViewAt(graph, wx, wy);
        if (v != null) {
            selected = v.node;
            NodeView.Chip chip = v.chipAt(wx, wy);
            if (chip != null) {
                ed.editChip(v.node, chip, mx, my);
                return true;
            }
            dragNode = v.node;
            dragDX = wx - v.node.x;
            dragDY = wy - v.node.y;
            dragMoved = false;
            return true;
        }
        if (wires.press(graph, wx, wy, doubleClick, ed)) return true;
        selected = null;
        startPan(mx, my);
        return true;
    }

    private void startLink(Node n, NodeView.Slot s, double mx, double my) {
        linkNode = n;
        linkSlot = s;
        linkMouseX = mx;
        linkMouseY = my;
    }

    private void startPan(double mx, double my) {
        panning = true;
        panStartX = offX;
        panStartY = offY;
        panMouseX = mx;
        panMouseY = my;
    }

    boolean mouseDragged(double mx, double my) {
        if (minimapDrag) {
            minimap.jump(mx, my);
            return true;
        }
        if (linkSlot != null) {
            linkMouseX = mx;
            linkMouseY = my;
            return true;
        }
        if (wires.drag(wx(mx), wy(my), app.edits)) return true;
        if (dragNode != null) {
            int nx = Math.round((float) (wx(mx) - dragDX) / 8f) * 8, ny = Math.round((float) (wy(my) - dragDY) / 8f) * 8;
            if (nx != dragNode.x || ny != dragNode.y) {
                if (!dragMoved) app.edits.checkpoint();
                dragMoved = true;
                dragNode.x = nx;
                dragNode.y = ny;
                app.edits.changed();
            }
            return true;
        }
        if (rightPending && Math.hypot(mx - panMouseX, my - panMouseY) > 3) {
            rightPending = false;
            panning = true;
        }
        if (panning) {
            offX = (float) (panStartX + mx - panMouseX);
            offY = (float) (panStartY + my - panMouseY);
            return true;
        }
        return false;
    }

    boolean mouseReleased(Graph graph, double mx, double my, int button) {
        minimapDrag = false;
        wires.release();
        if (rightPending && button == InputConstants.MOUSE_BUTTON_RIGHT) {
            rightPending = false;
            app.edits.openPalette(mx, my, (int) wx(mx), (int) wy(my), null, null);
        }
        panning = false;
        dragNode = null;
        if (linkSlot != null) {
            Node[] owner = new Node[1];
            NodeView.Slot target = slotAt(graph, wx(mx), wy(my), owner);
            Node from = linkNode;
            NodeView.Slot fromSlot = linkSlot;
            linkSlot = null;
            linkNode = null;
            if (target != null && target.input() != fromSlot.input()) {
                if (fromSlot.input()) app.edits.connect(owner[0], target.pin().key(), from, fromSlot.pin().key());
                else app.edits.connect(from, fromSlot.pin().key(), owner[0], target.pin().key());
            } else if (target == null && contains(mx, my)) {
                // ins Leere gezogen: Palette öffnen und den neuen Baustein gleich anschließen
                app.edits.openPalette(mx, my, (int) wx(mx), (int) wy(my) - 8, from, fromSlot);
            }
        }
        return true;
    }

    boolean mouseScrolled(double mx, double my, double amount) {
        int old = zoomIndex;
        zoomIndex = Math.max(0, Math.min(ZOOMS.length - 1, zoomIndex + (amount > 0 ? 1 : -1)));
        if (old == zoomIndex) return true;
        double wx = (mx - x - offX) / ZOOMS[old], wy = (my - y - offY) / ZOOMS[old];
        offX = (float) (mx - x - wx * zoom());
        offY = (float) (my - y - wy * zoom());
        return true;
    }

    /** Zeigt alle Bausteine (oder die Startansicht bei leerem Blueprint). */
    void fit(Graph graph) {
        zoomIndex = DEFAULT_ZOOM;
        if (graph.nodes().isEmpty()) {
            offX = 60;
            offY = 60;
            return;
        }
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE;
        for (Node n : graph.nodes()) {
            NodeView v = views.get(n.id);
            minX = Math.min(minX, n.x);
            minY = Math.min(minY, n.y);
            maxX = Math.max(maxX, n.x + (v != null ? v.w : 120));
            maxY = Math.max(maxY, n.y + (v != null ? v.h : 50));
        }
        for (Graph.Link l : graph.links) {
            for (int[] p : l.bends()) {
                minX = Math.min(minX, p[0]);
                minY = Math.min(minY, p[1]);
                maxX = Math.max(maxX, p[0]);
                maxY = Math.max(maxY, p[1]);
            }
        }
        while (zoomIndex > 0 && ((maxX - minX) * zoom() > w - 40 || (maxY - minY) * zoom() > h - 40)) zoomIndex--;
        offX = (float) (w / 2.0 - (minX + maxX) / 2.0 * zoom());
        offY = (float) (h / 2.0 - (minY + maxY) / 2.0 * zoom());
    }
}
