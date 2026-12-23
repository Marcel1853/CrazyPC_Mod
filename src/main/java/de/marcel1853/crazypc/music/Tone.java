package de.marcel1853.crazypc.music;

import it.unimi.dsi.fastutil.floats.FloatConsumer;

import java.io.IOException;

/** Klangregler einer Musikquelle, je 0–100: Lautstärke (100 = voll), Bass und Höhen (50 = neutral). Im Betrieb änderbar. */
public final class Tone {
    public static final int NEUTRAL = 50, FULL = 100;
    public volatile int volume = FULL, bass = NEUTRAL, treble = NEUTRAL;

    public void reset() {
        volume = FULL;
        bass = treble = NEUTRAL;
    }

    /** Alle Regler in einer Zahl (für das Netzwerkpaket). */
    public int pack() {
        return volume | bass << 7 | treble << 14;
    }

    public void unpack(int v) {
        volume = Math.min(FULL, v & 127);
        bass = Math.min(100, v >> 7 & 127);
        treble = Math.min(100, v >> 14 & 127);
    }

    public static Tone of(int packed) {
        Tone t = new Tone();
        t.unpack(packed);
        return t;
    }

    /** Lautstärke als Faktor; quadratisch, weil das Ohr so gleichmäßige Schritte hört. */
    public float gain() {
        float v = volume / 100f;
        return v * v;
    }

    /** ±12 dB: 0 → ×0,25, 50 → ×1, 100 → ×4. */
    private static float shelf(int v) {
        return (float) Math.pow(4, (v - NEUTRAL) / 50.0);
    }

    /**
     * Klang anwenden. subwoofer 0 = Box: Bass und Höhen; 1–3 = Subwoofer mit dieser Stufe: nur Tiefen, der Bassregler
     * macht sie lauter oder leiser. withVolume false = Lautstärke regelt jemand anders (Client: Minecraft selbst).
     */
    public PcmSources.Source apply(PcmSources.Source in, int subwoofer, boolean withVolume) {
        PcmSources.Source s = PcmSources.lowPass(in, subwoofer);
        int ch = Math.max(1, s.channels());
        float kLow = k(200, s.rate()), kHigh = k(3000, s.rate());
        float[] low = new float[ch], mid = new float[ch];
        int[] n = {0};
        return new PcmSources.Source() {
            public int channels() { return s.channels(); }

            public float rate() { return s.rate(); }

            public boolean next(FloatConsumer out) throws IOException {
                float vol = withVolume ? gain() : 1, b = subwoofer > 0 ? bass / 50f : shelf(bass) - 1, t = shelf(treble) - 1;
                return s.next(v -> {
                    int c = n[0];
                    n[0] = (c + 1) % ch;
                    float r;
                    if (subwoofer > 0) r = v * b;
                    else {
                        low[c] += kLow * (v - low[c]);
                        mid[c] += kHigh * (v - mid[c]);
                        r = v + low[c] * b + (v - mid[c]) * t;
                    }
                    out.accept(limit(r) * vol);
                });
            }

            public void close() throws IOException { s.close(); }
        };
    }

    private static float k(double hz, float rate) {
        return (float) (1 - Math.exp(-2 * Math.PI * hz / rate));
    }

    /** Weich begrenzen, damit angehobener Bass nicht kratzt. */
    private static float limit(float v) {
        float a = Math.abs(v);
        return a <= 0.9f ? v : Math.copySign(0.9f + 0.1f * (float) Math.tanh((a - 0.9f) / 0.1f), v);
    }
}
