package de.marcel1853.crazypc.client.os;

import de.marcel1853.crazypc.client.TerminalView;
import de.marcel1853.crazypc.client.Theme;
import de.marcel1853.crazypc.computer.Terminal;
import de.marcel1853.crazypc.port.GuiGraphicsExtractor;

import java.util.regex.Pattern;

/** Markierter Text im Terminal. Ein Klick ohne Ziehen meint die ganze Zeile; Eingabeaufforderungen werden nicht mitkopiert. */
final class TerminalSelection {
    private static final Pattern PROMPT = Pattern.compile("^(lua> |~/\\S* ❯ )");

    private boolean active, dragged;
    private int startX, startY, endX, endY;

    void start(int col, int row) {
        active = true;
        dragged = false;
        startX = endX = col;
        startY = endY = row;
    }

    void drag(int col, int row) {
        if (col != startX || row != startY) dragged = true;
        endX = col;
        endY = row;
    }

    void clear() {
        active = false;
    }

    boolean active() {
        return active;
    }

    private boolean forward() {
        return startY < endY || startY == endY && startX <= endX;
    }

    private int from(int row) {
        int top = Math.min(startY, endY);
        return !dragged || row > top ? 0 : forward() ? startX : endX;
    }

    /** Erste nicht mehr markierte Spalte. */
    private int to(int row, int width) {
        int bottom = Math.max(startY, endY);
        return !dragged || row < bottom ? width : Math.min(width, (forward() ? endX : startX) + 1);
    }

    void draw(GuiGraphicsExtractor g, Terminal t) {
        if (!active) return;
        for (int row = Math.min(startY, endY); row <= Math.min(Math.max(startY, endY), t.getHeight() - 1); row++) {
            int y = row * TerminalView.CELL_H;
            g.fill(from(row) * TerminalView.CELL_W, y, to(row, t.getWidth()) * TerminalView.CELL_W, y + TerminalView.CELL_H, Theme.alpha(Theme.ACCENT, 0x55));
        }
    }

    String text(Terminal t) {
        StringBuilder out = new StringBuilder();
        int width = t.getWidth(), last = Math.min(Math.max(startY, endY), t.getHeight() - 1);
        for (int row = Math.min(startY, endY); row <= last; row++) {
            StringBuilder line = new StringBuilder();
            for (int col = from(row); col < to(row, width); col++) {
                char c = t.charAt(col, row);
                if (c != de.marcel1853.crazypc.computer.Unicode.FILLER) line.append(c == 0 ? ' ' : c);
            }
            char edge = t.charAt(width - 1, row);
            boolean wraps = row < last && edge != ' ' && edge != 0;   // bis zum Rand voll: geht in der nächsten Reihe weiter
            out.append(wraps ? line : line.toString().stripTrailing());
            if (row < last && !wraps) out.append('\n');
        }
        StringBuilder clean = new StringBuilder();
        for (String s : out.toString().split("\n", -1)) clean.append(clean.isEmpty() ? "" : "\n").append(PROMPT.matcher(s).replaceFirst(""));
        return clean.toString();
    }
}
