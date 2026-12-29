package de.marcel1853.crazypc.computer;

import net.minecraft.network.FriendlyByteBuf;

/** Text eines {@link Terminal} fürs Netzwerk und zum Speichern. Aufrufe nur mit gesperrtem Terminal. */
final class TerminalData {
    private TerminalData() {
    }

    static void write(Terminal t, FriendlyByteBuf buf) {
        buf.writeVarInt(t.width);
        buf.writeVarInt(t.height);
        buf.writeVarInt(t.cursorX + 1);
        buf.writeVarInt(t.cursorY + 1);
        buf.writeBoolean(t.cursorBlink);
        buf.writeBoolean(t.color);
        buf.writeByte(t.curFg);
        for (int y = 0; y < t.height; y++) {
            buf.writeUtf(new String(t.text[y]), 4096);
            byte[] colors = new byte[t.width];
            for (int x = 0; x < t.width; x++) colors[x] = (byte) ((t.fg[y][x] << 4) | (t.bg[y][x] & 15));
            buf.writeByteArray(colors);
        }
    }

    static void read(Terminal t, FriendlyByteBuf buf) {
        int w = buf.readVarInt(), h = buf.readVarInt();
        if (w != t.width || h != t.height || t.text == null) {
            t.width = w;
            t.height = h;
            t.text = new char[h][w];
            t.fg = new byte[h][w];
            t.bg = new byte[h][w];
        }
        t.cursorX = buf.readVarInt() - 1;
        t.cursorY = buf.readVarInt() - 1;
        t.cursorBlink = buf.readBoolean();
        t.color = buf.readBoolean();
        t.curFg = buf.readByte();
        for (int y = 0; y < h; y++) {
            String line = buf.readUtf(4096);
            byte[] colors = buf.readByteArray(4096);
            for (int x = 0; x < w; x++) {
                t.text[y][x] = x < line.length() ? line.charAt(x) : ' ';
                int c = x < colors.length ? colors[x] & 0xFF : 0x0F;
                t.fg[y][x] = (byte) (c >> 4);
                t.bg[y][x] = (byte) (c & 15);
            }
        }
        t.touch();
    }

    /** Kompakte Textform für NBT (Zeilen + Farben als Hex). */
    static String save(Terminal t) {
        StringBuilder sb = new StringBuilder();
        sb.append(t.width).append(',').append(t.height).append(',').append(t.color ? 1 : 0).append('\n');
        for (int y = 0; y < t.height; y++) {
            sb.append(t.text[y]).append('\n');
            for (int x = 0; x < t.width; x++) sb.append(Character.forDigit(t.fg[y][x], 16)).append(Character.forDigit(t.bg[y][x], 16));
            sb.append('\n');
        }
        return sb.toString();
    }

    static void load(Terminal t, String s) {
        try {
            String[] lines = s.split("\n", -1);
            String[] head = lines[0].split(",");
            int w = Integer.parseInt(head[0]), h = Integer.parseInt(head[1]);
            t.color = head[2].equals("1");
            t.width = w;
            t.height = h;
            t.text = new char[h][w];
            t.fg = new byte[h][w];
            t.bg = new byte[h][w];
            for (int y = 0; y < h; y++) {
                String line = lines[1 + y * 2], c = lines[2 + y * 2];
                for (int x = 0; x < w; x++) {
                    t.text[y][x] = x < line.length() ? line.charAt(x) : ' ';
                    t.fg[y][x] = (byte) Character.digit(c.charAt(x * 2), 16);
                    t.bg[y][x] = (byte) Character.digit(c.charAt(x * 2 + 1), 16);
                }
            }
            t.touch();
        } catch (RuntimeException e) {
            t.resize(t.width, t.height);
        }
    }
}
