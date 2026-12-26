package de.marcel1853.crazypc.music;

/**
 * Rechnet die Klangregler aus {@link Tone} in den Ton: Rumpeln weg, Kuhschwanzfilter für Bass und Höhen, dann ein
 * vorausschauender Begrenzer. Der dreht vor lauten Stellen rechtzeitig leiser, statt sie abzuschneiden – so verzerrt nichts.
 */
public final class ToneFilter {
    static final float CEILING = 0.89f;
    /** So viel Pegel darf der Bassregler höchstens dazugeben. Darüber wird nur er kleiner, der Rest des Lieds bleibt laut. */
    private static final float BOOST = 0.55f;
    private static final double RUMBLE_HZ = 30, BASS_HZ = 110, TREBLE_HZ = 5000;

    private final Tone tone;
    private final float rate;
    private final boolean withVolume;
    private final Biquad rumble = new Biquad(), bass = new Biquad(), treble = new Biquad();
    private float bassDb = Float.NaN, trebleDb, pre = 1, volume, volumeGoal, boostPeak, drive = 1, driveGoal = 1;

    // Begrenzer: Der Ton läuft window Samples verzögert, so lange im Voraus ist die nötige Absenkung bekannt
    private final int window;
    private final float[] delay, gains;
    private final float[] low;      // Kandidaten fürs kleinste Verstärkungsmaß im Fenster, aufsteigend
    private final long[] lowAt;
    private int head, size;
    private long t;
    private float held = 1;
    private double gainSum;
    private final float release, ramp, boostFall;

    public ToneFilter(Tone tone, float rate, boolean withVolume) {
        this.tone = tone;
        this.rate = rate;
        this.withVolume = withVolume;
        window = Math.max(16, (int) (rate * 0.005f));
        delay = new float[window];
        gains = new float[window];
        java.util.Arrays.fill(gains, 1);
        gainSum = window;
        low = new float[window + 1];
        lowAt = new long[window + 1];
        release = (float) (1 - Math.exp(-1 / (0.25 * rate)));   // nach einer lauten Stelle in etwa 1/4 s zurück
        ramp = (float) (1 - Math.exp(-1 / (0.01 * rate)));      // Lautstärke gleitet, sonst knackst es beim Drehen
        boostFall = (float) Math.exp(-1 / (0.4 * rate));
        rumble.highPass(RUMBLE_HZ, rate);
        settings();
        drive = driveGoal;
    }

    /** Regler lesen; vor jedem Stück Musik aufrufen. */
    public void settings() {
        volumeGoal = withVolume ? tone.gain() : 1;
        driveGoal = (float) Math.pow(10, tone.boost / 20.0);
        float b = tone.bassDb(), h = tone.trebleDb();
        if (b == bassDb && h == trebleDb) return;
        bassDb = b;
        trebleDb = h;
        bass.shelf(BASS_HZ, rate, b, true);
        treble.shelf(TREBLE_HZ, rate, h, false);
        // Beim Anheben alles etwas leiser, damit der Begrenzer nicht dauernd arbeiten muss
        pre = (float) Math.pow(10, -(Math.max(0, b) * 0.12 + Math.max(0, h) * 0.08) / 20);
    }

    public float next(float in) {
        float dry = rumble.next(in * pre), boost = bass.next(dry) - dry;
        boostPeak = Math.max(Math.abs(boost), boostPeak * boostFall);
        if (bassDb > 0 && boostPeak > BOOST) boost *= BOOST / boostPeak;
        drive += (driveGoal - drive) * ramp;
        float v = treble.next(dry + boost) * drive;
        float a = Math.abs(v), need = a > CEILING ? CEILING / a : 1;
        // Kleinster Wert der letzten window Samples
        while (size > 0 && low[(head + size - 1) % low.length] >= need) size--;
        int end = (head + size++) % low.length;
        low[end] = need;
        lowAt[end] = t;
        if (lowAt[head] <= t - window) {
            head = (head + 1) % low.length;
            size--;
        }
        held = Math.min(low[head], held + (1 - held) * release);
        // Mittelwert darüber: gleitet genau rechtzeitig auf den nötigen Wert
        int i = (int) (t % window), oldest = (int) ((t + 1) % window);
        gainSum += held - gains[i];
        gains[i] = held;
        delay[i] = v;
        t++;
        volume += (volumeGoal - volume) * ramp;
        return Math.clamp(delay[oldest] * (float) (gainSum / window), -1f, 1f) * volume;
    }

    /** Filter zweiter Ordnung nach den üblichen Formeln aus R. Bristow-Johnsons „Audio EQ Cookbook“. */
    private static final class Biquad {
        private double b0 = 1, b1, b2, a1, a2, z1, z2;

        void highPass(double hz, double rate) {
            double w = 2 * Math.PI * hz / rate, c = Math.cos(w), al = Math.sin(w) / Math.sqrt(2);
            set((1 + c) / 2, -(1 + c), (1 + c) / 2, 1 + al, -2 * c, 1 - al);
        }

        void shelf(double hz, double rate, double db, boolean lowSide) {
            double g = Math.pow(10, db / 40), w = 2 * Math.PI * Math.min(hz, rate * 0.45) / rate;
            double c = lowSide ? Math.cos(w) : -Math.cos(w), r = Math.sqrt(2 * g) * Math.sin(w), s = lowSide ? 1 : -1;
            set(g * (g + 1 - (g - 1) * c + r), s * 2 * g * (g - 1 - (g + 1) * c), g * (g + 1 - (g - 1) * c - r),
                    g + 1 + (g - 1) * c + r, s * -2 * (g - 1 + (g + 1) * c), g + 1 + (g - 1) * c - r);
        }

        private void set(double b0, double b1, double b2, double a0, double a1, double a2) {
            this.b0 = b0 / a0;
            this.b1 = b1 / a0;
            this.b2 = b2 / a0;
            this.a1 = a1 / a0;
            this.a2 = a2 / a0;
        }

        float next(float x) {
            double y = b0 * x + z1;
            z1 = b1 * x - a1 * y + z2;
            z2 = b2 * x - a2 * y;
            return (float) y;
        }
    }
}
