package de.marcel1853.crazypc.client.os;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;

/** Das Bild der Mal-App: Punkte mit den Farben 0–15, {@link #CLEAR} = durchsichtig. Mit Rückgängig und Wiederholen. */
final class PaintCanvas {
    static final byte CLEAR = -1;
    static final int MAX = 128;
    private static final int STEPS = 60;

    int w, h;
    byte[] px;
    private final Deque<byte[]> undo = new ArrayDeque<>(), redo = new ArrayDeque<>();

    PaintCanvas(int w, int h) {
        this.w = w;
        this.h = h;
        px = new byte[w * h];
        Arrays.fill(px, CLEAR);
    }

    /** Liest eine .img-Datei: je Zeile Ziffern 0–f, alles andere ist durchsichtig. */
    static PaintCanvas parse(String text) {
        String[] lines = text.replace("\r", "").stripTrailing().split("\n");
        int w = 1;
        for (String l : lines) w = Math.max(w, l.length());
        PaintCanvas c = new PaintCanvas(Math.min(w, MAX), Math.min(lines.length, MAX));
        for (int y = 0; y < c.h; y++) {
            for (int x = 0; x < Math.min(c.w, lines[y].length()); x++) c.px[y * c.w + x] = (byte) Character.digit(lines[y].charAt(x), 16);
        }
        return c;
    }

    String save() {
        StringBuilder sb = new StringBuilder();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                byte c = px[y * w + x];
                // Durchsichtig am Rand bleibt als Punkt sichtbar, sonst ginge die Größe beim Laden verloren
                sb.append(c == CLEAR ? x == w - 1 || y == h - 1 && x == 0 ? '.' : ' ' : Character.forDigit(c, 16));
            }
            sb.append('\n');
        }
        return sb.toString();
    }

    boolean inside(int x, int y) {
        return x >= 0 && y >= 0 && x < w && y < h;
    }

    byte get(int x, int y) {
        return inside(x, y) ? px[y * w + x] : CLEAR;
    }

    /** Vor jedem Strich aufrufen. */
    void remember() {
        undo.push(px.clone());
        if (undo.size() > STEPS) undo.removeLast();
        redo.clear();
    }

    boolean undo() {
        return step(undo, redo);
    }

    boolean redo() {
        return step(redo, undo);
    }

    private boolean step(Deque<byte[]> from, Deque<byte[]> to) {
        if (from.isEmpty()) return false;
        to.push(px);
        px = from.pop();
        return true;
    }

    void dot(int x, int y, int size, byte c) {
        int o = (size - 1) / 2;
        for (int dy = 0; dy < size; dy++) for (int dx = 0; dx < size; dx++) if (inside(x + dx - o, y + dy - o)) px[(y + dy - o) * w + x + dx - o] = c;
    }

    void line(int x0, int y0, int x1, int y1, int size, byte c) {
        int n = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
        for (int i = 0; i <= n; i++) {
            double t = n == 0 ? 0 : i / (double) n;
            dot((int) Math.round(x0 + (x1 - x0) * t), (int) Math.round(y0 + (y1 - y0) * t), size, c);
        }
    }

    void rect(int x0, int y0, int x1, int y1, int size, byte c) {
        line(x0, y0, x1, y0, size, c);
        line(x1, y0, x1, y1, size, c);
        line(x1, y1, x0, y1, size, c);
        line(x0, y1, x0, y0, size, c);
    }

    /** Ellipse im Rechteck der beiden Punkte. */
    void ellipse(int x0, int y0, int x1, int y1, int size, byte c) {
        double cx = (x0 + x1) / 2.0, cy = (y0 + y1) / 2.0, rx = Math.abs(x1 - x0) / 2.0, ry = Math.abs(y1 - y0) / 2.0;
        int n = (int) Math.max(8, (rx + ry) * 6);
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n;
            dot((int) Math.round(cx + Math.cos(a) * rx), (int) Math.round(cy + Math.sin(a) * ry), size, c);
        }
    }

    void fill(int x, int y, byte c) {
        if (!inside(x, y) || get(x, y) == c) return;
        byte old = get(x, y);
        Deque<Integer> open = new ArrayDeque<>();
        open.push(y * w + x);
        px[y * w + x] = c;
        while (!open.isEmpty()) {
            int i = open.pop(), ix = i % w, iy = i / w;
            for (int d = 0; d < 4; d++) {
                int nx = ix + (d == 0 ? 1 : d == 1 ? -1 : 0), ny = iy + (d == 2 ? 1 : d == 3 ? -1 : 0);
                if (!inside(nx, ny) || px[ny * w + nx] != old) continue;
                px[ny * w + nx] = c;
                open.push(ny * w + nx);
            }
        }
    }
}
