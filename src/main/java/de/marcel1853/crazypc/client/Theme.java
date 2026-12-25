package de.marcel1853.crazypc.client;

import net.minecraft.client.gui.Font;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;

/**
 * Modernes, dunkles Flat-Design: Farben und kleine Zeichenhilfen für alle Oberflächen von CrazyPC.
 * Alles wird mit fill() gezeichnet – keine Texturen nötig, gestochen scharf bei jeder GUI-Skalierung.
 */
public final class Theme {
    private Theme() {
    }

    // ---- Farben (ARGB) – nicht final: die Kommandozentrale von CrazyOS färbt sie beim Zeichnen um (Palette) ----
    public static final int SHADOW = 0x66000000;
    public static int WINDOW = 0xF20E1117;
    public static int PANEL = 0xFF151922;
    public static int PANEL_LIGHT = 0xFF1C212C;
    public static int BORDER = 0xFF2A3140;
    public static int SLOT = 0xFF0F1218;
    public static int TEXT = 0xFFE6EAF2;
    public static int MUTED = 0xFF8A93A6;
    public static int ACCENT = 0xFF3DA9FC;
    public static int ACCENT_DARK = 0xFF1F6FB2;
    public static int VIOLET = 0xFF8B6CFF;
    public static int OK = 0xFF3DDC97;
    public static int WARN = 0xFFFFB84D;
    public static int BAD = 0xFFFF5C6C;
    public static int SCREEN = 0xFF0A0C10;

    private static final int[] BASE = colors();

    public static int[] colors() {
        return new int[]{WINDOW, PANEL, PANEL_LIGHT, BORDER, SLOT, TEXT, MUTED, ACCENT, ACCENT_DARK, VIOLET, OK, WARN, BAD, SCREEN};
    }

    public static void setColors(int[] c) {
        WINDOW = c[0];
        PANEL = c[1];
        PANEL_LIGHT = c[2];
        BORDER = c[3];
        SLOT = c[4];
        TEXT = c[5];
        MUTED = c[6];
        ACCENT = c[7];
        ACCENT_DARK = c[8];
        VIOLET = c[9];
        OK = c[10];
        WARN = c[11];
        BAD = c[12];
        SCREEN = c[13];
    }

    /** Fest gemerkte Grundfarbe (z. B. eines Knopfs) in die gerade geltende Farbe übersetzen. */
    public static int tone(int color) {
        int[] now = colors();
        for (int i = 0; i < BASE.length; i++) if (BASE[i] == color) return now[i];
        return color;
    }

    /** Rechteck mit abgerundeten Ecken (Radius in Pixeln, 0–4 sinnvoll). */
    public static void round(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int color) {
        if (w <= 0 || h <= 0) return;
        r = Math.min(r, Math.min(w, h) / 2);
        if (r <= 0) {
            g.fill(x, y, x + w, y + h, color);
            return;
        }
        g.fill(x, y + r, x + w, y + h - r, color);
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = (int) Math.round(r - Math.sqrt(r * r - dy * dy));
            g.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            g.fill(x + inset, y + h - i - 1, x + w - inset, y + h - i, color);
        }
    }

    /** Abgerundete Fläche mit 1-px-Rand. */
    public static void card(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int fill, int border) {
        round(g, x, y, w, h, r, border);
        round(g, x + 1, y + 1, w - 2, h - 2, Math.max(0, r - 1), fill);
    }

    /** Fenster mit weichem Schatten und Akzentlinie oben. */
    public static void window(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        round(g, x - 3, y - 2, w + 6, h + 6, 6, 0x22000000);
        round(g, x - 1, y, w + 2, h + 2, 5, SHADOW);
        card(g, x, y, w, h, 4, WINDOW, BORDER);
        g.fillGradient(x + 4, y + 1, x + w - 4, y + 2, ACCENT, VIOLET);
    }

    /** Schmaler Fortschrittsbalken mit Farbverlauf. value 0..1. */
    public static void bar(GuiGraphicsExtractor g, int x, int y, int w, int h, double value, int color) {
        round(g, x, y, w, h, h / 2, 0xFF262C38);
        int fw = (int) Math.round(Math.max(0, Math.min(1, value)) * w);
        if (fw > 0) round(g, x, y, Math.max(fw, Math.min(w, h)), h, h / 2, color);
    }

    /** Kennzahl mit Beschriftung, Wert und Balken (für Statusleisten). */
    public static void gauge(GuiGraphicsExtractor g, Font font, int x, int y, int w, String label, String value, double fill, int color) {
        int vw = font.width(value);
        // Beschriftung kürzen, wenn sie sonst in den Wert hineinlaufen würde
        String l = font.width(label) + vw + 4 > w ? font.plainSubstrByWidth(label, Math.max(0, w - vw - 4)) : label;
        g.text(font, l, x, y, MUTED, false);
        g.text(font, value, x + w - vw, y, TEXT, false);
        bar(g, x, y + 10, w, 3, fill, color);
    }

    /** Farbe je nach Auslastung: grün → gelb → rot. */
    public static int loadColor(double v) {
        return v < 0.6 ? OK : v < 0.85 ? WARN : BAD;
    }

    /** Status-Punkt mit leichtem Leuchten. */
    public static void dot(GuiGraphicsExtractor g, int cx, int cy, int color) {
        round(g, cx - 3, cy - 3, 7, 7, 3, (color & 0x00FFFFFF) | 0x44000000);
        round(g, cx - 2, cy - 2, 5, 5, 2, color);
    }

    /** Farbe mit anderem Alphawert. */
    public static int alpha(int color, int a) {
        return (color & 0x00FFFFFF) | (a << 24);
    }

    /** Mischt zwei Farben (t = 0 → a, t = 1 → b). */
    public static int mix(int a, int b, double t) {
        int ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255, aa = (a >>> 24);
        int br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255, ba = (b >>> 24);
        return ((int) (aa + (ba - aa) * t) << 24) | ((int) (ar + (br - ar) * t) << 16)
                | ((int) (ag + (bg - ag) * t) << 8) | (int) (ab + (bb - ab) * t);
    }
}
