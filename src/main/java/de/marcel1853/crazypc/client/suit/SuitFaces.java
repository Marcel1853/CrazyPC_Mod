package de.marcel1853.crazypc.client.suit;

import de.marcel1853.crazypc.client.PixelTextures;
import de.marcel1853.crazypc.computer.PixelBuffer;
import de.marcel1853.crazypc.suit.SuitFace;
import net.minecraft.resources.ResourceLocation;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Gesichter der Bildschirmhelme: die fertigen samt Bewegung und die eigenen aus Programmen. Nur im Render-Thread. */
final class SuitFaces {
    /** Bild und Dauer in Ticks. */
    private record Frame(PixelBuffer image, int ticks) {
    }

    private record Film(List<Frame> frames, int length) {
        static Film of(List<Frame> f) {
            return new Film(f, f.stream().mapToInt(Frame::ticks).sum());
        }

        PixelBuffer at(float time) {
            float t = time % length;
            for (Frame f : frames) if ((t -= f.ticks) < 0) return f.image;
            return frames.getLast().image;
        }
    }

    private static final int W = SuitFace.WIDTH / 2, H = SuitFace.HEIGHT / 2;
    private static final Map<String, Film> READY = new HashMap<>();
    /** Spieler → Film. */
    private static final Map<Integer, Film> SHOWN = new HashMap<>();

    private SuitFaces() {
    }

    static void set(int player, SuitFace f) {
        if (f.frames().isEmpty()) SHOWN.put(player, ready(f.name()));
        else {
            List<Frame> frames = f.images().stream().map(i -> new Frame(i, Math.max(1, f.ticks()))).toList();
            if (!frames.isEmpty()) SHOWN.put(player, Film.of(frames));
        }
    }

    static void clear() {
        SHOWN.clear();
    }

    /** Textur für diesen Augenblick; ohne Meldung vom Server das normale Gesicht. */
    static ResourceLocation texture(int player, float time) {
        @Nullable Film f = SHOWN.get(player);
        return PixelTextures.get((f == null ? ready("normal") : f).at(time + player * 7), true);
    }

    // ------------------------------------------------------------------ Fertige Gesichter, 18 × 14 Punkte

    private static final String[] EYES = {"", "", "", "...##........##...", "..####......####..", "..####......####..", "..####......####..", "...##........##..."};
    private static final String[] BLINK = {"", "", "", "", "", "..####......####..", "", ""};
    private static final String[] SMILE = {"", "", "......#....#......", ".......####......."};
    private static final String[] HAPPY = {"", "", "", "...##........##...", "..#..#......#..#..", ".#....#....#....#.", "", "", "...############...", "....##########....", ".....########.....", ".......####......."};
    private static final String[] ANGRY = {"", "", ".##............##.", "..###........###..", "...###......###...", "...###......###...", "....##......##....", "", "", ".....########.....", "....#.#.##.#.#....", "...##.......##...."};
    private static final String[] HEARTS = {"", "", ".##.##.....##.##..", "#######...#######.", "#######...#######.", ".#####.....#####..", "..###.......###...", "...#.........#....", "", "......#....#......", ".......####......."};
    private static final String[] HEARTS_SMALL = {"", "", "", ".##.##.....##.##..", ".#####.....#####..", "..###.......###...", "...#.........#....", "", "", "......#....#......", ".......####......."};
    private static final String[] SCARED = {"", "", "..####......####..", ".#....#....#....#.", ".#.##.#....#.##.#.", ".#.##.#....#.##.#.", ".#....#....#....#.", "..####......####..", "", "", ".....#..##..#.....", "....#.##..##.#...."};
    private static final String[] ERROR = {"", "", "..#...#....#...#..", "...#.#......#.#...", "....#........#....", "...#.#......#.#...", "..#...#....#...#..", "", "", "......######......", ".....#......#....."};
    private static final String[] TIRED = {"", "", "", "", "..####......####..", "..####......####..", "", "", "", "", ".......####......."};
    private static final String[] ASLEEP = {"", "............###...", "..............#...", ".............#....", "............###...", "..####......####..", "", "", "", "", "........##........"};

    private static Film ready(String name) {
        return READY.computeIfAbsent(name, SuitFaces::draw);
    }

    private static Film draw(String name) {
        List<Frame> f = new ArrayList<>();
        switch (name) {
            case "happy" -> {
                f.add(frame(HAPPY, 0x7CFFA0, 0, 0, 8));
                f.add(frame(HAPPY, 0x7CFFA0, 0, 1, 8));
            }
            case "angry" -> {
                f.add(frame(ANGRY, 0xFF4858, 0, 0, 12));
                f.add(frame(ANGRY, 0xFF4858, 1, 0, 2));
                f.add(frame(ANGRY, 0xFF8058, 0, 0, 2));
                f.add(frame(ANGRY, 0xFF4858, -1, 0, 2));
            }
            case "tired" -> {
                f.add(frame(TIRED, 0x6C86C8, 0, 0, 50));
                f.add(frame(ASLEEP, 0x6C86C8, 0, 0, 14));
                f.add(frame(ASLEEP, 0x6C86C8, 0, -1, 14));
            }
            case "scared" -> {
                f.add(frame(SCARED, 0xFFE07C, 0, 0, 2));
                f.add(frame(SCARED, 0xFFE07C, 1, 0, 2));
            }
            case "heart" -> {
                f.add(frame(HEARTS, 0xFF68B0, 0, 0, 10));
                f.add(frame(HEARTS_SMALL, 0xFF68B0, 0, 0, 6));
            }
            case "error" -> {
                f.add(frame(ERROR, 0xFF5050, 0, 0, 14));
                f.add(frame(ERROR, 0x802020, 0, 0, 6));
            }
            case "off" -> f.add(frame(new String[0], 0, 0, 0, 100));
            default -> {
                f.add(frame(join(EYES, SMILE), -1, 0, 0, 70));
                f.add(frame(join(BLINK, SMILE), -1, 0, 0, 3));
                f.add(frame(join(EYES, SMILE), -1, 0, 0, 40));
                f.add(frame(join(EYES, SMILE), -1, 1, 0, 25));
                f.add(frame(join(BLINK, SMILE), -1, 0, 0, 3));
            }
        }
        return Film.of(f);
    }

    private static String[] join(String[] a, String[] b) {
        String[] out = java.util.Arrays.copyOf(a, a.length + b.length);
        System.arraycopy(b, 0, out, a.length, b.length);
        return out;
    }

    /** color −1 = Verlauf von Blau nach Violett wie die Leuchtlinien; dx, dy verschieben das Bild. */
    private static Frame frame(String[] rows, int color, int dx, int dy, int ticks) {
        PixelBuffer p = new PixelBuffer(SuitFace.WIDTH, SuitFace.HEIGHT, 1, 1);
        for (int i = 0; i < 16; i++) p.setPaletteColor(i, 0xFF000000 | (color >= 0 ? color : mix(0x7CC8FF, 0xB79BFF, i / 15f)));
        for (int y = 0; y < rows.length; y++)
            for (int x = 0; x < rows[y].length(); x++) {
                if (rows[y].charAt(x) != '#') continue;
                int px = (x + dx) * 2, py = (y + dy) * 2;
                if (px < 0 || py < 0 || px >= W * 2 || py >= H * 2) continue;
                for (int i = 0; i < 4; i++) p.set(px + i % 2, py + i / 2, x * 15 / (W - 1));
            }
        return new Frame(p, ticks);
    }

    private static int mix(int a, int b, float t) {
        int out = 0;
        for (int s = 0; s <= 16; s += 8) out |= Math.round((a >> s & 255) * (1 - t) + (b >> s & 255) * t) << s;
        return out;
    }
}
