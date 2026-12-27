package de.marcel1853.crazypc.music.voice;

import de.marcel1853.crazypc.music.VoiceBridge;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.opus.OpusDecoder;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Misst, wie laut jemand im Telefongespräch spricht. Gefüllt vom Sprach-Thread, gelesen vom Server-Thread. */
final class VoiceMeter {
    /** Kommt so lange kein Paket, schweigt der Sprecher. */
    private static final long HOLD_NANOS = 250_000_000L;

    private static final class Voice {
        final OpusDecoder decoder;
        int level;
        long at;

        Voice(OpusDecoder decoder) {
            this.decoder = decoder;
        }
    }

    private final VoicechatServerApi api;
    private final Map<UUID, Voice> voices = new HashMap<>();

    VoiceMeter(VoicechatServerApi api) {
        this.api = api;
    }

    /** Ein Sprachpaket; leer heißt: Der Satz ist zu Ende. */
    synchronized void packet(UUID who, byte[] opus) {
        if (opus.length == 0) {
            remove(who);
            return;
        }
        Voice v = voices.computeIfAbsent(who, id -> new Voice(api.createDecoder()));
        v.level = VoiceBridge.loudness(v.decoder.decode(opus));
        v.at = System.nanoTime();
    }

    synchronized int level(UUID who) {
        Voice v = voices.get(who);
        return v == null || System.nanoTime() - v.at > HOLD_NANOS ? 0 : v.level;
    }

    synchronized void remove(UUID who) {
        Voice v = voices.remove(who);
        if (v != null) v.decoder.close();
    }

    synchronized void close() {
        voices.values().forEach(v -> v.decoder.close());
        voices.clear();
    }
}
