package de.marcel1853.crazypc.client.os;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.blueprint.Graph;
import de.marcel1853.crazypc.blueprint.Node;
import de.marcel1853.crazypc.client.Theme;
import net.minecraft.client.gui.Font;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;

/** Kleine Übersicht unten rechts: alle Bausteine und der sichtbare Ausschnitt; Klicken/Ziehen springt dorthin. */
final class BlueprintMinimap {
    static final int W = 112, H = 74, HEAD = 11;

    private final BlueprintCanvas canvas;
    boolean visible = true;
    private int bx, by;
    // Abbildung Welt → Karte (vom letzten Zeichnen)
    private double minX, minY, scale = 1;
    private int offX, offY;

    BlueprintMinimap(BlueprintCanvas canvas) {
        this.canvas = canvas;
    }

    /** Bildschirmfläche der Karte {x, y, w, h} oder null, wenn sie nicht gezeigt wird. */
    int[] area() {
        if (!visible || canvas.w < 260 || canvas.h < 160) return null;
        return new int[]{canvas.x + canvas.w - W - 8, canvas.y + canvas.h - H - 8, W, H};
    }

    boolean contains(double mx, double my) {
        return visible && mx >= bx && mx < bx + W && my >= by && my < by + H;
    }

    void render(GuiGraphicsExtractor g, Font font, Graph graph) {
        if (!visible || canvas.w < 260 || canvas.h < 160) return;
        bx = canvas.x + canvas.w - W - 8;
        by = canvas.y + canvas.h - H - 8;
        g.fill(bx + 2, by + 3, bx + W + 2, by + H + 3, 0x40000000);
        Theme.card(g, bx, by, W, H, 3, 0xEE151922, Theme.BORDER);
        g.text(font, tr("ÜBERSICHT"), bx + 5, by + 3, Theme.MUTED, false);
        String fit = tr("ALLES");
        g.text(font, fit, bx + W - 5 - font.width(fit), by + 3, Theme.alpha(Theme.ACCENT, 0xCC), false);

        // Grenzen: alle Bausteine plus sichtbarer Ausschnitt
        double vx0 = canvas.wx(canvas.x), vy0 = canvas.wy(canvas.y);
        double vx1 = canvas.wx(canvas.x + canvas.w), vy1 = canvas.wy(canvas.y + canvas.h);
        minX = vx0;
        minY = vy0;
        double maxX = vx1, maxY = vy1;
        for (Node n : graph.nodes()) {
            NodeView v = canvas.view(n);
            int nw = v != null ? v.w : 110, nh = v != null ? v.h : 40;
            minX = Math.min(minX, n.x);
            minY = Math.min(minY, n.y);
            maxX = Math.max(maxX, n.x + nw);
            maxY = Math.max(maxY, n.y + nh);
        }
        int mw = W - 10, mh = H - HEAD - 6;
        scale = Math.min(mw / Math.max(1, maxX - minX), mh / Math.max(1, maxY - minY));
        offX = bx + 5 + (int) ((mw - (maxX - minX) * scale) / 2);
        offY = by + HEAD + 2 + (int) ((mh - (maxY - minY) * scale) / 2);

        g.enableScissor(bx + 1, by + HEAD, bx + W - 1, by + H - 1);
        for (Node n : graph.nodes()) {
            NodeView v = canvas.view(n);
            int nw = v != null ? v.w : 110, nh = v != null ? v.h : 40;
            int x0 = mapX(n.x), y0 = mapY(n.y);
            int x1 = Math.max(x0 + 2, mapX(n.x + nw)), y1 = Math.max(y0 + 2, mapY(n.y + nh));
            g.fill(x0, y0, x1, y1, Theme.alpha(n.def.category.color, n == canvas.selected ? 0xFF : 0xAA));
        }
        int rx0 = mapX(vx0), ry0 = mapY(vy0), rx1 = mapX(vx1), ry1 = mapY(vy1);
        int c = Theme.alpha(Theme.TEXT, 0x99);
        g.fill(rx0, ry0, rx1, ry0 + 1, c);
        g.fill(rx0, ry1 - 1, rx1, ry1, c);
        g.fill(rx0, ry0, rx0 + 1, ry1, c);
        g.fill(rx1 - 1, ry0, rx1, ry1, c);
        g.disableScissor();
    }

    private int mapX(double wx) {
        return offX + (int) Math.round((wx - minX) * scale);
    }

    private int mapY(double wy) {
        return offY + (int) Math.round((wy - minY) * scale);
    }

    /** Klick oder Ziehen auf der Karte: Ausschnitt dorthin legen. Liefert true, wenn die Karte getroffen wurde. */
    boolean click(Graph graph, double mx, double my) {
        if (!contains(mx, my)) return false;
        if (my < by + HEAD) {
            canvas.fit(graph);
            return true;
        }
        jump(mx, my);
        return true;
    }

    void jump(double mx, double my) {
        double wx = minX + (mx - offX) / scale, wy = minY + (my - offY) / scale;
        canvas.offX = (float) (canvas.w / 2.0 - wx * canvas.zoom());
        canvas.offY = (float) (canvas.h / 2.0 - wy * canvas.zoom());
    }
}
