package de.marcel1853.crazypc.client.os;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.client.ClientComputer;
import de.marcel1853.crazypc.client.Theme;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;

/** Systemmonitor: Verlaufsdiagramme für CPU, RAM, Temperatur und Energie. */
final class SystemApp extends OsApp {
    private static final int SAMPLES = 60;

    private final double[][] history = new double[4][SAMPLES]; // jeweils 0..1
    private int head, count, ticks;

    SystemApp(DesktopScreen os) {
        super(os);
    }

    @Override
    public String title() {
        return tr("Systemmonitor");
    }

    @Override
    int color() {
        return 0xFFFF7A8A;
    }

    @Override
    int minW() {
        return 320;
    }

    @Override
    int minH() {
        return 190;
    }

    @Override
    public void drawIcon(GuiGraphicsExtractor g, int cx, int cy, int c) {
        int[] hs = {5, 9, 6, 12};
        for (int i = 0; i < 4; i++) g.fill(cx + 1 + i * 3, cy + 13 - hs[i], cx + 3 + i * 3, cy + 13, c);
    }

    @Override
    public void tick() {
        if (++ticks % 10 != 0) return; // alle 0,5 s ein Messpunkt
        ClientComputer c = os.computer;
        history[0][head] = c.cpu;
        history[1][head] = c.ram;
        history[2][head] = Math.max(0, Math.min(1, (c.temperature - 20) / 100.0));
        history[3][head] = c.capacity == 0 ? 0 : c.energy / (double) c.capacity;
        head = (head + 1) % SAMPLES;
        count = Math.min(SAMPLES, count + 1);
    }

    @Override
    public void render(GuiGraphicsExtractor g, int mx, int my) {
        ClientComputer c = os.computer;
        g.fill(x, y, x + w - 1, y + h - 1, CodeView.BG);
        g.text(font(), tr("Systemmonitor"), x + 12, y + 10, Theme.TEXT, false);
        g.text(font(), tr("Verlauf der letzten 30 Sekunden"), x + 12 + font().width(tr("Systemmonitor")) + 8, y + 10, Theme.MUTED, false);

        int pad = 10, gap = 8;
        int cw = (w - 1 - 2 * pad - gap) / 2, ch = (h - 34 - 2 * pad - gap) / 2;
        int top = y + 26;
        card(g, x + pad, top, cw, ch, 0, "CPU", pct(c.cpu), Theme.loadColor(c.cpu), Theme.ACCENT);
        card(g, x + pad + cw + gap, top, cw, ch, 1, tr("Arbeitsspeicher"), pct(c.ram), Theme.loadColor(c.ram), Theme.VIOLET);
        if (c.heatEnabled) {
            double t = c.temperature;
            int col = t < 60 ? Theme.OK : t < 90 ? Theme.WARN : Theme.BAD;
            card(g, x + pad, top + ch + gap, cw, ch, 2, tr("Temperatur"), String.format("%.0f °C", t), col, 0xFFFF8A5C);
        } else {
            info(g, x + pad, top + ch + gap, cw, ch, tr("Temperatur"), tr("Hitze ist in der Konfiguration aus"));
        }
        if (c.energyEnabled) {
            String v = String.format(de.marcel1853.crazypc.Lang.locale(), "%.1f FE/t", c.energyUsage);
            card(g, x + pad + cw + gap, top + ch + gap, cw, ch, 3, tr("Energie  ") + String.format(de.marcel1853.crazypc.Lang.locale(), "%,d / %,d FE", c.energy, c.capacity),
                    v, Theme.ACCENT, Theme.OK);
        } else {
            info(g, x + pad + cw + gap, top + ch + gap, cw, ch, tr("Energie"), tr("Energie ist in der Konfiguration aus"));
        }
    }

    /** Kleine Verlaufskurve (0 = CPU, 1 = RAM, 2 = Temperatur, 3 = Energie) für die Kommandozentrale. */
    void sparkline(GuiGraphicsExtractor g, int series, int gx, int gy, int gw, int gh, int color) {
        for (int i = 0; i <= 4; i++) g.fill(gx, gy + gh * i / 4, gx + gw, gy + gh * i / 4 + 1, Theme.PANEL_LIGHT);
        int prevX = -1, prevY = 0;
        for (int i = 0; i < count; i++) {
            double v = history[series][(head - count + i + SAMPLES) % SAMPLES];
            int px = gx + gw - 2 - (count - 1 - i) * (gw - 2) / (SAMPLES - 1), py = gy + gh - 1 - (int) Math.round(v * (gh - 2));
            if (prevX >= 0) line(g, prevX, prevY, px, py, color);
            prevX = px;
            prevY = py;
        }
    }

    private static String pct(double v) {
        return Math.round(v * 100) + " %";
    }

    private void card(GuiGraphicsExtractor g, int cx, int cy, int cw, int ch, int series, String label, String value, int valueColor, int lineColor) {
        Theme.card(g, cx, cy, cw, ch, 4, Theme.PANEL, Theme.BORDER);
        g.text(font(), label, cx + 8, cy + 7, Theme.MUTED, false);
        g.text(font(), value, cx + cw - 8 - font().width(value), cy + 7, valueColor, false);
        // Diagramm
        int gx = cx + 8, gy = cy + 20, gw = cw - 16, gh = ch - 28;
        for (int i = 1; i < 4; i++) g.fill(gx, gy + gh * i / 4, gx + gw, gy + gh * i / 4 + 1, 0xFF1C212B);
        if (count < 2) return;
        double[] d = history[series];
        int prevX = -1, prevY = 0;
        for (int i = 0; i < count; i++) {
            double v = d[(head - count + i + SAMPLES) % SAMPLES];
            int px = gx + gw - (count - 1 - i) * gw / (SAMPLES - 1);
            int py = gy + gh - (int) Math.round(Math.max(0, Math.min(1, v)) * gh);
            // Fläche unter der Kurve
            g.fill(px, py, px + Math.max(1, gw / (SAMPLES - 1)), gy + gh, Theme.alpha(lineColor, 0x26));
            if (prevX >= 0) line(g, prevX, prevY, px, py, lineColor);
            prevX = px;
            prevY = py;
        }
        Theme.round(g, prevX - 2, prevY - 2, 5, 5, 2, lineColor);
    }

    private void info(GuiGraphicsExtractor g, int cx, int cy, int cw, int ch, String label, String text) {
        Theme.card(g, cx, cy, cw, ch, 4, Theme.PANEL, Theme.BORDER);
        g.text(font(), label, cx + 8, cy + 7, Theme.MUTED, false);
        g.centeredText(font(), text, cx + cw / 2, cy + ch / 2, Theme.MUTED);
    }

    /** Linie aus kleinen Rechtecken (2 px dick). */
    private static void line(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int c) {
        int steps = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
        for (int i = 0; i <= steps; i++) {
            int px = x0 + (x1 - x0) * i / Math.max(1, steps), py = y0 + (y1 - y0) * i / Math.max(1, steps);
            g.fill(px, py, px + 2, py + 2, c);
        }
    }
}
