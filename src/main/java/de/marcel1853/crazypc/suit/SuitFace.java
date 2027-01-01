package de.marcel1853.crazypc.suit;

import de.marcel1853.crazypc.computer.PixelBuffer;
import de.marcel1853.crazypc.computer.Terminal;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.robot.RobotFace;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static de.marcel1853.crazypc.Lang.tr;

/**
 * Gesicht auf dem Bildschirmhelm: ein fertiges (nur der Name, gezeichnet und bewegt wird es im Client) oder eigene Bilder.
 * Eigene Bilder gehen einmal komplett an die Spieler in der Nähe und laufen dort von selbst; so kostet Bewegung kein Netzwerk.
 */
public record SuitFace(String name, List<String> frames, int ticks, List<Integer> colors) {
    public static final int WIDTH = 36, HEIGHT = 28, MAX_FRAMES = 16;
    public static final List<String> NAMES = List.of("normal", "happy", "angry", "tired", "scared", "heart", "error", "off");
    public static final SuitFace AUTO = named("auto");
    private static final String DIGITS = "0123456789abcdef";

    public static final StreamCodec<ByteBuf, SuitFace> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(16), SuitFace::name,
            ByteBufCodecs.stringUtf8(WIDTH * HEIGHT).apply(ByteBufCodecs.list(MAX_FRAMES)), SuitFace::frames, ByteBufCodecs.VAR_INT, SuitFace::ticks,
            ByteBufCodecs.INT.apply(ByteBufCodecs.list(16)), SuitFace::colors, SuitFace::new);

    static SuitFace named(String name) {
        return new SuitFace(name, List.of(), 0, List.of());
    }

    static SuitFace check(String name) {
        if (!name.equals("auto") && !NAMES.contains(name)) throw new LuaError(tr("Dieses Gesicht gibt es nicht: ") + name + " (auto, " + String.join(", ", NAMES) + ")");
        return name.equals("auto") ? AUTO : named(name);
    }

    /** Eigenes Bild oder mehrere nacheinander; ticks = Dauer eines Bildes. */
    static SuitFace own(List<LuaTable> images, int ticks, @Nullable LuaTable colors) {
        if (images.isEmpty() || images.size() > MAX_FRAMES) throw new LuaError(tr("Eine Animation hat 1 bis 16 Bilder"));
        List<String> frames = new ArrayList<>();
        for (LuaTable t : images) frames.add(frame(t));
        Integer[] palette = new Integer[16];
        for (int i = 0; i < 16; i++) palette[i] = colors != null && colors.get(DIGITS.substring(i, i + 1)) instanceof Number n ? 0xFF000000 | n.intValue() & 0xFFFFFF : Terminal.PALETTE[i];
        return new SuitFace("own", List.copyOf(frames), Math.max(1, ticks), List.of(palette));
    }

    /** Zeilen mit Ziffern 0–f oder ein Bild aus paintutils. Bis 18 × 14 Punkte wird es doppelt so groß gezeigt. */
    private static String frame(LuaTable rows) {
        int h = rows.length(), w = 1;
        String[] lines = new String[h];
        for (int y = 0; y < h && y <= HEIGHT; y++) {
            lines[y] = RobotFace.line(rows.get(y + 1), WIDTH);
            w = Math.max(w, lines[y].length());
        }
        if (h == 0 || h > HEIGHT || w > WIDTH) throw new LuaError(tr("Ein Gesicht hat höchstens 36 × 28 Punkte"));
        int k = w <= WIDTH / 2 && h <= HEIGHT / 2 ? 2 : 1, left = (WIDTH - w * k) / 2, top = (HEIGHT - h * k) / 2;
        char[] px = new char[WIDTH * HEIGHT];
        Arrays.fill(px, ' ');
        for (int y = 0; y < h * k; y++)
            for (int x = 0; x < lines[y / k].length() * k; x++) {
                char c = Character.toLowerCase(lines[y / k].charAt(x / k));
                if (DIGITS.indexOf(c) >= 0) px[(top + y) * WIDTH + left + x] = c;
            }
        return new String(px);
    }

    /** Eigene Bilder für die Anzeige auf dem Client; unvollständige Daten geben nichts. */
    public List<PixelBuffer> images() {
        List<PixelBuffer> out = new ArrayList<>();
        if (colors.size() == 16) for (String f : frames) if (f.length() == WIDTH * HEIGHT) {
            PixelBuffer p = new PixelBuffer(WIDTH, HEIGHT, 1, 1);
            for (int i = 0; i < 16; i++) p.setPaletteColor(i, colors.get(i));
            for (int i = 0; i < f.length(); i++) if (DIGITS.indexOf(f.charAt(i)) >= 0) p.set(i % WIDTH, i / WIDTH, DIGITS.indexOf(f.charAt(i)));
            out.add(p);
        }
        return out;
    }
}
