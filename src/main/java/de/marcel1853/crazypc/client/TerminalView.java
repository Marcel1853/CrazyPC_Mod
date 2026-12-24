package de.marcel1853.crazypc.client;

import de.marcel1853.crazypc.computer.PixelBuffer;
import de.marcel1853.crazypc.computer.Terminal;
import de.marcel1853.crazypc.computer.Unicode;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Util;

/** Zeichnet ein Terminal in einer GUI: Zellen 6×9 Pixel, Zeichen mittig in der Zelle. */
public final class TerminalView {
    public static final int CELL_W = 6, CELL_H = 9;

    private TerminalView() {
    }

    /** Hintergrundfarbe der Zelle; Schwarz wird zum modernen Bildschirm-Dunkel. */
    static int bgColor(int index, boolean color) {
        return (index & 15) == Terminal.BLACK ? Theme.SCREEN : Terminal.displayColor(index, color);
    }

    public static void draw(GuiGraphicsExtractor g, Font font, Terminal t, int x, int y, boolean showCursor) {
        int w = t.getWidth(), h = t.getHeight();
        boolean color = t.isColor();
        g.fill(x, y, x + w * CELL_W, y + h * CELL_H, Theme.SCREEN);
        // Hintergründe als zusammenhängende Streifen
        for (int row = 0; row < h; row++) {
            int start = 0;
            int cur = t.bgAt(0, row);
            for (int col = 1; col <= w; col++) {
                int b = col < w ? t.bgAt(col, row) : -1;
                if (b != cur) {
                    if ((cur & 15) != Terminal.BLACK) {
                        g.fill(x + start * CELL_W, y + row * CELL_H, x + col * CELL_W, y + (row + 1) * CELL_H, bgColor(cur, color));
                    }
                    start = col;
                    cur = b;
                }
            }
        }
        // Pixelebene der Grafikkarte (unter dem Text)
        PixelBuffer layer = t.getPixels();
        if (layer != null) {
            g.blit(PixelTextures.get(layer, color), x, y, x + w * CELL_W, y + h * CELL_H, 0, 1, 0, 1);
        }
        // Zeichen
        for (int row = 0; row < h; row++) {
            for (int col = 0; col < w; col++) {
                int cp = Unicode.at(t, col, row);
                if (cp < 0) continue;
                String s = Character.toString(cp);
                int cw = font.width(s);
                g.text(font, s, x + col * CELL_W + (CELL_W * Unicode.width(cp) - cw + 1) / 2, y + row * CELL_H + 1,
                        Terminal.displayColor(t.fgAt(col, row), color), false);
            }
        }
        // Cursor: schmaler, leuchtender Balken statt Unterstrich
        if (showCursor && t.getCursorBlink() && (Util.getMillis() / 500) % 2 == 0) {
            int cx = t.getCursorX(), cy = t.getCursorY();
            if (cx >= 0 && cx < w && cy >= 0 && cy < h) {
                int px = x + cx * CELL_W, py = y + cy * CELL_H;
                g.fill(px, py + CELL_H - 2, px + CELL_W - 1, py + CELL_H - 1, Terminal.displayColor(t.getTextColor(), color));
            }
        }
    }
}
