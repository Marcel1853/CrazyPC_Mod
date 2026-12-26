package de.marcel1853.crazypc.microphone;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Welche Stimme kommt aus welcher Box? Die Mikrofone legen hier zweimal je Sekunde eine Momentaufnahme ab, der
 * Sprach-Thread liest nur diese und fasst die Welt selbst nicht an.
 */
public final class MicSound {
    /** Wer so nah beim Sprecher steht, hört ihn direkt; aus der Box käme er doppelt. */
    public static final int DIRECT = 8;
    private static final Map<MicrophoneBlockEntity, Live> LIVE = new ConcurrentHashMap<>();

    private MicSound() {
    }

    /** Eine Box: Mitte, Hörweite und Lautstärke (1 = unverändert). */
    public record Box(Vec3 pos, int range, float gain) {
    }

    /** Ein bereites Mikrofon; self = der Sprecher hört sich selbst mit. */
    public record Live(MicrophoneBlockEntity mic, UUID channel, ServerLevel level, Vec3 pos, int range, boolean self, List<Box> boxes, List<ServerPlayer> players) {
    }

    static void put(Live l) {
        LIVE.put(l.mic(), l);
    }

    static void remove(MicrophoneBlockEntity mic) {
        LIVE.remove(mic);
    }

    /** Das nächste bereite Mikrofon, das eine Stimme an dieser Stelle aufnimmt. */
    public static @Nullable Live find(Level level, Vec3 speaker) {
        Live best = null;
        double near = Double.MAX_VALUE;
        for (Live l : LIVE.values()) {
            double d = l.pos().distanceToSqr(speaker);
            if (l.level() != level || d > l.range() * l.range() || d >= near) continue;
            near = d;
            best = l;
        }
        return best;
    }

    /** Aus dieser Box hört der Zuhörer die Stimme, immer nur aus der lautesten; null = gar nicht. */
    public static @Nullable Box target(Live l, boolean speakerSelf, Vec3 speaker, Vec3 listener) {
        if (speakerSelf ? !l.self() : speaker.closerThan(listener, DIRECT)) return null;
        Box best = null;
        double loudest = 0;
        for (Box b : l.boxes()) {
            double loud = b.gain() * (1 - b.pos().distanceTo(listener) / b.range());
            if (loud <= loudest) continue;
            loudest = loud;
            best = b;
        }
        return best;
    }

    /** Stimme lauter oder leiser stellen; laute Stellen werden weich begrenzt statt hart abgeschnitten. */
    public static short[] amplify(short[] in, float gain) {
        short[] out = new short[in.length];
        for (int i = 0; i < in.length; i++) {
            float x = in[i] / 32768f * gain, a = Math.abs(x);
            if (a > 0.7f) x = Math.signum(x) * (0.7f + 0.28f * (float) Math.tanh((a - 0.7f) / 0.28f));
            out[i] = (short) Math.round(x * 32767);
        }
        return out;
    }
}
