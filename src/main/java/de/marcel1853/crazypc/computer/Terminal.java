package de.marcel1853.crazypc.computer;

import net.minecraft.network.FriendlyByteBuf;

import java.util.Arrays;

/**
 * Textbildschirm mit 16 Farben. Thread-sicher (synchronized), weil der Lua-Thread schreibt
 * und der Server-Thread zum Synchronisieren liest.
 */
public final class Terminal {
    /** Standardpalette (ARGB), Index 0 = weiß … 15 = schwarz, wie colors.* in Lua (2^index). */
    public static final int[] PALETTE = {
            0xFFF0F0F0, 0xFFF2B233, 0xFFE57FD8, 0xFF99B2F2, 0xFFDEDE6C, 0xFF7FCC19, 0xFFF2B2CC, 0xFF4C4C4C,
            0xFF999999, 0xFF4C99B2, 0xFFB266E5, 0xFF3366CC, 0xFF7F664C, 0xFF57A64E, 0xFFCC4C4C, 0xFF111111
    };
    public static final int WHITE = 0, BLACK = 15;

    private int width, height;
    private char[][] text;
    private byte[][] fg, bg;
    private int cursorX, cursorY;
    private boolean cursorBlink;
    private int curFg = WHITE, curBg = BLACK;
    private boolean color;
    private boolean dirty = true;
    private int version;
    /** Pixelebene der Grafikkarte (nur wenn ein Programm Pixel zeichnet). */
    private PixelBuffer pixels;

    /** Zeilen, die oben herausgelaufen sind (nur bei den Logs des Roboters). */
    private record Row(char[] text, byte[] fg, byte[] bg) {
    }

    private final java.util.ArrayDeque<Row> history = new java.util.ArrayDeque<>();
    private final int historyMax;

    public Terminal(int width, int height, boolean color) {
        this(width, height, color, 0);
    }

    public Terminal(int width, int height, boolean color, int historyMax) {
        this.color = color;
        this.historyMax = historyMax;
        resize(width, height);
    }

    /** Kopie mit dem ganzen Verlauf darüber. */
    public synchronized Terminal withHistory() {
        Terminal t = new Terminal(width, history.size() + height, color);
        int y = 0;
        for (Row r : history) t.row(y++, r);
        for (int i = 0; i < height; i++) t.row(y++, new Row(text[i], fg[i], bg[i]));
        return t;
    }

    /** Ausschnitt ab einer Zeile, zum Blättern. */
    public synchronized Terminal part(int from, int rows) {
        Terminal t = new Terminal(width, rows, color);
        for (int i = 0; i < rows && from + i < height; i++) t.row(i, new Row(text[from + i], fg[from + i], bg[from + i]));
        return t;
    }

    private void row(int y, Row r) {
        text[y] = r.text.clone();
        fg[y] = r.fg.clone();
        bg[y] = r.bg.clone();
    }

    public synchronized void resize(int w, int h) {
        w = Math.max(1, w);
        h = Math.max(1, h);
        char[][] oldText = text;
        byte[][] oldFg = fg, oldBg = bg;
        int oldH = height, oldW = width;
        width = w;
        height = h;
        text = new char[h][w];
        fg = new byte[h][w];
        bg = new byte[h][w];
        for (int y = 0; y < h; y++) {
            Arrays.fill(text[y], ' ');
            Arrays.fill(fg[y], (byte) WHITE);
            Arrays.fill(bg[y], (byte) BLACK);
            if (oldText != null && y < oldH) {
                int n = Math.min(w, oldW);
                System.arraycopy(oldText[y], 0, text[y], 0, n);
                System.arraycopy(oldFg[y], 0, fg[y], 0, n);
                System.arraycopy(oldBg[y], 0, bg[y], 0, n);
            }
        }
        if (pixels != null) pixels.setCells(w, h, pixels.cellW(), pixels.cellH());
        touch();
    }

    public synchronized int getWidth() {
        return width;
    }

    public synchronized int getHeight() {
        return height;
    }

    public synchronized boolean isColor() {
        return color;
    }

    public synchronized void setColor(boolean color) {
        this.color = color;
        touch();
    }

    public synchronized void write(String s) {
        int x = cursorX;
        for (int i = 0; i < s.length(); i++) x = put(x, s.charAt(i), curFg, curBg);
        cursorX = x;
        touch();
    }

    /** Schreibt Text mit Farben pro Zeichen (Hex-Ziffern 0–f wie bei CC). */
    public synchronized void blit(String s, String fgs, String bgs) {
        int x = cursorX;
        for (int i = 0; i < s.length(); i++) x = put(x, s.charAt(i), hexColor(fgs.charAt(i), curFg), hexColor(bgs.charAt(i), curBg));
        cursorX = x;
        touch();
    }

    /** Setzt ein Zeichen in die Cursorzeile und liefert die Spalte dahinter; breite Zeichen belegen zwei Felder. */
    private int put(int x, char c, int f, int b) {
        if (c == '\t' || c == Unicode.FILLER) c = ' ';
        if (c < 32) c = '?';
        boolean wide = Unicode.width(c) == 2;
        if (wide && x == width - 1) cell(x, ' ', f, b);   // passt nicht mehr ganz hinein
        else {
            cell(x, c, f, b);
            if (wide) cell(x + 1, Unicode.FILLER, f, b);
        }
        return x + (wide ? 2 : 1);
    }

    private void cell(int x, char c, int f, int b) {
        int y = cursorY;
        if (y < 0 || y >= height || x < 0 || x >= width) return;
        char[] row = text[y];
        // die andere Hälfte eines überschriebenen breiten Zeichens verschwindet mit
        if (row[x] == Unicode.FILLER && x > 0 && c != Unicode.FILLER) row[x - 1] = ' ';
        if (x + 1 < width && row[x + 1] == Unicode.FILLER) row[x + 1] = ' ';
        row[x] = c;
        fg[y][x] = (byte) f;
        bg[y][x] = (byte) b;
    }

    private static int hexColor(char c, int def) {
        int d = Character.digit(c, 16);
        return d < 0 ? def : d;
    }

    public synchronized void clear() {
        for (int y = 0; y < height; y++) clearRow(y);
        touch();
    }

    public synchronized void clearLine() {
        if (cursorY >= 0 && cursorY < height) clearRow(cursorY);
        touch();
    }

    private void clearRow(int y) {
        Arrays.fill(text[y], ' ');
        Arrays.fill(fg[y], (byte) curFg);
        Arrays.fill(bg[y], (byte) curBg);
    }

    public synchronized void scroll(int n) {
        if (n == 0) return;
        for (int y = 0; historyMax > 0 && y < Math.min(n, height); y++) {
            history.add(new Row(text[y], fg[y], bg[y]));
            if (history.size() > historyMax) history.poll();
        }
        char[][] nt = new char[height][];
        byte[][] nf = new byte[height][], nb = new byte[height][];
        for (int y = 0; y < height; y++) {
            int src = y + n;
            if (src >= 0 && src < height) {
                nt[y] = text[src];
                nf[y] = fg[src];
                nb[y] = bg[src];
            } else {
                nt[y] = new char[width];
                nf[y] = new byte[width];
                nb[y] = new byte[width];
                Arrays.fill(nt[y], ' ');
                Arrays.fill(nf[y], (byte) curFg);
                Arrays.fill(nb[y], (byte) curBg);
            }
        }
        text = nt;
        fg = nf;
        bg = nb;
        touch();
    }

    public synchronized void setCursorPos(int x, int y) {
        cursorX = x;
        cursorY = y;
        touch();
    }

    public synchronized int getCursorX() {
        return cursorX;
    }

    public synchronized int getCursorY() {
        return cursorY;
    }

    public synchronized void setCursorBlink(boolean b) {
        cursorBlink = b;
        touch();
    }

    public synchronized boolean getCursorBlink() {
        return cursorBlink;
    }

    public synchronized void setTextColor(int c) {
        curFg = c & 15;
    }

    public synchronized void setBackgroundColor(int c) {
        curBg = c & 15;
    }

    public synchronized int getTextColor() {
        return curFg;
    }

    public synchronized int getBackgroundColor() {
        return curBg;
    }

    public synchronized String getLine(int y) {
        return y >= 0 && y < height ? new String(text[y]).replace(String.valueOf(Unicode.FILLER), "") : null;
    }

    /** Pixelebene (oder null). */
    public synchronized PixelBuffer getPixels() {
        return pixels;
    }

    /** Pixelebene mit gegebener Pixelzahl pro Zelle einschalten bzw. anpassen. */
    public synchronized PixelBuffer enablePixels(int cellW, int cellH) {
        if (pixels == null) pixels = new PixelBuffer(width, height, cellW, cellH);
        else pixels.setCells(width, height, cellW, cellH);
        touch();
        return pixels;
    }

    public synchronized void disablePixels() {
        if (pixels == null) return;
        pixels = null;
        touch();
    }

    public synchronized void reset() {
        history.clear();
        pixels = null;
        curFg = WHITE;
        curBg = BLACK;
        cursorX = 0;
        cursorY = 0;
        cursorBlink = false;
        clear();
    }

    /** Liefert und löscht das Änderungs-Flag. */
    private void touch() {
        dirty = true;
        version++;
    }

    /** Ändert sich bei jeder Änderung (Client: Text neu vorbereiten). */
    public synchronized int version() {
        return version;
    }

    public synchronized boolean pollDirty() {
        boolean d = dirty;
        dirty = false;
        return d;
    }

    public synchronized void markDirty() {
        touch();
    }

    // ---------------- Lesen für die Anzeige ----------------

    public synchronized char charAt(int x, int y) {
        return text[y][x];
    }

    public synchronized int fgAt(int x, int y) {
        return fg[y][x];
    }

    public synchronized int bgAt(int x, int y) {
        return bg[y][x];
    }

    /** Farbe für die Anzeige; Graustufen, wenn der Bildschirm keine Farben kann. */
    public static int displayColor(int index, boolean color) {
        if (color) return PALETTE[index & 15];
        int argb = PALETTE[index & 15];
        int r = (argb >> 16) & 255, g = (argb >> 8) & 255, b = argb & 255;
        int lum = (r * 3 + g * 6 + b) / 10;
        int v = lum > 200 ? 0xF0 : lum > 128 ? 0x99 : lum > 60 ? 0x4C : 0x11;
        return 0xFF000000 | (v << 16) | (v << 8) | v;
    }

    // ---------------- Serialisierung ----------------

    /** Alles: Text und Pixelebene. */
    public synchronized void write(FriendlyByteBuf buf) {
        writeText(buf);
        buf.writeBoolean(pixels != null);
        if (pixels != null) pixels.write(buf);
    }

    public synchronized void read(FriendlyByteBuf buf) {
        readText(buf);
        if (buf.readBoolean()) {
            if (pixels == null) pixels = new PixelBuffer(1, 1, 1, 1);
            pixels.read(buf);
        } else {
            pixels = null;
        }
    }

    public synchronized void writeText(FriendlyByteBuf buf) {
        buf.writeVarInt(width);
        buf.writeVarInt(height);
        buf.writeVarInt(cursorX + 1);
        buf.writeVarInt(cursorY + 1);
        buf.writeBoolean(cursorBlink);
        buf.writeBoolean(color);
        buf.writeByte(curFg);
        for (int y = 0; y < height; y++) {
            buf.writeUtf(new String(text[y]), 4096);
            byte[] colors = new byte[width];
            for (int x = 0; x < width; x++) colors[x] = (byte) ((fg[y][x] << 4) | (bg[y][x] & 15));
            buf.writeByteArray(colors);
        }
    }

    public synchronized void readText(FriendlyByteBuf buf) {
        int w = buf.readVarInt(), h = buf.readVarInt();
        if (w != width || h != height || text == null) {
            width = w;
            height = h;
            text = new char[h][w];
            fg = new byte[h][w];
            bg = new byte[h][w];
        }
        cursorX = buf.readVarInt() - 1;
        cursorY = buf.readVarInt() - 1;
        cursorBlink = buf.readBoolean();
        color = buf.readBoolean();
        curFg = buf.readByte();
        for (int y = 0; y < h; y++) {
            String line = buf.readUtf(4096);
            byte[] colors = buf.readByteArray(4096);
            for (int x = 0; x < w; x++) {
                text[y][x] = x < line.length() ? line.charAt(x) : ' ';
                int c = x < colors.length ? colors[x] & 0xFF : 0x0F;
                fg[y][x] = (byte) (c >> 4);
                bg[y][x] = (byte) (c & 15);
            }
        }
        touch();
    }

    /** Kompakte Textform für NBT (Zeilen + Farben als Hex). */
    public synchronized String toSaveString() {
        StringBuilder sb = new StringBuilder();
        sb.append(width).append(',').append(height).append(',').append(color ? 1 : 0).append('\n');
        for (int y = 0; y < height; y++) {
            sb.append(text[y]).append('\n');
            for (int x = 0; x < width; x++) sb.append(Character.forDigit(fg[y][x], 16)).append(Character.forDigit(bg[y][x], 16));
            sb.append('\n');
        }
        return sb.toString();
    }

    public synchronized void fromSaveString(String s) {
        try {
            String[] lines = s.split("\n", -1);
            String[] head = lines[0].split(",");
            int w = Integer.parseInt(head[0]), h = Integer.parseInt(head[1]);
            color = head[2].equals("1");
            width = w;
            height = h;
            text = new char[h][w];
            fg = new byte[h][w];
            bg = new byte[h][w];
            for (int y = 0; y < h; y++) {
                String t = lines[1 + y * 2], c = lines[2 + y * 2];
                for (int x = 0; x < w; x++) {
                    text[y][x] = x < t.length() ? t.charAt(x) : ' ';
                    fg[y][x] = (byte) Character.digit(c.charAt(x * 2), 16);
                    bg[y][x] = (byte) Character.digit(c.charAt(x * 2 + 1), 16);
                }
            }
            touch();
        } catch (RuntimeException e) {
            resize(width, height);
        }
    }
}
