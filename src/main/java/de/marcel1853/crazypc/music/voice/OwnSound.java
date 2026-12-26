package de.marcel1853.crazypc.music.voice;

import de.marcel1853.crazypc.config.SoundSettings;
import de.marcel1853.crazypc.music.Tone;
import de.marcel1853.crazypc.music.ToneFilter;
import de.maxhenkel.voicechat.api.events.ClientReceiveSoundEvent;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Client: legt die eigenen Regler aus {@link SoundSettings} auf Musik, die über Simple Voice Chat kommt. Unsere Kanäle
 * erkennt er am Anfang ihrer Kennung; Stimmen und Kanäle anderer Mods bleiben unberührt.
 */
public final class OwnSound {
    private static final long MARK = 0x4372617A79504301L;   // „CrazyPC“
    private static final int KEEP = 16;

    private record Voice(Tone tone, ToneFilter filter) {
    }

    private static final Map<UUID, Voice> VOICES = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<UUID, Voice> e) {
            return size() > KEEP;
        }
    };

    private OwnSound() {
    }

    static UUID channel() {
        return new UUID(MARK, UUID.randomUUID().getLeastSignificantBits());
    }

    static void receive(ClientReceiveSoundEvent.LocationalSound e) {
        if (e.getId() == null || e.getId().getMostSignificantBits() != MARK) return;
        short[] in = e.getRawAudio();
        if (in == null || in.length == 0) return;
        if (SoundSettings.neutral()) forget(e.getId());
        else e.setRawAudio(apply(e.getId(), in, SoundSettings.mix(new Tone())));
    }

    private static synchronized void forget(UUID id) {
        VOICES.remove(id);
    }

    /** Ein Stück Musik mit dem Klang want; der Filter merkt sich je Kanal, wo er war, damit nichts knackt. */
    public static synchronized short[] apply(UUID id, short[] in, Tone want) {
        Voice v = VOICES.computeIfAbsent(id, k -> new Voice(want, new ToneFilter(want, PcmFeed.RATE, true)));
        v.tone().volume = want.volume;
        v.tone().bass = want.bass;
        v.tone().treble = want.treble;
        v.tone().boost = want.boost;
        v.filter().settings();
        short[] out = new short[in.length];
        for (int i = 0; i < in.length; i++) out[i] = (short) Math.round(v.filter().next(in[i] / 32767f) * 32767);
        return out;
    }
}
