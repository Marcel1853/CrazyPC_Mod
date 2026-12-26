package de.marcel1853.crazypc.client.os;

import de.marcel1853.crazypc.client.Theme;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;

/** Kleine, mit Flächen gezeichnete Symbole (keine Texturen). */
final class Icons {
    private Icons() {
    }

    static int FOLDER = 0xFFE8B75A, LUA = 0xFF4F8DFF, BLUEPRINT = 0xFF8B6CFF, FILE = 0xFF9AA3B5;

    static int[] colors() {
        return new int[]{FOLDER, LUA, BLUEPRINT, FILE};
    }

    static void setColors(int[] c) {
        FOLDER = c[0];
        LUA = c[1];
        BLUEPRINT = c[2];
        FILE = c[3];
    }

    /** Ordner, 10×8 Pixel. */
    static void folder(GuiGraphicsExtractor g, int x, int y, int c) {
        g.fill(x, y, x + 4, y + 1, c);
        g.fill(x, y + 1, x + 10, y + 8, c);
        g.fill(x + 1, y + 3, x + 9, y + 4, Theme.mix(c, 0xFFFFFFFF, 0.25));
    }

    /** Datei mit Eselsohr, 8×10 Pixel; Farbe nach Dateityp. */
    static void file(GuiGraphicsExtractor g, int x, int y, int c) {
        g.fill(x, y, x + 5, y + 10, c);
        g.fill(x + 5, y + 2, x + 8, y + 10, c);
        g.fill(x + 5, y, x + 6, y + 1, c);
        g.fill(x + 5, y + 1, x + 7, y + 2, Theme.mix(c, 0xFFFFFFFF, 0.4));
        g.fill(x + 2, y + 5, x + 6, y + 6, Theme.mix(c, 0xFF000000, 0.35));
        g.fill(x + 2, y + 7, x + 5, y + 8, Theme.mix(c, 0xFF000000, 0.35));
    }

    static int fileColor(String name) {
        if (de.marcel1853.crazypc.api.CrazyPcApi.isProgram(name)) return LUA;
        if (name.endsWith(".bp")) return BLUEPRINT;
        return FILE;
    }

    /** Pfeil nach rechts (zu) oder unten (offen), 5×5. */
    static void chevron(GuiGraphicsExtractor g, int x, int y, boolean open, int c) {
        for (int i = 0; i < 3; i++) {
            if (open) g.fill(x + i, y + 1 + i, x + 5 - i, y + 2 + i, c);
            else g.fill(x + 1 + i, y + i, x + 2 + i, y + 5 - i, c);
        }
    }

    /** Dreieck „Abspielen“, 6×7. */
    static void play(GuiGraphicsExtractor g, int x, int y, int c) {
        for (int i = 0; i < 4; i++) g.fill(x + i, y + i, x + i + 1, y + 7 - i, c);
        g.fill(x, y, x + 1, y + 7, c);
    }

    /** Pluszeichen, 7×7. */
    static void plus(GuiGraphicsExtractor g, int x, int y, int c) {
        g.fill(x + 3, y, x + 4, y + 7, c);
        g.fill(x, y + 3, x + 7, y + 4, c);
    }
}
