package de.marcel1853.crazypc.client.os;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.client.Theme;
import de.marcel1853.crazypc.computer.Interfaces;
import de.marcel1853.crazypc.config.OsSettings;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;

/** Einstellungen: Oberfläche, Hintergrundbild und Leuchtfarbe. Gilt nur für den eigenen Spieler. */
final class SettingsApp extends OsApp {
    private static final int GAP = 8, PAD = 12, SWATCH_H = 30;

    SettingsApp(DesktopScreen os) {
        super(os);
    }

    @Override
    public String title() {
        return tr("Einstellungen");
    }

    @Override
    int minW() {
        return 380;
    }

    @Override
    int minH() {
        return 236;
    }

    @Override
    public void drawIcon(GuiGraphicsExtractor g, int cx, int cy, int c) {
        // drei Schieberegler
        int[] knob = {8, 3, 6};
        for (int i = 0; i < 3; i++) {
            g.fill(cx + 1, cy + 3 + i * 4, cx + 13, cy + 4 + i * 4, Theme.alpha(c, 0x99));
            g.fill(cx + knob[i], cy + 2 + i * 4, cx + knob[i] + 3, cy + 5 + i * 4, c);
        }
    }

    private int cellW() {
        return (w - 1 - 2 * PAD - 3 * GAP) / 4;
    }

    private int previewH() {
        return Math.max(30, Math.min(cellW() * 9 / 16, h - 186));
    }

    private int cellX(int i) {
        return x + PAD + i * (cellW() + GAP);
    }

    /** Oberkante der Reihe: 0 = Oberfläche, 1 = Hintergrundbild, 2 = Farbe. */
    private int rowY(int row) {
        return y + 38 + (row == 0 ? 0 : previewH() + 36 + (row - 1) * (SWATCH_H + 32));
    }

    @Override
    public void render(GuiGraphicsExtractor g, int mx, int my) {
        g.fill(x, y, x + w - 1, y + h - 1, CodeView.BG);
        g.text(font(), tr("Oberfläche"), x + PAD, y + 12, Theme.TEXT, false);
        g.text(font(), tr("gilt nur für dich, soweit installiert"), x + PAD + font().width(tr("Oberfläche")) + 8, y + 12, Theme.MUTED, false);
        int cw = cellW(), ph = previewH();
        OsSettings.Style[] styles = OsSettings.Style.values();
        for (int i = 0; i < styles.length; i++) {
            int cx = cellX(i), cy = rowY(0) - 10;
            boolean there = Interfaces.has(os.computer.interfaces, styles[i]), hover = in(mx, my, cx, cy, cw, ph + 14);
            frame(g, cx, cy, cw, ph, styles[i] == os.style(), hover);
            preview(g, styles[i], cx, cy, cw, ph);
            if (!there) lock(g, cx, cy, cw, ph);
            label(g, tr(styles[i].title), cx, cy + ph + 5, cw, styles[i] == os.style());
            if (!there && hover) os.tooltip(tr("Nicht installiert: Klicke den Computer mit dem Oberflächen-Stick an."), mx, my);
        }
        g.text(font(), tr("Hintergrundbild vom Schreibtisch"), x + PAD, rowY(1) - 14, Theme.TEXT, false);
        OsSettings.Wallpaper[] walls = OsSettings.Wallpaper.values();
        // Ausschnitt mit den Hügeln, unverzerrt
        float part = Math.min(1, SWATCH_H * 16f / (cw * 9f)), bottom = Math.min(1, 0.7f + part / 2);
        for (int i = 0; i < walls.length; i++) {
            int cx = cellX(i), cy = rowY(1);
            frame(g, cx, cy, cw, SWATCH_H, walls[i] == OsSettings.wallpaper(), in(mx, my, cx, cy, cw, SWATCH_H));
            g.blit(Wallpapers.get(walls[i]), cx, cy, cx + cw, cy + SWATCH_H, 0, 1, bottom - part, bottom);
            label(g, tr(walls[i].title), cx, cy + SWATCH_H + 4, cw, walls[i] == OsSettings.wallpaper());
        }
        g.text(font(), tr("Farbe der Kommandozentrale"), x + PAD, rowY(2) - 12, Theme.TEXT, false);
        OsSettings.Glow[] glows = OsSettings.Glow.values();
        for (int i = 0; i < glows.length; i++) {
            int cx = cellX(i), cy = rowY(2) + 2;
            frame(g, cx, cy, cw, 14, glows[i] == OsSettings.glow(), in(mx, my, cx, cy, cw, 14));
            g.fill(cx, cy, cx + cw, cy + 14, glows[i].color);
            g.text(font(), tr(glows[i].title), cx + (cw - font().width(tr(glows[i].title))) / 2, cy + 3, 0xFF14100A, false);
        }
    }

    private void label(GuiGraphicsExtractor g, String s, int cx, int cy, int cw, boolean on) {
        if (font().width(s) > cw) s = font().plainSubstrByWidth(s, cw - 6) + "…";
        g.text(font(), s, cx + (cw - font().width(s)) / 2, cy, on ? Theme.ACCENT : Theme.MUTED, false);
    }

    private static void frame(GuiGraphicsExtractor g, int cx, int cy, int cw, int ch, boolean on, boolean hover) {
        if (on || hover) g.fill(cx - 2, cy - 2, cx + cw + 2, cy + ch + 2, on ? Theme.ACCENT : Theme.MUTED);
        g.fill(cx - 1, cy - 1, cx + cw + 1, cy + ch + 1, CodeView.BG);
    }

    /** Fehlende Oberfläche: abgedunkelt mit Vorhängeschloss. */
    private static void lock(GuiGraphicsExtractor g, int cx, int cy, int cw, int ch) {
        g.fill(cx, cy, cx + cw, cy + ch, 0xB0101318);
        int x = cx + cw / 2 - 5, y = cy + ch / 2 - 1;
        g.fill(x + 2, y - 6, x + 8, y - 5, 0xFFD5DBE6);
        g.fill(x + 1, y - 5, x + 2, y, 0xFFD5DBE6);
        g.fill(x + 8, y - 5, x + 9, y, 0xFFD5DBE6);
        g.fill(x, y, x + 10, y + 7, 0xFFD5DBE6);
        g.fill(x + 4, y + 2, x + 6, y + 5, 0xFF101318);
    }

    /** Kleines Abbild einer Oberfläche. */
    private static void preview(GuiGraphicsExtractor g, OsSettings.Style s, int cx, int cy, int cw, int ch) {
        switch (s) {
            case SCHREIBTISCH -> {
                g.blit(Wallpapers.get(OsSettings.wallpaper()), cx, cy, cx + cw, cy + ch, 0, 1, 0, 1);
                part(g, cx, cy, cw, ch, 20, 14, 45, 50, 0xFF232A3C);
                part(g, cx, cy, cw, ch, 40, 30, 48, 48, 0xFF171B27);
                part(g, cx, cy, cw, ch, 40, 30, 48, 7, 0xFF3A4360);
                part(g, cx, cy, cw, ch, 25, 87, 50, 9, 0xFF10131D);
                for (int i = 0; i < 3; i++) part(g, cx, cy, cw, ch, 4, 8 + i * 18, 7, 10, 0xFFE8B75A);
            }
            case STARTSEITE -> {
                g.fill(cx, cy, cx + cw, cy + ch, 0xFF101318);
                int[] c = {0xFF9C8043, 0xFF45906F, 0xFF3A62AE, 0xFF6B54AC, 0xFFAA5561, 0xFF3F859C};
                for (int i = 0; i < 6; i++) part(g, cx, cy, cw, ch, 5 + i % 2 * 21, 20 + i / 2 * 26, 19, 23, c[i]);
                part(g, cx, cy, cw, ch, 5, 7, 30, 6, 0xFFE6EAF2);
                part(g, cx, cy, cw, ch, 50, 20, 45, 23, 0xFF2A303C);
                part(g, cx, cy, cw, ch, 50, 46, 21, 49, 0xFF2A303C);
                part(g, cx, cy, cw, ch, 74, 46, 21, 49, 0xFF2A303C);
            }
            case KOMMANDOZENTRALE -> {
                int f = OsSettings.glow().color, dark = Theme.mix(0xFF000000, f, 0.4), bg = Theme.mix(0xFF000000, f, 0.06);
                g.fill(cx, cy, cx + cw, cy + ch, bg);
                part(g, cx, cy, cw, ch, 0, 0, 100, 8, f);
                int[][] boxes = {{4, 14, 62, 38}, {4, 57, 62, 36}, {70, 14, 26, 38}, {70, 57, 26, 36}};
                for (int i = 0; i < 4; i++) {
                    int[] b = boxes[i];
                    part(g, cx, cy, cw, ch, b[0], b[1], b[2], b[3], i == 0 ? f : dark);
                    int x0 = cx + cw * b[0] / 100, y0 = cy + ch * b[1] / 100, x1 = cx + cw * (b[0] + b[2]) / 100, y1 = cy + ch * (b[1] + b[3]) / 100;
                    g.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, bg);
                }
            }
            case KLASSISCH -> {
                g.fill(cx, cy, cx + cw, cy + ch, 0xFF0E1117);
                part(g, cx, cy, cw, ch, 0, 0, 100, 2, 0xFF3DA9FC);
                part(g, cx, cy, cw, ch, 0, 13, 9, 87, 0xFF1C212C);
                for (int i = 0; i < 5; i++) part(g, cx, cy, cw, ch, 2, 18 + i * 14, 5, 8, i == 2 ? 0xFF3DA9FC : 0xFF5A6478);
                for (int i = 0; i < 4; i++) part(g, cx, cy, cw, ch, 14, 24 + i * 13, 30 + i * 13 % 25, 4, 0xFF5A6478);
            }
        }
    }

    /** Rechteck in Prozent der Vorschau. */
    private static void part(GuiGraphicsExtractor g, int cx, int cy, int cw, int ch, int px, int py, int pw, int ph, int color) {
        g.fill(cx + cw * px / 100, cy + ch * py / 100, cx + cw * (px + pw) / 100, cy + ch * (py + ph) / 100, color);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button, boolean doubleClick) {
        for (int i = 0; i < 4; i++) {
            if (in(mx, my, cellX(i), rowY(0) - 10, cellW(), previewH() + 14)) {
                if (os.style() == OsSettings.Style.values()[i] || !Interfaces.has(os.computer.interfaces, OsSettings.Style.values()[i])) return true;
                OsSettings.style(OsSettings.Style.values()[i]);
                os.restyle();
                return true;
            }
            if (in(mx, my, cellX(i), rowY(1), cellW(), SWATCH_H)) OsSettings.wallpaper(OsSettings.Wallpaper.values()[i]);
            if (in(mx, my, cellX(i), rowY(2) + 2, cellW(), 14)) OsSettings.glow(OsSettings.Glow.values()[i]);
        }
        return true;
    }
}
