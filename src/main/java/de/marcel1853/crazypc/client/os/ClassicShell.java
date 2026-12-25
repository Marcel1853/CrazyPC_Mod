package de.marcel1853.crazypc.client.os;

import de.marcel1853.crazypc.client.ClientComputer;
import de.marcel1853.crazypc.client.FlatButton;
import de.marcel1853.crazypc.client.Theme;
import net.minecraft.client.gui.Font;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;

/** Die erste Oberfläche: Leiste oben, schmale App-Leiste links, eine App füllt den Rest. */
final class ClassicShell extends Shell {
    private static final int BAR = 20, RAIL = 30;
    private OsApp active;

    ClassicShell(DesktopScreen os) {
        super(os);
        active = os.terminal;
    }

    @Override
    void layout(int x, int y, int w, int h) {
        super.layout(x, y, w, h);
        for (OsApp app : os.apps) app.layout(x + RAIL, y + BAR, w - RAIL, h - BAR);
    }

    @Override
    void show(OsApp app) {
        if (active == app) return;
        active = app;
        app.onShow();
    }

    @Override
    OsApp focused() {
        return active;
    }

    @Override
    void render(GuiGraphicsExtractor g, int mx, int my) {
        Theme.window(g, x, y, w, h);
        drawBar(g, mx, my);
        drawRail(g, mx, my);
        if (os.computer.state == ClientComputer.OFF) os.drawPowerOff(g, x + RAIL + (w - RAIL) / 2, y + BAR + (h - BAR) / 2, mx, my);
        else active.render(g, mx, my);
    }

    private void drawBar(GuiGraphicsExtractor g, int mx, int my) {
        Font font = os.font();
        // Logo: kleine Raute im Farbverlauf
        for (int i = 0; i < 4; i++) g.fill(x + 12 - i, y + 7 + i, x + 13 + i, y + 8 + i, Theme.mix(Theme.ACCENT, Theme.VIOLET, i / 4.0));
        for (int i = 0; i < 3; i++) g.fill(x + 10 + i, y + 11 + i, x + 15 - i, y + 12 + i, Theme.VIOLET);
        g.text(font, "CrazyOS", x + 20, y + 6, Theme.TEXT, false);
        int nx = x + 22 + font.width("CrazyOS");
        String name = cut(os.computerName(), 90);
        g.text(font, name, nx + 4, y + 6, Theme.MUTED, false);
        Theme.dot(g, nx + 10 + font.width(name), y + 10, os.stateColor());

        int right = x + w - 8;
        boolean on = os.computer.state != ClientComputer.OFF;
        os.power.visible = os.computer.isRunning();
        os.restart.visible = on;
        for (FlatButton b : new FlatButton[]{os.power, os.restart}) {
            if (!b.visible) continue;
            int bw = FlatButton.widthFor(font, b.label);
            right -= bw;
            b.at(right, y + 4, bw, 13);
            b.draw(g, font, mx, my);
            right -= 4;
        }
        if (on) chips(g, right - 4, y + 4);
    }

    private void drawRail(GuiGraphicsExtractor g, int mx, int my) {
        g.fill(x + 1, y + BAR, x + RAIL, y + h - 1, Theme.PANEL);
        g.fill(x + RAIL - 1, y + BAR, x + RAIL, y + h - 1, Theme.BORDER);
        g.fill(x + 1, y + BAR - 1, x + w - 1, y + BAR, Theme.BORDER);
        boolean enabled = os.computer.state != ClientComputer.OFF;
        for (int i = 0; i < os.apps.size(); i++) {
            OsApp app = os.apps.get(i);
            int bx = x + 5, by = y + BAR + 6 + i * 24;
            boolean hover = enabled && in(mx, my, bx, by, 20, 20), sel = app == active && enabled;
            if (sel) {
                Theme.round(g, bx, by, 20, 20, 4, Theme.alpha(Theme.ACCENT, 0x30));
                g.fill(x + 1, by + 4, x + 3, by + 16, Theme.ACCENT);
            } else if (hover) {
                Theme.round(g, bx, by, 20, 20, 4, Theme.PANEL_LIGHT);
            }
            app.drawIcon(g, bx + 3, by + 3, !enabled ? Theme.alpha(Theme.MUTED, 0x66) : sel ? Theme.ACCENT : hover ? Theme.TEXT : Theme.MUTED);
            if (hover) os.tooltip(app.title(), mx, my);
        }
    }

    @Override
    boolean mouseClicked(double mx, double my, int button, boolean doubleClick) {
        if (os.restart.click(mx, my) || os.power.click(mx, my)) return true;
        if (os.computer.state == ClientComputer.OFF) return false;
        for (int i = 0; i < os.apps.size(); i++) {
            if (in(mx, my, x + 5, y + BAR + 6 + i * 24, 20, 20)) {
                show(os.apps.get(i));
                return true;
            }
        }
        return active.mouseClicked(mx, my, button, doubleClick);
    }

    @Override
    void mouseReleased(double mx, double my, int button) {
        active.mouseReleased(mx, my, button);
    }

    @Override
    void mouseDragged(double mx, double my, int button) {
        active.mouseDragged(mx, my, button);
    }

    @Override
    void mouseScrolled(double mx, double my, double amount) {
        active.mouseScrolled(mx, my, amount);
    }
}
