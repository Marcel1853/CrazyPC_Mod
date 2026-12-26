package de.marcel1853.crazypc.music;

import it.unimi.dsi.fastutil.floats.FloatArrayList;
import net.minecraft.util.Util;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Wann schlagen Bass, Mitten und Höhen? Einmal je Lied im Hintergrund ausgerechnet: alle 50 ms je Tonlage ein Wert von 0
 * bis 15, zwei je Byte, eine Tonlage hinter der anderen. Ein Lied von vier Minuten braucht so 7,2 KB. Danach bewegt der Client die Membranen selbst, der Server hat nichts zu tun.
 */
public final class BeatMap {
    public static final int STEP_MS = 50;
    public static final int BASS = 0, MID = 1, HIGH = 2, BANDS = 3;
    /** Größte Karte (gut zwei Stunden Musik); was danach kommt, bewegt nichts mehr. */
    public static final int MAX_MAP = 240 * 1024;
    /** Datei lässt sich hier nicht lesen (OGG auf reinem Server): Die Membranen wippen dann in einem festen Takt. */
    private static final byte[] UNKNOWN = {0};
    private static final int KEEP = 32, MAX_BYTES = MAX_MAP / BANDS;
    private static final Map<String, CompletableFuture<byte[]>> CACHE = Collections.synchronizedMap(new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, CompletableFuture<byte[]>> e) {
            return size() > KEEP;
        }
    });

    private BeatMap() {
    }

    /** Die Karte des Lieds oder null, solange sie noch gerechnet wird. */
    public static byte @Nullable [] get(MusicFiles.Track t) {
        return CACHE.computeIfAbsent(t.key(), k -> CompletableFuture.supplyAsync(() -> {
            try {
                return PcmSources.canDecode(t.path()) ? compute(PcmSources.open(t.path(), 0)) : UNKNOWN;
            } catch (Exception e) {
                return UNKNOWN;
            }
        }, Util.backgroundExecutor())).getNow(null);
    }

    /** Liest die ganze Quelle: in drei Tonlagen trennen, Spitze je Abschnitt, dann nur die Anschläge stark werten. */
    public static byte[] compute(PcmSources.Source src) throws java.io.IOException {
        int ch = Math.max(1, src.channels()), step = Math.max(1, Math.round(src.rate() * STEP_MS / 1000f));
        FloatArrayList[] peaks = {new FloatArrayList(), new FloatArrayList(), new FloatArrayList()};
        float deep = pass(130, src.rate()), low = pass(350, src.rate()), mid = pass(2500, src.rate()), high = pass(4000, src.rate());
        float[] v = new float[6], top = new float[BANDS];   // Filter: Bass (2), Mitten (2), Höhen (2)
        float[] sum = {0};
        int[] n = {0, 0};
        try (src) {
            while (peaks[0].size() < MAX_BYTES * 2 && src.next(x -> {
                sum[0] += x;
                if (++n[1] < ch) return;
                float m = sum[0] / ch;
                sum[0] = n[1] = 0;
                v[0] += (m - v[0]) * deep;
                v[1] += (v[0] - v[1]) * deep;
                v[2] += (m - v[2]) * mid;
                v[3] += (v[2] - v[3]) * low;
                v[4] += (m - v[4]) * high;
                float h = m - v[4];
                v[5] += (h - v[5]) * high;
                top[BASS] = Math.max(top[BASS], Math.abs(v[1]));
                top[MID] = Math.max(top[MID], Math.abs(v[2] - v[3]));
                top[HIGH] = Math.max(top[HIGH], Math.abs(h - v[5]));
                if (++n[0] < step) return;
                n[0] = 0;
                for (int b = 0; b < BANDS; b++) {
                    peaks[b].add(top[b]);
                    top[b] = 0;
                }
            })) {
            }
        }
        float all = 0;
        for (FloatArrayList l : peaks) for (float p : l) all = Math.max(all, p);
        int part = Math.max(2, (peaks[0].size() + 1) / 2);
        byte[] out = new byte[part * BANDS];
        for (int b = 0; b < BANDS; b++) hits(peaks[b], all * 0.01f, out, part * b, part);
        return out;
    }

    /** Anteil je Sample eines einfachen Tiefpasses. */
    private static float pass(float hz, float rate) {
        return (float) (1 - Math.exp(-2 * Math.PI * hz / rate));
    }

    /** Aus den Spitzen einer Tonlage die Auslenkungen machen; unter quiet ist es nur Rauschen. */
    private static void hits(FloatArrayList peaks, float quiet, byte[] out, int from, int part) {
        float loudest = 0, ref = 0, slow = 0;
        for (float p : peaks) loudest = Math.max(loudest, p);
        float least = Math.max(1e-4f, Math.max(quiet, loudest * 0.08f));   // leise Stellen dürfen sich auch bewegen
        for (int i = 0; i < Math.min(peaks.size(), part * 2); i++) {
            float p = peaks.getFloat(i);
            ref = Math.max(p, Math.max(ref * 0.99f, least));
            float level = p / ref;
            slow += (level - slow) * 0.15f;
            int q = Math.clamp(Math.round(15 * (0.3f * level + 1.1f * Math.max(0, level - 0.8f * slow))), 0, 15);
            out[from + i / 2] |= (byte) (i % 2 == 0 ? q : q << 4);
        }
    }

    /** Auslenkung 0–1 einer Tonlage an der Stelle ms des Lieds, mit Übergang zwischen den Werten. */
    public static float level(byte[] map, int band, long ms) {
        if (ms < 0) return 0;
        if (map.length < BANDS) {   // unbekanntes Lied: Bass auf den Schlag, Mitten dazwischen, Höhen doppelt so schnell
            long beat = band == HIGH ? 250 : 500, at = band == MID ? ms + 250 : ms;
            return (float) Math.pow(1 - at % beat / (float) beat, 3) * 0.7f;
        }
        long i = ms / STEP_MS;
        float f = ms % STEP_MS / (float) STEP_MS;
        return (at(map, band, i) * (1 - f) + at(map, band, i + 1) * f) / 15f;
    }

    private static int at(byte[] map, int band, long i) {
        int part = map.length / BANDS;
        return i / 2 >= part ? 0 : map[part * band + (int) (i / 2)] >> (i % 2 == 0 ? 0 : 4) & 15;
    }
}
