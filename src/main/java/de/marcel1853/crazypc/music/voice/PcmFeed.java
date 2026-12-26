package de.marcel1853.crazypc.music.voice;

import de.marcel1853.crazypc.music.PcmSources;
import it.unimi.dsi.fastutil.floats.FloatArrayList;

import java.util.function.Supplier;

/**
 * Liefert dem Voice-Chat alle 20 ms 960 Samples (48 kHz mono): mischt die Kanäle und rechnet die Abtastrate
 * mit weichen Kurven um. null = Lied zu Ende. Läuft auf dem Audio-Thread von Simple Voice Chat.
 */
public final class PcmFeed implements Supplier<short[]> {
    public static final int RATE = 48000, FRAME = 960;

    private final PcmSources.Source src;
    private final double step;
    private final FloatArrayList mono = new FloatArrayList();
    private double pos;
    private float sum;
    private int got;
    private boolean ended;
    private volatile boolean closed;

    private final float scale;

    public PcmFeed(PcmSources.Source src) {
        this(src, 1);
    }

    /** scale unter 1 lässt Luft nach oben, wenn der Ton danach noch bearbeitet wird. */
    PcmFeed(PcmSources.Source src, float scale) {
        this.src = src;
        this.scale = scale;
        this.step = src.rate() / RATE;
    }

    @Override
    public synchronized short[] get() {
        if (closed) return null;
        short[] out = new short[FRAME];
        int ch = Math.max(1, src.channels());
        for (int i = 0; i < FRAME; i++) {
            while (!ended && (int) pos + 2 >= mono.size()) {
                try {
                    ended = !src.next(v -> {
                        sum += v;
                        if (++got < ch) return;
                        mono.add(sum / ch);
                        sum = 0;
                        got = 0;
                    });
                } catch (Exception e) {
                    ended = true;
                }
            }
            int k = (int) pos;
            if (k + 1 >= mono.size()) {
                if (i == 0) return null;   // Ende
                break;
            }
            float t = (float) (pos - k);
            float v = curve(mono.getFloat(Math.max(0, k - 1)), mono.getFloat(k), mono.getFloat(k + 1), mono.getFloat(Math.min(k + 2, mono.size() - 1)), t);
            out[i] = (short) Math.max(-32768, Math.min(32767, Math.round(v * scale * 32767)));
            pos += step;
        }
        int drop = (int) pos - 2;   // verbrauchte Samples vorn abschneiden
        if (drop > 4096) {
            mono.removeElements(0, drop);
            pos -= drop;
        }
        return out;
    }

    /** Hermite-Kurve durch vier Nachbarn: klingt in den Höhen klarer als gerade Linien. */
    private static float curve(float a, float b, float c, float d, float t) {
        float m0 = (c - a) / 2, m1 = (d - b) / 2, e = b - c;
        return ((2 * e + m0 + m1) * t - 3 * e - 2 * m0 - m1) * t * t + m0 * t + b;
    }

    public synchronized void close() {
        if (closed) return;
        closed = true;
        try {
            src.close();
        } catch (Exception ignored) {
        }
    }
}
