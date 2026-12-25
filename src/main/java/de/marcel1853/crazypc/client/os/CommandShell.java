package de.marcel1853.crazypc.client.os;

import static de.marcel1853.crazypc.Lang.tr;

import com.mojang.blaze3d.platform.InputConstants;
import de.marcel1853.crazypc.client.ClientComputer;
import de.marcel1853.crazypc.client.Theme;
import net.minecraft.client.gui.Font;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;
import de.marcel1853.crazypc.port.KeyEvent;

import java.util.ArrayList;
import java.util.List;

/** Oberfläche „Kommandozentrale“: feste Felder nebeneinander in einer Leuchtfarbe, Bereiche wie Karteikarten oben. */
final class CommandShell extends Shell {
    private static final int BAR = 14, GAP = 8, SIDE = 232;
    private static final String[] NAMES = {"ARBEIT", "DATEIEN", "BLUEPRINT", "SYSTEM", "MALEN", "WIKI", "EINSTELLUNGEN"};

    /** Ein Feld mit Rahmen; app = null bei reinen Anzeigen. */
    private record Pane(String title, OsApp app, int x, int y, int w, int h) {
    }

    private int area;
    private OsApp focus;
    private final List<Pane> panes = new ArrayList<>();
    private Pane drag;
    private final int[] tabX = new int[NAMES.length + 1];
    private int powerX, restartX, recentY;

    CommandShell(DesktopScreen os) {
        super(os);
        focus = os.terminal;
    }

    private OsApp[] apps(int a) {
        return switch (a) {
            case 0 -> new OsApp[]{os.terminal, os.editor};
            case 1 -> new OsApp[]{os.files};
            case 2 -> new OsApp[]{os.blueprint};
            case 3 -> new OsApp[]{os.system};
            case 4 -> new OsApp[]{os.paint};
            case 5 -> new OsApp[]{os.wiki};
            default -> new OsApp[]{os.settings};
        };
    }

    @Override
    void layout(int x, int y, int w, int h) {
        super.layout(x, y, w, h);
        arrange();
    }

    /** Felder des aktuellen Bereichs verteilen. */
    private void arrange() {
        panes.clear();
        int px = x + 6, py = y + BAR + 10, pw = w - 12, ph = h - 2 * BAR - 16;
        if (area != 0) {
            OsApp app = apps(area)[0];
            panes.add(new Pane(app.title().toUpperCase(), app, px, py, pw, ph));
        } else {
            boolean side = pw - SIDE - GAP >= 460;
            int left = side ? pw - SIDE - GAP : pw, termH = Math.min(ph - 110, 272), topH = ph - termH - GAP - 4;
            int extra = left - 452 - GAP, bottom = py + topH + GAP + 4;
            boolean beside = extra >= 130;
            panes.add(new Pane("EDITOR", os.editor, px, py, left, topH));
            panes.add(new Pane("TERMINAL", os.terminal, px, bottom, beside ? 452 : left, termH));
            if (beside) panes.add(new Pane("GERÄTE", null, px + 452 + GAP, bottom, extra, termH));
            if (side) {
                int sx = px + left + GAP, sysH = Math.min(topH, 190), rest = py + sysH + GAP + 4;
                panes.add(new Pane("SYSTEM", null, sx, py, SIDE, sysH));
                panes.add(new Pane(beside ? "ZULETZT" : "GERÄTE", null, sx, rest, SIDE, py + ph - rest));
            }
        }
        for (Pane p : panes) if (p.app != null) p.app.layout(p.x + 1, p.y + 7, p.w - 1, p.h - 7);
    }

    @Override
    void show(OsApp app) {
        for (int a = 0; a < NAMES.length; a++) {
            for (OsApp o : apps(a)) {
                if (o != app) continue;
                boolean changed = a != area;
                area = a;
                focus = app;
                if (changed) arrange();
                app.onShow();
                return;
            }
        }
    }

    @Override
    OsApp focused() {
        return focus;
    }

    @Override
    boolean showsDevices() {
        return area == 0;
    }

    // ---------------- Zeichnen ----------------

    @Override
    void render(GuiGraphicsExtractor g, int mx, int my) {
        g.fill(x, y, x + w, y + h, Theme.SCREEN);
        if (os.computer.state == ClientComputer.OFF) {
            os.drawPowerOff(g, x + w / 2, y + h / 2, mx, my);
            return;
        }
        for (Pane p : panes) {
            boolean on = p.app != null && p.app == focus;
            int c = on ? Theme.ACCENT : Theme.BORDER;
            g.fill(p.x, p.y, p.x + p.w, p.y + p.h, c);
            g.fill(p.x + 1, p.y + 1, p.x + p.w - 1, p.y + p.h - 1, Theme.PANEL);
            if (p.app != null) {
                g.enableScissor(p.x + 1, p.y + 7, p.x + p.w - 1, p.y + p.h - 1);
                p.app.render(g, mx, my);
                g.disableScissor();
            } else if (p.title.equals("SYSTEM")) drawSystem(g, p);
            else if (p.title.equals("GERÄTE")) drawDevices(g, p);
            else drawRecent(g, p, mx, my);
            int tw = os.font().width(tr(p.title)) + 8;
            g.fill(p.x + 8, p.y - 5, p.x + 8 + tw, p.y + 6, on ? Theme.ACCENT : Theme.SCREEN);
            g.text(os.font(), tr(p.title), p.x + 12, p.y - 3, on ? Theme.SCREEN : Theme.ACCENT, false);
        }
        drawHeader(g, mx, my);
        drawFooter(g);
    }

    private void drawHeader(GuiGraphicsExtractor g, int mx, int my) {
        Font f = os.font();
        g.fill(x, y, x + w, y + BAR, Theme.ACCENT);
        g.text(f, "CRAZYOS", x + 6, y + 3, Theme.SCREEN, false);
        int tx = x + 66;
        for (int i = 0; i < NAMES.length; i++) {
            String s = (i + 1) + " " + tr(NAMES[i]);
            int tw = f.width(s) + 12;
            tabX[i] = tx;
            boolean hover = in(mx, my, tx, y, tw, BAR);
            if (i == area) g.fill(tx, y, tx + tw, y + BAR, Theme.SCREEN);
            else if (hover) g.fill(tx, y, tx + tw, y + BAR, Theme.VIOLET);
            g.text(f, s, tx + 6, y + 3, i == area ? Theme.ACCENT : Theme.SCREEN, false);
            tx += tw + 2;
        }
        tabX[NAMES.length] = tx;
        powerX = x + w - f.width(tr("AUS")) - 10;
        restartX = powerX - f.width(tr("NEUSTART")) - 12;
        headButton(g, restartX, tr("NEUSTART"), mx, my);
        headButton(g, powerX, tr("AUS"), mx, my);
        String info = cut(os.computerName().toUpperCase(), 100) + tr("  |  TAG ") + os.day() + "  " + os.clock();
        int ix = restartX - f.width(info) - 12;
        if (ix > tx) g.text(f, info, ix, y + 3, Theme.SCREEN, false);
    }

    private void headButton(GuiGraphicsExtractor g, int bx, String s, int mx, int my) {
        int bw = os.font().width(s) + 8;
        boolean hover = in(mx, my, bx, y, bw, BAR);
        if (hover) g.fill(bx, y, bx + bw, y + BAR, Theme.SCREEN);
        g.text(os.font(), s, bx + 4, y + 3, hover ? Theme.ACCENT : Theme.SCREEN, false);
    }

    private void drawFooter(GuiGraphicsExtractor g) {
        int fy = y + h - BAR, tx = x + 6;
        g.fill(x, fy, x + w, y + h, Theme.PANEL_LIGHT);
        String[][] keys = {{"Alt+1–7", tr("Bereich wechseln")}, {tr("Klick"), tr("Feld wählen")}, {tr("Strg+S"), tr("Speichern")}, {"F5", tr("Starten")}, {tr("Strg+T"), tr("Abbrechen")}, {"Esc", tr("Schließen")}};
        for (String[] k : keys) {
            int need = os.font().width(k[0]) + os.font().width(k[1]) + 18;
            if (tx + need > x + w) break;
            g.text(os.font(), k[0], tx, fy + 3, Theme.ACCENT, false);
            g.text(os.font(), k[1], tx + os.font().width(k[0]) + 4, fy + 3, Theme.TEXT, false);
            tx += need;
        }
    }

    private void drawSystem(GuiGraphicsExtractor g, Pane p) {
        ClientComputer c = os.computer;
        int ry = p.y + 12;
        meter(g, p, ry, "CPU", c.cpu, percent(c.cpu));
        meter(g, p, ry + 14, "RAM", c.ram, percent(c.ram));
        meter(g, p, ry + 28, "TEMP", c.heatEnabled ? Math.max(0, Math.min(1, (c.temperature - 20) / 100)) : 0, c.heatEnabled ? String.format("%.0f °C", c.temperature) : "–");
        meter(g, p, ry + 42, tr("STROM"), c.energyEnabled ? energyFill() : 0, c.energyEnabled ? percent(energyFill()) : "–");
        int gy = ry + 62, gh = p.y + p.h - gy - 8;
        if (gh > 16) os.system.sparkline(g, 0, p.x + 8, gy, p.w - 16, gh, Theme.ACCENT);
    }

    private void meter(GuiGraphicsExtractor g, Pane p, int ry, String label, double v, String value) {
        g.text(os.font(), label, p.x + 8, ry, Theme.ACCENT, false);
        int n = (p.w - 100) / 4;
        for (int i = 0; i < n; i++) g.fill(p.x + 48 + i * 4, ry, p.x + 51 + i * 4, ry + 7, i < v * n ? Theme.ACCENT : Theme.PANEL_LIGHT);
        g.text(os.font(), value, p.x + p.w - 8 - os.font().width(value), ry, Theme.TEXT, false);
    }

    private void line(GuiGraphicsExtractor g, Pane p, int ry, String left, String right, boolean hover) {
        if (hover) g.fill(p.x + 4, ry - 3, p.x + p.w - 4, ry + 11, Theme.PANEL_LIGHT);
        int rw = os.font().width(right);
        g.text(os.font(), cut(left, p.w - rw - 24), p.x + 8, ry, Theme.TEXT, false);
        g.text(os.font(), right, p.x + p.w - 8 - rw, ry, Theme.ACCENT, false);
        g.fill(p.x + 8, ry + 11, p.x + p.w - 8, ry + 12, Theme.PANEL_LIGHT);
    }

    private void drawDevices(GuiGraphicsExtractor g, Pane p) {
        List<DeviceList.Device> l = os.devices.get();
        if (l.isEmpty()) g.text(os.font(), tr("Keine Geräte"), p.x + 8, p.y + 12, Theme.MUTED, false);
        for (int i = 0; i < Math.min(l.size(), (p.h - 14) / 15); i++) line(g, p, p.y + 12 + i * 15, l.get(i).name(), l.get(i).label(), false);
    }

    private void drawRecent(GuiGraphicsExtractor g, Pane p, int mx, int my) {
        List<Recent.Item> l = Recent.of(os.computer);
        recentY = p.y + 12;
        if (l.isEmpty()) g.text(os.font(), tr("Noch nichts geöffnet"), p.x + 8, recentY, Theme.MUTED, false);
        for (int i = 0; i < Math.min(l.size(), (p.h - 14) / 15); i++) {
            int ry = recentY + i * 15;
            line(g, p, ry, l.get(i).path(), l.get(i).ago(), in(mx, my, p.x + 4, ry - 3, p.w - 8, 15));
        }
    }

    // ---------------- Eingabe ----------------

    @Override
    boolean mouseClicked(double mx, double my, int button, boolean doubleClick) {
        drag = null;
        if (my < y + BAR) {
            if (mx >= powerX) os.confirm(tr("Computer ausschalten?"), tr("Laufende Programme werden beendet."), tr("Ausschalten"), os.power::run);
            else if (mx >= restartX) os.restart.run();
            else for (int i = 0; i < NAMES.length; i++) if (mx >= tabX[i] && mx < tabX[i + 1]) show(apps(i)[0]);
            return true;
        }
        for (Pane p : panes) {
            if (!in(mx, my, p.x, p.y, p.w, p.h)) continue;
            if (p.app != null) {
                if (focus != p.app) p.app.onShow();
                focus = p.app;
                drag = p;
                p.app.mouseClicked(mx, my, button, doubleClick);
            } else if (p.title.equals("ZULETZT")) {
                List<Recent.Item> l = Recent.of(os.computer);
                int i = (int) Math.floor((my - recentY + 3) / 15);
                if (i >= 0 && i < Math.min(l.size(), (p.h - 14) / 15)) os.openFile(l.get(i).path());
            }
            return true;
        }
        return true;
    }

    @Override
    void mouseReleased(double mx, double my, int button) {
        if (drag != null) drag.app.mouseReleased(mx, my, button);
        drag = null;
    }

    @Override
    void mouseDragged(double mx, double my, int button) {
        if (drag != null) drag.app.mouseDragged(mx, my, button);
    }

    @Override
    void mouseScrolled(double mx, double my, double amount) {
        for (Pane p : panes) if (p.app != null && in(mx, my, p.x, p.y, p.w, p.h)) p.app.mouseScrolled(mx, my, amount);
    }

    @Override
    boolean keyPressed(KeyEvent e) {
        int i = e.key() - InputConstants.KEY_1;
        if (!e.hasAltDown() || i < 0 || i >= NAMES.length) return false;
        show(apps(i)[0]);
        return true;
    }
}
