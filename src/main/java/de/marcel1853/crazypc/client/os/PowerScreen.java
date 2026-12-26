package de.marcel1853.crazypc.client.os;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.client.ClientComputer;
import de.marcel1853.crazypc.client.FlatButton;
import de.marcel1853.crazypc.client.Theme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Util;

/** Was CrazyOS zeigt, solange kein Desktop da ist: „Computer ist aus“ und den Startbildschirm beim Hochfahren. */
final class PowerScreen {
    private static final int LINES = 5;

    private final ClientComputer computer;
    /** Angezeigter Fortschritt, läuft dem gemeldeten weich hinterher. */
    private double shown;
    private long last;

    PowerScreen(ClientComputer computer) {
        this.computer = computer;
    }

    /** Startbildschirm über die ganze Fläche: Logo, Fortschritt und darunter, was gerade geprüft wird. */
    void boot(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h) {
        long now = Util.getMillis();
        if (computer.boot < shown || now - last > 500) shown = computer.boot;
        shown += (computer.boot - shown) * Math.min(1, (now - last) / 120.0);
        last = now;

        for (int i = 0; i < h; i += 2) g.fill(x, y + i, x + w, y + Math.min(h, i + 2), Theme.mix(Theme.SCREEN, Theme.PANEL_LIGHT, i / (double) h));
        int k = Math.max(1, h / 240);   // auf feinen Bildschirmen größer, immer in ganzen Schritten
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(k, k);
        content(g, font, w / k, h / k, now);
        g.pose().popMatrix();
    }

    private void content(GuiGraphicsExtractor g, Font font, int w, int h, long now) {
        int cx = w / 2, cy = h / 2 - 30;
        logo(g, cx, cy - 34, now);
        g.pose().pushMatrix();
        g.pose().translate(cx, cy);
        g.pose().scale(2, 2);
        g.centeredText(font, "CrazyOS", 0, 0, Theme.TEXT);
        g.pose().popMatrix();

        int bw = Math.min(200, w - 60);
        Theme.bar(g, cx - bw / 2, cy + 30, bw, 4, shown, Theme.ACCENT);
        g.centeredText(font, tr("CrazyOS wird geladen ...") + "  " + (int) Math.round(shown * 100) + " %", cx, cy + 42, Theme.MUTED);
        // Prüfmeldungen des BIOS, schon in der Sprache des Computers
        for (int i = 0; i < LINES; i++) g.centeredText(font, i == 1 ? "" : computer.terminal.getLine(i + 1).strip(), cx, h - 62 + i * 11, i == 0 ? Theme.TEXT : Theme.MUTED);
    }

    /** Prozessor mit Beinchen; ein Lichtpunkt läuft außen herum. */
    private static void logo(GuiGraphicsExtractor g, int cx, int cy, long now) {
        int step = (int) (now / 90 % 12);
        for (int i = 0; i < 12; i++) {
            int o = (i % 3 - 1) * 8 - 1, side = i / 3;   // im Uhrzeigersinn: oben, rechts, unten, links
            int px = side == 0 ? cx + o : side == 1 ? cx + 16 : side == 2 ? cx - o - 2 : cx - 20;
            int py = side == 0 ? cy - 20 : side == 1 ? cy + o : side == 2 ? cy + 16 : cy - o - 2;
            int behind = Math.floorMod(step - i, 12);
            int color = behind < 4 ? Theme.mix(Theme.ACCENT, Theme.BORDER, behind / 4.0) : Theme.BORDER;
            boolean upright = side % 2 == 0;
            g.fill(px, py, px + (upright ? 2 : 4), py + (upright ? 4 : 2), color);
        }
        Theme.card(g, cx - 15, cy - 15, 30, 30, 4, Theme.PANEL, Theme.ACCENT);
        Theme.round(g, cx - 7, cy - 7, 14, 14, 3, Theme.ACCENT);
        g.fill(cx - 3, cy - 3, cx - 1, cy + 3, Theme.PANEL);   // „>_“ wie im Terminal
        g.fill(cx + 1, cy + 1, cx + 4, cy + 3, Theme.PANEL);
    }

    void off(GuiGraphicsExtractor g, Font font, FlatButton turnOn, int cx, int cy, int mx, int my) {
        boolean crashed = computer.state == ClientComputer.CRASHED;
        // Ring mit Ein-Symbol
        int r = 16;
        for (int yy = -r; yy <= r; yy++) {
            for (int xx = -r; xx <= r; xx++) {
                double d = Math.sqrt(xx * xx + yy * yy);
                if (d <= r && d > r - 2.2 && !(yy < -4 && Math.abs(xx) < 5)) g.fill(cx + xx, cy - 30 + yy, cx + xx + 1, cy - 29 + yy, Theme.ACCENT);
            }
        }
        g.fill(cx - 1, cy - 30 - r + 1, cx + 1, cy - 30, Theme.ACCENT);
        g.centeredText(font, crashed ? tr("Der Computer ist abgestürzt") : tr("Der Computer ist aus"), cx, cy - 2, Theme.TEXT);
        g.centeredText(font, tr("Teile einbauen: Schleichen + Rechtsklick auf den Computer"), cx, cy + 10, Theme.MUTED);
        turnOn.at(cx - 40, cy + 26, 80, 18);
        turnOn.draw(g, font, mx, my);
    }
}
