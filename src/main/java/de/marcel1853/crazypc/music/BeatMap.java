package de.marcel1853.crazypc.music;

import net.minecraft.util.Util;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Wann schlägt der Bass? Einmal je Lied im Hintergrund ausgerechnet: alle 50 ms ein Wert von 0 bis 15, zwei je Byte. Ein
 * Lied von vier Minuten braucht so 2,4 KB. Danach bewegt der Client die Membranen selbst, der Server hat nichts zu tun.
 */
public final class BeatMap {
    public static final int STEP_MS = 50;
    /** Datei lässt sich hier nicht lesen (OGG auf reinem Server): Die Membranen wippen dann in einem festen Takt. */
    private static final byte[] UNKNOWN = {0};
    private static final int KEEP = 32, MAX_BYTES = 128 * 1024;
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

    /** Liest die ganze Quelle: tiefe Töne herausfiltern, Spitze je Abschnitt, dann nur die Anschläge stark werten. */
    public static byte[] compute(PcmSources.Source src) throws java.io.IOException {
        var peaks = new it.unimi.dsi.fastutil.floats.FloatArrayList();
        int step = Math.max(1, Math.round(src.rate() * STEP_MS / 1000f)) * Math.max(1, src.channels());
        float k = (float) (1 - Math.exp(-2 * Math.PI * 130 / (src.rate() * Math.max(1, src.channels()))));
        float[] v = new float[3];   // zwei Tiefpässe hintereinander und die Spitze
        int[] n = {0};
        try (src) {
            while (peaks.size() < MAX_BYTES * 2 && src.next(x -> {
                v[0] += (x - v[0]) * k;
                v[1] += (v[0] - v[1]) * k;
                v[2] = Math.max(v[2], Math.abs(v[1]));
                if (++n[0] < step) return;
                peaks.add(v[2]);
                v[2] = 0;
                n[0] = 0;
            })) {
            }
        }
        float loudest = 0, ref = 0, slow = 0;
        for (float p : peaks) loudest = Math.max(loudest, p);
        byte[] out = new byte[Math.max(2, (peaks.size() + 1) / 2)];
        for (int i = 0; i < Math.min(peaks.size(), out.length * 2); i++) {
            float p = peaks.getFloat(i);
            ref = Math.max(p, Math.max(ref * 0.99f, loudest * 0.08f));   // leise Stellen dürfen sich auch bewegen, aber kein Rauschen
            float level = ref <= 1e-4f ? 0 : p / ref;
            slow += (level - slow) * 0.15f;
            int q = Math.clamp(Math.round(15 * (0.3f * level + 1.1f * Math.max(0, level - 0.8f * slow))), 0, 15);
            out[i / 2] |= (byte) (i % 2 == 0 ? q : q << 4);
        }
        return out;
    }

    /** Auslenkung 0–1 an der Stelle ms des Lieds, mit Übergang zwischen den Werten. */
    public static float level(byte[] map, long ms) {
        if (ms < 0) return 0;
        if (map.length < 2) return (float) Math.pow(1 - ms % 500 / 500f, 3) * 0.7f;
        long i = ms / STEP_MS;
        float f = ms % STEP_MS / (float) STEP_MS;
        return (at(map, i) * (1 - f) + at(map, i + 1) * f) / 15f;
    }

    private static int at(byte[] map, long i) {
        return i / 2 >= map.length ? 0 : map[(int) (i / 2)] >> (i % 2 == 0 ? 0 : 4) & 15;
    }
}
