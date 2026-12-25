package de.marcel1853.crazypc.client.os;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.client.ClientComputer;
import de.marcel1853.crazypc.client.Theme;
import de.marcel1853.crazypc.config.OsSettings;
import net.minecraft.client.gui.Font;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Oberfläche „Schreibtisch“: Hintergrundbild, Dateien als Symbole, verschiebbare Fenster, Leiste mit Startmenü. */
final class DeskShell extends Shell {
    private static final int DOCK = 28, CELL_W = 90, CELL_H = 50, MENU_W = 150, MENU_ROW = 20;

    private record Place(String app, int x, int y, int w, int h, boolean minimized, boolean maximized) {
    }

    /** Fensteranordnung je Computer, solange man in der Welt ist. */
    private static final Map<String, List<Place>> SAVED = new HashMap<>();

    /** Von hinten nach vorn. */
    private final List<DeskWindow> windows = new ArrayList<>();
    private DeskWindow drag;
    private int dragMode;
    private double dragX, dragY;
    private boolean menu;
    private String selected;
    private int dockX, dockW;

    DeskShell(DesktopScreen os) {
        super(os);
        for (Place p : SAVED.getOrDefault(Recent.key(os.computer), List.of())) {
            for (OsApp app : os.apps) {
                if (!app.title().equals(p.app)) continue;
                DeskWindow win = new DeskWindow(app, p.x, p.y, p.w, p.h);
                win.minimized = p.minimized;
                win.maximized = p.maximized;
                windows.add(win);
            }
        }
    }

    @Override
    void close() {
        SAVED.put(Recent.key(os.computer), windows.stream().map(w -> new Place(w.app.title(), w.x, w.y, w.w, w.h, w.minimized, w.maximized)).toList());
    }

    static void forget() {
        SAVED.clear();
    }

    private int areaH() {
        return h - DOCK - 8;
    }

    @Override
    void layout(int x, int y, int w, int h) {
        boolean first = this.w == 0;
        super.layout(x, y, w, h);
        for (DeskWindow win : windows) win.fit(x, y, w, areaH());
        if (first && windows.isEmpty()) show(os.terminal);
        else if (first) for (DeskWindow win : windows) win.app.onShow();
    }

    @Override
    void show(OsApp app) {
        DeskWindow win = find(app);
        if (win == null) {
            // neue Fenster versetzt öffnen, damit man die anderen noch sieht
            int n = windows.size(), ww = Math.max(app.minW() + 2, Math.min(w * 11 / 20, 620)), wh = Math.max(app.minH() + 18, areaH() * 3 / 5);
            win = new DeskWindow(app, x + (w - ww) / 2 - 40 + n * 26, y + 18 + n * 22, ww, wh);
            app.onShow();
        }
        win.minimized = false;
        win.fit(x, y, w, areaH());
        windows.remove(win);
        windows.add(win);
        menu = false;
    }

    private DeskWindow find(OsApp app) {
        for (DeskWindow win : windows) if (win.app == app) return win;
        return null;
    }

    private DeskWindow top() {
        for (int i = windows.size() - 1; i >= 0; i--) if (!windows.get(i).minimized) return windows.get(i);
        return null;
    }

    private DeskWindow at(double mx, double my) {
        for (int i = windows.size() - 1; i >= 0; i--) {
            DeskWindow win = windows.get(i);
            if (!win.minimized && win.hit(mx, my, x, y, w, areaH()) != DeskWindow.NONE) return win;
        }
        return null;
    }

    @Override
    OsApp focused() {
        DeskWindow t = top();
        return t == null ? null : t.app;
    }

    // ---------------- Zeichnen ----------------

    @Override
    void render(GuiGraphicsExtractor g, int mx, int my) {
        g.blit(Wallpapers.get(OsSettings.wallpaper()), x, y, x + w, y + h, 0, 1, 0, 1);
        if (os.computer.state == ClientComputer.OFF) {
            g.fill(x, y, x + w, y + h, 0xB0080A10);
            os.drawPowerOff(g, x + w / 2, y + h / 2, mx, my);
            return;
        }
        boolean overUi = overDock(mx, my) || menu && overMenu(mx, my);
        DeskWindow over = overUi ? null : at(mx, my), top = top();
        drawFiles(g, mx, my, over == null && !overUi);
        for (DeskWindow win : windows) {
            if (win.minimized) continue;
            g.nextStratum();
            // Maus nur an das Fenster geben, über dem sie wirklich ist
            boolean mouse = win == drag || drag == null && win == over;
            win.render(g, os.font(), win == top, win == over ? win.hit(mx, my, x, y, w, areaH()) : 0, mouse ? mx : -1000, mouse ? my : -1000, x, y, w, areaH());
        }
        g.nextStratum();
        drawDock(g, mx, my, top);
        if (menu) drawMenu(g, mx, my);
    }

    /** Eigene Dateien und Ordner des Computers als Symbole links. */
    private List<FsCache.Entry> files() {
        List<FsCache.Entry> all = os.cache.get("");
        if (all == null) return List.of();
        int max = Math.max(1, (areaH() - 10) / CELL_H) * 2;
        return all.stream().filter(e -> !e.readOnly()).limit(max).toList();
    }

    private int[] cell(int i) {
        int rows = Math.max(1, (areaH() - 10) / CELL_H);
        return new int[]{x + 8 + i / rows * CELL_W, y + 10 + i % rows * CELL_H};
    }

    private void drawFiles(GuiGraphicsExtractor g, int mx, int my, boolean hoverable) {
        List<FsCache.Entry> files = files();
        for (int i = 0; i < files.size(); i++) {
            FsCache.Entry e = files.get(i);
            int[] c = cell(i);
            boolean hover = hoverable && in(mx, my, c[0], c[1], CELL_W - 4, CELL_H - 4), sel = e.path().equals(selected);
            if (sel || hover) Theme.round(g, c[0], c[1], CELL_W - 4, CELL_H - 4, 4, sel ? 0x553DA9FC : 0x30FFFFFF);
            g.pose().pushMatrix();
            g.pose().translate(c[0] + (CELL_W - 4) / 2f, c[1] + 4);
            g.pose().scale(2.5f, 2.5f);
            if (e.dir()) Icons.folder(g, -5, 1, Icons.FOLDER);
            else Icons.file(g, -4, 0, Icons.fileColor(e.name()));
            g.pose().popMatrix();
            String name = cut(e.name(), CELL_W - 8);
            int tx = c[0] + (CELL_W - 4 - os.font().width(name)) / 2;
            g.text(os.font(), name, tx + 1, c[1] + 35, 0x90000000, false);
            g.text(os.font(), name, tx, c[1] + 34, 0xFFFFFFFF, false);
        }
    }

    private void drawDock(GuiGraphicsExtractor g, int mx, int my, DeskWindow top) {
        Font f = os.font();
        ClientComputer c = os.computer;
        String cpu = "CPU " + percent(c.cpu), heat = c.heatEnabled ? String.format("%.0f °C", c.temperature) : "", clock = os.clock();
        int info = f.width(cpu) + 12 + (heat.isEmpty() ? 0 : f.width(heat) + 12) + f.width(clock);
        dockW = 38 + os.apps.size() * 27 + 10 + info + 12;
        dockX = x + (w - dockW) / 2;
        int dy = dockY();
        Theme.round(g, dockX, dy, dockW, DOCK, 7, 0xE010131D);
        boolean hs = in(mx, my, dockX + 5, dy + 4, 24, 20);
        Theme.round(g, dockX + 5, dy + 4, 24, 20, 4, menu ? Theme.ACCENT_DARK : hs ? Theme.mix(Theme.ACCENT, 0xFFFFFFFF, 0.2) : Theme.ACCENT);
        for (int i = 0; i < 4; i++) g.fill(dockX + 12 + i % 2 * 6, dy + 9 + i / 2 * 6, dockX + 16 + i % 2 * 6, dy + 13 + i / 2 * 6, 0xFFFFFFFF);
        String tip = hs && !menu ? tr("Startmenü") : null;
        int tipX = dockX + 17;
        for (int i = 0; i < os.apps.size(); i++) {
            OsApp app = os.apps.get(i);
            int ix = dockX + 36 + i * 27;
            DeskWindow win = find(app);
            boolean hover = in(mx, my, ix, dy + 4, 24, 20), front = win != null && win == top;
            if (front || hover) Theme.round(g, ix, dy + 4, 24, 20, 4, front ? 0xFF2A3350 : 0xFF1E2538);
            app.drawIcon(g, ix + 5, dy + 6, app.color());
            if (win != null) g.fill(ix + (front ? 6 : 9), dy + 25, ix + (front ? 18 : 15), dy + 27, front ? Theme.ACCENT : Theme.MUTED);
            if (hover) {
                tip = app.title();
                tipX = ix + 12;
            }
        }
        if (tip != null && !menu) {   // über der Leiste, damit die Nachbarsymbole frei bleiben
            int tw = f.width(tip) + 12;
            Theme.round(g, tipX - tw / 2, dy - 18, tw, 14, 4, 0xF0141824);
            g.text(f, tip, tipX - tw / 2 + 6, dy - 15, Theme.TEXT, false);
        }
        int tx = dockX + 38 + os.apps.size() * 27;
        g.fill(tx, dy + 6, tx + 1, dy + DOCK - 6, 0xFF39415A);
        tx += 10;
        g.text(f, cpu, tx, dy + 10, Theme.MUTED, false);
        tx += f.width(cpu) + 12;
        if (!heat.isEmpty()) {
            g.text(f, heat, tx, dy + 10, c.temperature < 60 ? Theme.MUTED : heatColor(), false);
            tx += f.width(heat) + 12;
        }
        g.text(f, clock, tx, dy + 10, Theme.TEXT, false);
    }

    private int dockY() {
        return y + h - DOCK - 4;
    }

    private boolean overDock(double mx, double my) {
        return in(mx, my, dockX, dockY(), dockW, DOCK);
    }

    // ---------------- Startmenü ----------------

    private int menuH() {
        return 26 + os.apps.size() * MENU_ROW + 28;
    }

    private int menuY() {
        return dockY() - menuH() - 5;
    }

    private boolean overMenu(double mx, double my) {
        return in(mx, my, dockX, menuY(), MENU_W, menuH());
    }

    private void drawMenu(GuiGraphicsExtractor g, int mx, int my) {
        int mxs = dockX, mys = menuY(), mh = menuH();
        Theme.card(g, mxs, mys, MENU_W, mh, 6, 0xF8141824, Theme.BORDER);
        g.text(os.font(), cut(os.computerName(), MENU_W - 34), mxs + 10, mys + 9, Theme.TEXT, false);
        Theme.dot(g, mxs + MENU_W - 13, mys + 12, os.stateColor());
        for (int i = 0; i < os.apps.size(); i++) {
            OsApp app = os.apps.get(i);
            int ry = mys + 26 + i * MENU_ROW;
            if (in(mx, my, mxs + 4, ry, MENU_W - 8, MENU_ROW)) Theme.round(g, mxs + 4, ry, MENU_W - 8, MENU_ROW, 4, 0xFF263050);
            app.drawIcon(g, mxs + 10, ry + 3, app.color());
            g.text(os.font(), app.title(), mxs + 32, ry + 6, Theme.TEXT, false);
        }
        g.fill(mxs + 8, mys + mh - 27, mxs + MENU_W - 8, mys + mh - 26, Theme.BORDER);
        os.power.visible = os.computer.isRunning();
        os.restart.visible = true;
        os.restart.at(mxs + 8, mys + mh - 21, 76, 15);
        os.power.at(mxs + 90, mys + mh - 21, 52, 15);
        os.restart.draw(g, os.font(), mx, my);
        os.power.draw(g, os.font(), mx, my);
    }

    // ---------------- Maus ----------------

    @Override
    boolean mouseClicked(double mx, double my, int button, boolean doubleClick) {
        if (menu && overMenu(mx, my)) {
            if (os.restart.click(mx, my) || os.power.click(mx, my)) {
                menu = false;
                return true;
            }
            int i = (int) Math.floor((my - menuY() - 26) / MENU_ROW);
            if (i >= 0 && i < os.apps.size()) show(os.apps.get(i));
            return true;
        }
        if (overDock(mx, my)) {
            clickDock(mx);
            return true;
        }
        menu = false;
        DeskWindow win = at(mx, my);
        if (win == null) return clickFiles(mx, my, doubleClick);
        selected = null;
        windows.remove(win);
        windows.add(win);
        int hit = win.hit(mx, my, x, y, w, areaH());
        switch (hit) {
            case DeskWindow.CLOSE -> windows.remove(win);   // die App behält ihren Inhalt
            case DeskWindow.MINIMIZE -> win.minimized = true;
            case DeskWindow.MAXIMIZE -> toggle(win);
            case DeskWindow.MOVE -> {
                if (doubleClick) toggle(win);
                else if (!win.maximized) startDrag(win, hit, mx - win.x, my - win.y);
            }
            case DeskWindow.CONTENT -> {
                startDrag(win, hit, 0, 0);
                win.app.mouseClicked(mx, my, button, doubleClick);
            }
            default -> startDrag(win, hit, win.x + win.w - mx, win.y + win.h - my);
        }
        return true;
    }

    private void toggle(DeskWindow win) {
        win.maximized = !win.maximized;
        win.fit(x, y, w, areaH());
    }

    private void startDrag(DeskWindow win, int mode, double dx, double dy) {
        drag = win;
        dragMode = mode;
        dragX = dx;
        dragY = dy;
    }

    private void clickDock(double mx) {
        if (mx < dockX + 33) {
            menu = !menu;
            return;
        }
        menu = false;
        int i = (int) ((mx - dockX - 36) / 27);
        if (mx < dockX + 36 || i >= os.apps.size()) return;
        DeskWindow win = find(os.apps.get(i));
        if (win != null && win == top()) win.minimized = true;   // Klick auf das vorderste Fenster legt es ab
        else show(os.apps.get(i));
    }

    private boolean clickFiles(double mx, double my, boolean doubleClick) {
        List<FsCache.Entry> files = files();
        String before = selected;
        selected = null;
        for (int i = 0; i < files.size(); i++) {
            int[] c = cell(i);
            if (!in(mx, my, c[0], c[1], CELL_W - 4, CELL_H - 4)) continue;
            FsCache.Entry e = files.get(i);
            selected = e.path();
            if (doubleClick && e.path().equals(before)) {
                selected = null;
                if (e.dir()) {
                    show(os.files);
                    os.files.navigate(e.path());
                } else os.openFile(e.path());
            }
        }
        return true;
    }

    @Override
    void mouseDragged(double mx, double my, int button) {
        if (drag == null) return;
        if (dragMode == DeskWindow.CONTENT) {
            drag.app.mouseDragged(mx, my, button);
            return;
        }
        if (dragMode == DeskWindow.MOVE) {
            drag.x = (int) (mx - dragX);
            drag.y = (int) (my - dragY);
        } else {
            // Größe ändern, die linke obere Ecke bleibt stehen
            if ((dragMode & DeskWindow.RESIZE_X) != 0) drag.w = Math.min((int) (mx + dragX) - drag.x, x + w - drag.x);
            if ((dragMode & DeskWindow.RESIZE_Y) != 0) drag.h = Math.min((int) (my + dragY) - drag.y, y + areaH() - drag.y);
        }
        drag.fit(x, y, w, areaH());
    }

    @Override
    void mouseReleased(double mx, double my, int button) {
        DeskWindow win = drag;
        drag = null;
        if (win != null && dragMode == DeskWindow.CONTENT) win.app.mouseReleased(mx, my, button);
    }

    @Override
    void mouseScrolled(double mx, double my, double amount) {
        DeskWindow win = at(mx, my);
        if (win != null && !overDock(mx, my)) win.app.mouseScrolled(mx, my, amount);
    }
}
