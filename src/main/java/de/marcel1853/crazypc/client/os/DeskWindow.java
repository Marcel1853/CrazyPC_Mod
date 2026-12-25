package de.marcel1853.crazypc.client.os;

import de.marcel1853.crazypc.client.Theme;
import net.minecraft.client.gui.Font;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;

/** Ein Fenster auf dem Schreibtisch: Rahmen, Titelleiste mit drei Knöpfen und die App darin. */
final class DeskWindow {
    static final int TITLE = 17, GRIP = 5;
    /** Treffer eines Klicks. */
    static final int NONE = 0, CONTENT = 1, MOVE = 2, MINIMIZE = 3, MAXIMIZE = 4, CLOSE = 5, RESIZE_X = 8, RESIZE_Y = 16;

    final OsApp app;
    int x, y, w, h;
    boolean minimized, maximized;

    DeskWindow(OsApp app, int x, int y, int w, int h) {
        this.app = app;
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
    }

    int minW() {
        return app.minW() + 2;
    }

    int minH() {
        return app.minH() + TITLE + 1;
    }

    /** In die Fläche einpassen und die App ausrichten. */
    void fit(int ax, int ay, int aw, int ah) {
        w = Math.min(aw, Math.max(minW(), w));
        h = Math.min(ah, Math.max(minH(), h));
        x = Math.max(ax, Math.min(ax + aw - w, x));
        y = Math.max(ay, Math.min(ay + ah - h, y));
        if (maximized) app.layout(ax, ay + TITLE, aw + 1, ah - TITLE + 1);
        else app.layout(x + 1, y + TITLE, w - 1, h - TITLE);
    }

    int hit(double mx, double my, int ax, int ay, int aw, int ah) {
        int wx = maximized ? ax : x, wy = maximized ? ay : y, ww = maximized ? aw : w, wh = maximized ? ah : h;
        if (mx < wx || my < wy || mx >= wx + ww || my >= wy + wh) return NONE;
        if (my < wy + TITLE) {
            int i = (int) ((wx + ww - 4 - mx) / 13);
            return mx >= wx + ww - 4 || i > 2 ? MOVE : i == 0 ? CLOSE : i == 1 ? MAXIMIZE : MINIMIZE;
        }
        if (maximized) return CONTENT;
        // rechts unten ist der Griff größer, damit man ihn leicht trifft
        boolean corner = mx >= x + w - 9 && my >= y + h - 9;
        int r = (corner || mx >= x + w - 3 ? RESIZE_X : 0) | (corner || my >= y + h - 3 ? RESIZE_Y : 0);
        return r == 0 ? CONTENT : r;
    }

    void render(GuiGraphicsExtractor g, Font font, boolean active, int hover, int mx, int my, int ax, int ay, int aw, int ah) {
        int wx = maximized ? ax : x, wy = maximized ? ay : y, ww = maximized ? aw : w, wh = maximized ? ah : h;
        if (!maximized) {
            for (int i = 4; i >= 1; i--) Theme.round(g, wx - i, wy - i + 2, ww + 2 * i, wh + 2 * i, 6, 0x18000000);
            Theme.card(g, wx, wy, ww, wh, 4, Theme.PANEL, active ? 0xFF46506C : Theme.BORDER);
        } else {
            g.fill(wx, wy, wx + ww, wy + wh, Theme.PANEL);
        }
        g.fill(wx + 1, wy + TITLE - 1, wx + ww - 1, wy + TITLE, Theme.BORDER);
        app.drawIcon(g, wx + 5, wy + 1, active ? app.color() : Theme.MUTED);
        g.text(font, app.title(), wx + 24, wy + 5, active ? Theme.TEXT : Theme.MUTED, false);
        int[] colors = {Theme.BAD, Theme.OK, Theme.WARN};
        for (int i = 0; i < 3; i++) {
            int bx = wx + ww - 13 - i * 13, c = active || hover == CLOSE - i ? colors[i] : Theme.BORDER;
            Theme.round(g, bx, wy + 5, 7, 7, 3, c);
            if (hover != CLOSE - i) continue;
            int d = 0xFF10131A;
            if (i == 0) for (int k = 0; k < 3; k++) {
                g.fill(bx + 2 + k, wy + 7 + k, bx + 3 + k, wy + 8 + k, d);
                g.fill(bx + 4 - k, wy + 7 + k, bx + 5 - k, wy + 8 + k, d);
            }
            if (i == 1) g.fill(bx + 2, wy + 7, bx + 5, wy + 10, d);
            if (i == 2) g.fill(bx + 2, wy + 8, bx + 5, wy + 9, d);
        }
        int bottom = wy + wh - (maximized ? 0 : 1);
        g.enableScissor(wx + (maximized ? 0 : 1), wy + TITLE, wx + ww - (maximized ? 0 : 1), bottom);
        app.render(g, mx, my);
        g.disableScissor();
        if (!maximized && active) for (int i = 0; i < 3; i++) g.fill(wx + ww - 4 - i * 2, bottom - 2, wx + ww - 3 - i * 2, bottom - 1, Theme.MUTED);
    }
}
