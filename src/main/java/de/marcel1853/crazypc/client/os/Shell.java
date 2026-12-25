package de.marcel1853.crazypc.client.os;

import de.marcel1853.crazypc.client.ClientComputer;
import de.marcel1853.crazypc.client.Theme;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;
import de.marcel1853.crazypc.port.KeyEvent;

/**
 * Eine Oberfläche von CrazyOS (Klassisch, Schreibtisch, Startseite, Kommandozentrale): ordnet die Apps an, zeichnet
 * alles drumherum und verteilt die Eingaben. Dialoge, Meldungen und Dateianfragen bleiben im DesktopScreen.
 */
abstract class Shell {
    protected final DesktopScreen os;
    protected int x, y, w, h;

    protected Shell(DesktopScreen os) {
        this.os = os;
    }

    /** Verfügbare Fläche in Design-Pixeln; wird auch bei jeder Größenänderung aufgerufen. */
    void layout(int x, int y, int w, int h) {
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
    }

    /** App in den Vordergrund holen. */
    abstract void show(OsApp app);

    /** Diese App bekommt die Tastatur (null = keine). */
    abstract OsApp focused();

    abstract void render(GuiGraphicsExtractor g, int mx, int my);

    boolean mouseClicked(double mx, double my, int button, boolean doubleClick) {
        return false;
    }

    void mouseReleased(double mx, double my, int button) {
    }

    void mouseDragged(double mx, double my, int button) {
    }

    void mouseScrolled(double mx, double my, double amount) {
    }

    /** Tasten der Oberfläche selbst; true = verbraucht, die App bekommt sie nicht. */
    boolean keyPressed(KeyEvent e) {
        return false;
    }

    boolean charTyped(String s) {
        return false;
    }

    /** Wird gerade eine Geräteliste gezeigt? (Nur dann wird sie abgefragt.) */
    boolean showsDevices() {
        return false;
    }

    /** Der Bildschirm wird geschlossen oder die Oberfläche gewechselt. */
    void close() {
    }

    // ---------------- Zeichenhilfen ----------------

    /** Symbol einer App (14 × 14) in k-facher Größe. */
    protected static void icon(GuiGraphicsExtractor g, OsApp app, int ix, int iy, float k, int color) {
        g.pose().pushMatrix();
        g.pose().translate(ix, iy);
        g.pose().scale(k, k);
        app.drawIcon(g, 0, 0, color);
        g.pose().popMatrix();
    }

    /** Ein-/Ausschaltsymbol, 11 × 11. */
    protected static void powerIcon(GuiGraphicsExtractor g, int px, int py, int color) {
        ring(g, px + 5, py + 6, 5, 2, 1, color, color);
        g.fill(px + 3, py, px + 8, py + 4, Theme.PANEL_LIGHT);
        g.fill(px + 5, py, px + 6, py + 6, color);
    }

    /** Ring als Anzeige (v = 0..1, im Uhrzeigersinn ab oben); gleiche Farben einer Zeile werden zusammengefasst. */
    protected static void ring(GuiGraphicsExtractor g, int cx, int cy, int r, int width, double v, int color, int back) {
        for (int yy = -r; yy <= r; yy++) {
            int start = 0, run = 0;
            for (int xx = -r; xx <= r + 1; xx++) {
                double d = Math.sqrt(xx * xx + yy * yy);
                int c = 0;
                if (xx <= r && d <= r + 0.3 && d > r - width + 0.3) {
                    double turn = Math.atan2(xx, -yy) / (2 * Math.PI);
                    c = (turn < 0 ? turn + 1 : turn) < v ? color : back;
                }
                if (c == run) continue;
                if (run != 0) g.fill(cx + start, cy + yy, cx + xx, cy + yy + 1, run);
                run = c;
                start = xx;
            }
        }
    }

    protected String cut(String s, int width) {
        if (os.font().width(s) <= width) return s;
        return os.font().plainSubstrByWidth(s, Math.max(0, width - os.font().width("…"))) + "…";
    }

    /** Kleine Kennzahl-Pille, rechtsbündig bis right; liefert die neue rechte Kante für die nächste. */
    protected int chip(GuiGraphicsExtractor g, int right, int cy, String label, String value, int color) {
        int lw = label.isEmpty() ? 0 : os.font().width(label) + 3;
        int cw = lw + os.font().width(value) + 14, cx = right - cw;
        Theme.round(g, cx, cy, cw, 13, 6, Theme.PANEL_LIGHT);
        Theme.round(g, cx + 4, cy + 5, 3, 3, 1, color);
        if (lw > 0) g.text(os.font(), label, cx + 10, cy + 3, Theme.MUTED, false);
        g.text(os.font(), value, cx + 10 + lw, cy + 3, Theme.TEXT, false);
        return cx - 4;
    }

    /** Alle Messwerte als Pillen, rechtsbündig. */
    protected void chips(GuiGraphicsExtractor g, int right, int cy) {
        ClientComputer c = os.computer;
        if (c.energyEnabled) right = chip(g, right, cy, "FE", String.format(de.marcel1853.crazypc.Lang.locale(), "%.1f/t", c.energyUsage), energyColor());
        if (c.heatEnabled) right = chip(g, right, cy, "", String.format("%.0f °C", c.temperature), heatColor());
        right = chip(g, right, cy, "RAM", percent(c.ram), Theme.loadColor(c.ram));
        chip(g, right, cy, "CPU", percent(c.cpu), Theme.loadColor(c.cpu));
    }

    protected static String percent(double v) {
        return Math.round(v * 100) + "%";
    }

    protected int heatColor() {
        double t = os.computer.temperature;
        return t < 60 ? Theme.OK : t < 90 ? Theme.WARN : Theme.BAD;
    }

    protected int energyColor() {
        ClientComputer c = os.computer;
        return c.capacity > 0 && c.energy < c.capacity * 0.15 ? Theme.BAD : Theme.ACCENT;
    }

    protected double energyFill() {
        ClientComputer c = os.computer;
        return c.capacity == 0 ? 0 : c.energy / (double) c.capacity;
    }

    protected static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
