package de.marcel1853.crazypc.computer;

import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import org.jspecify.annotations.Nullable;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

/**
 * Pixelebene eines Bildschirms (Grafikkarte). Liegt unter dem Text; jedes Pixel ist ein Palettenindex,
 * {@link #CLEAR} = durchsichtig. Größe = Textzellen × Pixel pro Zelle ({@link #cellW} × {@link #cellH}).
 */
public final class PixelBuffer {
    public static final int CLEAR = 255;
    /** Größte Kantenlänge (Texturgrenze auf dem Client). */
    public static final int MAX_SIDE = 2048;

    private int width, height, cellW, cellH;
    private byte[] px = new byte[0];
    private final int[] palette = defaultPalette();
    private int version;

    public PixelBuffer(int termW, int termH, int cellW, int cellH) {
        setCells(termW, termH, cellW, cellH);
    }

    /** Standardpalette: 0–15 wie colors.*, 16–231 Farbwürfel 6×6×6, 232–254 Graustufen. */
    public static int[] defaultPalette() {
        int[] p = new int[256];
        System.arraycopy(Terminal.PALETTE, 0, p, 0, 16);
        int i = 16;
        for (int r = 0; r < 6; r++) {
            for (int g = 0; g < 6; g++) {
                for (int b = 0; b < 6; b++) p[i++] = 0xFF000000 | (r * 51 << 16) | (g * 51 << 8) | b * 51;
            }
        }
        for (int k = 0; i < 255; k++, i++) {
            int v = 8 + k * 11;
            p[i] = 0xFF000000 | (v << 16) | (v << 8) | v;
        }
        p[CLEAR] = 0;
        return p;
    }

    /** Größe an das Textraster anpassen; vorhandene Pixel bleiben (oben links) erhalten. */
    public synchronized void setCells(int termW, int termH, int cellW, int cellH) {
        int w = Math.max(1, Math.min(MAX_SIDE, termW * cellW)), h = Math.max(1, Math.min(MAX_SIDE, termH * cellH));
        this.cellW = cellW;
        this.cellH = cellH;
        if (w == width && h == height) return;
        byte[] old = px;
        int ow = width, oh = height;
        width = w;
        height = h;
        changed(0, h);
        px = new byte[w * h];
        Arrays.fill(px, (byte) CLEAR);
        for (int y = 0; y < Math.min(h, oh); y++) System.arraycopy(old, y * ow, px, y * w, Math.min(w, ow));
        version++;
    }

    public synchronized int width() {
        return width;
    }

    public synchronized int height() {
        return height;
    }

    public synchronized int cellW() {
        return cellW;
    }

    public synchronized int cellH() {
        return cellH;
    }

    /** Ändert sich bei jeder Änderung (Client: Textur neu hochladen). */
    public synchronized int version() {
        return version;
    }

    // ---------------- Zeichnen (Koordinaten ab 0) ----------------

    public synchronized int get(int x, int y) {
        return x < 0 || y < 0 || x >= width || y >= height ? CLEAR : px[y * width + x] & 0xFF;
    }

    public synchronized void set(int x, int y, int c) {
        if (x < 0 || y < 0 || x >= width || y >= height) return;
        px[y * width + x] = (byte) c;
        version++;
    }

    /** Gefülltes Rechteck; liefert die Zahl gezeichneter Pixel. */
    public synchronized int fill(int x, int y, int w, int h, int c) {
        int x0 = Math.max(0, x), y0 = Math.max(0, y), x1 = Math.min(width, x + w), y1 = Math.min(height, y + h);
        if (x0 >= x1 || y0 >= y1) return 0;
        for (int yy = y0; yy < y1; yy++) Arrays.fill(px, yy * width + x0, yy * width + x1, (byte) c);
        version++;
        return (x1 - x0) * (y1 - y0);
    }

    public synchronized void clear(int c) {
        Arrays.fill(px, (byte) c);
        version++;
    }

    /** Linie (Bresenham); liefert die Pixelzahl. */
    public synchronized int line(int x0, int y0, int x1, int y1, int c) {
        int dx = Math.abs(x1 - x0), dy = -Math.abs(y1 - y0), sx = x0 < x1 ? 1 : -1, sy = y0 < y1 ? 1 : -1, err = dx + dy, n = 0;
        while (n++ < 8192) {
            if (x0 >= 0 && y0 >= 0 && x0 < width && y0 < height) px[y0 * width + x0] = (byte) c;
            if (x0 == x1 && y0 == y1) break;
            int e2 = 2 * err;
            if (e2 >= dy) { err += dy; x0 += sx; }
            if (e2 <= dx) { err += dx; y0 += sy; }
        }
        version++;
        return n;
    }

    /** Kreis (Umriss oder gefüllt); liefert die ungefähre Pixelzahl. */
    public synchronized int circle(int cx, int cy, int r, int c, boolean filled) {
        r = Math.max(0, Math.min(MAX_SIDE, r));
        int n = 0;
        for (int y = -r; y <= r; y++) {
            int half = (int) Math.round(Math.sqrt((double) r * r - (double) y * y));
            if (filled) {
                n += fillRow(cx - half, cx + half, cy + y, c);
            } else {
                // Umriss: Abschnitt zwischen äußerem Kreis (Radius r) und innerem Kreis (r − 1)
                int inner = Math.abs(y) < r ? (int) Math.round(Math.sqrt(Math.max(0, (double) (r - 1) * (r - 1) - (double) y * y))) : -1;
                n += fillRow(cx - half, cx - inner - 1, cy + y, c) + fillRow(cx + inner + 1, cx + half, cy + y, c);
            }
        }
        version++;
        return n;
    }

    private int fillRow(int x0, int x1, int y, int c) {
        if (y < 0 || y >= height) return 0;
        x0 = Math.max(0, x0);
        x1 = Math.min(width - 1, x1);
        if (x0 > x1) return 0;
        Arrays.fill(px, y * width + x0, y * width + x1 + 1, (byte) c);
        return x1 - x0 + 1;
    }

    // ---------------- Palette ----------------

    public synchronized int paletteColor(int i) {
        return palette[i & 0xFF];
    }

    public synchronized void setPaletteColor(int i, int rgb) {
        if (i < 0 || i >= CLEAR) return;
        palette[i] = 0xFF000000 | (rgb & 0xFFFFFF);
        version++;
    }

    public synchronized void resetPalette() {
        System.arraycopy(defaultPalette(), 0, palette, 0, 256);
        version++;
    }

    /** Für den Client: ARGB-Farbe jedes Pixels in eine Zeile schreiben (row muss width lang sein). */
    public synchronized void argbRow(int y, int[] row, boolean color) {
        for (int x = 0; x < width; x++) {
            int c = palette[px[y * width + x] & 0xFF];
            row[x] = color || (c >>> 24) == 0 ? c : gray(c);
        }
    }

    private static int gray(int argb) {
        int r = (argb >> 16) & 255, g = (argb >> 8) & 255, b = argb & 255;
        int v = (r * 3 + g * 6 + b) / 10;
        return 0xFF000000 | (v << 16) | (v << 8) | v;
    }

    // ---------------- Übertragen / Speichern ----------------

    public synchronized void write(FriendlyByteBuf buf) {
        buf.writeVarInt(width);
        buf.writeVarInt(height);
        buf.writeVarInt(cellW);
        buf.writeVarInt(cellH);
        for (int c : palette) buf.writeInt(c);
        buf.writeByteArray(deflate(px, 0, px.length));
    }

    public synchronized void read(FriendlyByteBuf buf) {
        width = buf.readVarInt();
        height = buf.readVarInt();
        cellW = buf.readVarInt();
        cellH = buf.readVarInt();
        for (int i = 0; i < 256; i++) palette[i] = buf.readInt();
        byte[] data = inflate(buf.readByteArray(MAX_SIDE * MAX_SIDE), width * height);
        px = data.length == width * height ? data : new byte[width * height];
        changed(0, height);
        version++;
    }

    /** Stand, den die Spieler schon haben (für {@link #writeChanges}). */
    public static final class Sent {
        private byte[] px = new byte[0], palette = new byte[0];
        private int width, version = -1;

        public void clear() {
            px = palette = new byte[0];
            version = -1;
        }
    }

    /** Nur die geänderten Zeilen (und die Palette, falls anders); null = nichts geändert. */
    public synchronized byte @Nullable [] writeChanges(Sent s) {
        if (s.version == version) return null;
        s.version = version;
        ByteBuffer pal = ByteBuffer.allocate(1024);
        pal.asIntBuffer().put(palette);
        boolean full = s.width != width || s.px.length != px.length, newPalette = full || !Arrays.equals(pal.array(), s.palette);
        int first = full ? 0 : Arrays.mismatch(px, s.px);
        if (first < 0 && !newPalette) return null;
        int y0 = first < 0 ? 0 : first / width, y1 = first < 0 ? 0 : height;
        while (!full && y1 > y0 && Arrays.equals(px, (y1 - 1) * width, y1 * width, s.px, (y1 - 1) * width, y1 * width)) y1--;
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeVarInt(width);
        buf.writeVarInt(height);
        buf.writeVarInt(cellW);
        buf.writeVarInt(cellH);
        buf.writeBoolean(newPalette);
        if (newPalette) buf.writeBytes(pal.array());
        buf.writeVarInt(y0);
        buf.writeVarInt(y1 - y0);
        if (y1 > y0) buf.writeByteArray(deflate(px, y0 * width, (y1 - y0) * width));
        if (full) s.px = px.clone();
        else System.arraycopy(px, y0 * width, s.px, y0 * width, (y1 - y0) * width);
        s.width = width;
        s.palette = pal.array();
        byte[] out = new byte[buf.readableBytes()];
        buf.readBytes(out);
        return out;
    }

    public synchronized void readChanges(FriendlyByteBuf buf) {
        int w = buf.readVarInt(), h = buf.readVarInt();
        cellW = buf.readVarInt();
        cellH = buf.readVarInt();
        if (w != width || h != height) {
            width = w;
            height = h;
            px = new byte[w * h];
            Arrays.fill(px, (byte) CLEAR);
            changed(0, h);
        }
        if (buf.readBoolean()) {
            for (int i = 0; i < 256; i++) palette[i] = buf.readInt();
            changed(0, h);
        }
        int y0 = buf.readVarInt(), rows = buf.readVarInt();
        if (rows > 0) {
            System.arraycopy(inflate(buf.readByteArray(MAX_SIDE * MAX_SIDE), rows * w), 0, px, y0 * w, rows * w);
            changed(y0, y0 + rows);
        }
        version++;
    }

    /** Client: Zeilen, die seit dem letzten Abholen neu sind (von, bis ohne). */
    private int newFrom, newTo;

    private void changed(int from, int to) {
        newFrom = newTo > newFrom ? Math.min(newFrom, from) : from;
        newTo = Math.max(newTo, to);
    }

    public synchronized int[] pollRows() {
        int[] r = {newFrom, newTo};
        newFrom = newTo = 0;
        return r;
    }

    private static byte[] deflate(byte[] data, int from, int len) {
        Deflater d = new Deflater(Deflater.BEST_SPEED);
        d.setInput(data, from, len);
        d.finish();
        ByteArrayOutputStream out = new ByteArrayOutputStream(Math.max(64, len / 8));
        byte[] chunk = new byte[8192];
        while (!d.finished()) out.write(chunk, 0, d.deflate(chunk));
        d.end();
        return out.toByteArray();
    }

    private static byte[] inflate(byte[] data, int size) {
        Inflater inf = new Inflater();
        inf.setInput(data);
        byte[] out = new byte[size];
        try {
            int n = 0;
            while (n < size && !inf.finished()) {
                int got = inf.inflate(out, n, size - n);
                if (got == 0 && (inf.needsInput() || inf.needsDictionary())) break;
                n += got;
            }
        } catch (DataFormatException e) {
            Arrays.fill(out, (byte) CLEAR);
        } finally {
            inf.end();
        }
        return out;
    }
}
