package de.marcel1853.crazypc.music;

import it.unimi.dsi.fastutil.floats.FloatConsumer;

import java.io.IOException;

/**
 * Klangregler einer Musikquelle, je 0–100: Lautstärke (100 = voll), Bass und Höhen (50 = neutral), dazu die Stufe des
 * Subwoofers (0–3). Im Betrieb änderbar. Gerechnet wird in {@link ToneFilter}.
 */
public final class Tone {
    public static final int NEUTRAL = 50, FULL = 100;
    /** So viel dB machen Bass und Höhen am Anschlag aus, und so viel legt der Subwoofer je Stufe unten drauf. */
    private static final float RANGE_DB = 8;
    private static final float[] SUB_DB = {0, 3, 4.5f, 6};
    /** Radios sind klein und spielen etwa 4 dB leiser als eine Box. */
    private static final float SMALL = 0.63f;
    public volatile boolean small;
    public volatile int volume = FULL, bass = NEUTRAL, treble = NEUTRAL, sub;
    /** So viel dB lauter vor dem Begrenzer: leise Stellen werden lauter, laute verzerren nicht. Setzt {@link SoundGroup}. */
    public volatile int boost;
    static final int MAX_BOOST = 15;

    public void reset() {
        volume = FULL;
        bass = treble = NEUTRAL;
        sub = 0;
    }

    /** Alle Regler in einer Zahl (für das Netzwerkpaket). */
    public int pack() {
        return volume | bass << 7 | treble << 14 | sub << 21 | (small ? 1 << 23 : 0) | boost << 24;
    }

    public void unpack(int v) {
        volume = Math.min(FULL, v & 127);
        bass = Math.min(100, v >> 7 & 127);
        treble = Math.min(100, v >> 14 & 127);
        sub = v >> 21 & 3;
        small = (v >> 23 & 1) != 0;
        boost = v >> 24 & MAX_BOOST;
    }

    public static Tone of(int packed) {
        Tone t = new Tone();
        t.unpack(packed);
        return t;
    }

    /** Lautstärke als Faktor; quadratisch, weil das Ohr so gleichmäßige Schritte hört. */
    public float gain() {
        float v = volume / 100f;
        return v * v * (small ? SMALL : 1);
    }

    float bassDb() {
        return (bass - NEUTRAL) / 50f * RANGE_DB + SUB_DB[sub];
    }

    float trebleDb() {
        return (treble - NEUTRAL) / 50f * RANGE_DB;
    }

    /** Klang anwenden, Ergebnis ist mono. withVolume false = Lautstärke regelt jemand anders (Client: Minecraft selbst). */
    public PcmSources.Source apply(PcmSources.Source in, boolean withVolume) {
        ToneFilter f = new ToneFilter(this, in.rate(), withVolume);
        int ch = Math.max(1, in.channels());
        float[] sum = {0};
        int[] got = {0};
        return new PcmSources.Source() {
            public int channels() { return 1; }

            public float rate() { return in.rate(); }

            public boolean next(FloatConsumer out) throws IOException {
                f.settings();
                return in.next(v -> {
                    sum[0] += v;
                    if (++got[0] < ch) return;
                    float mono = sum[0] / ch;
                    sum[0] = got[0] = 0;
                    out.accept(f.next(mono));
                });
            }

            public void close() throws IOException { in.close(); }
        };
    }
}
