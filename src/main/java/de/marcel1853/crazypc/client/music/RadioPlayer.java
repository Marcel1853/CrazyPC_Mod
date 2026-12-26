package de.marcel1853.crazypc.client.music;

import de.marcel1853.crazypc.config.SoundSettings;
import de.marcel1853.crazypc.music.Tone;
import de.marcel1853.crazypc.network.RadioPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** Client: welches Radio, welche Box spielt gerade welches eigene Lied? Startet/stoppt die Klänge, wartet auf Downloads. */
public final class RadioPlayer {
    private RadioPlayer() {
    }

    private record Pending(String key, long offsetMs, Tone tone, int range, long since) {
    }

    private static final Map<BlockPos, RadioSound> PLAYING = new HashMap<>();
    private record Retune(int tone, long since) {
    }

    private static final Map<BlockPos, Retune> RETUNE = new HashMap<>();
    private static final Map<BlockPos, Pending> WAITING = new HashMap<>();

    public static void handle(RadioPayload p) {
        if (p.offsetMs() < 0) {
            retune(p.pos(), p.tone());
            return;
        }
        Tone tone = Tone.of(p.tone());
        stop(p.pos());
        if (p.key().isEmpty()) return;
        Path file = TrackCache.find(p.key());
        if (file != null) start(p.pos(), new RadioSound(p.pos(), file, p.offsetMs(), tone, p.range()));
        else {
            WAITING.put(p.pos(), new Pending(p.key(), p.offsetMs(), tone, p.range(), System.currentTimeMillis()));
            TrackCache.request(p.key());
        }
    }

    /** Download fertig: wartende Radios starten an der Stelle, an der das Lied inzwischen ist. */
    static void trackReady(String key) {
        Path file = TrackCache.find(key);
        for (Iterator<Map.Entry<BlockPos, Pending>> it = WAITING.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<BlockPos, Pending> e = it.next();
            if (!e.getValue().key().equals(key) || file == null) continue;
            it.remove();
            start(e.getKey(), new RadioSound(e.getKey(), file, e.getValue().offsetMs() + System.currentTimeMillis() - e.getValue().since(),
                    e.getValue().tone(), e.getValue().range()));
        }
    }

    /** Lautstärke wirkt sofort; Bass und Höhen erst nach kurzer Ruhe am Regler, weil das Lied dafür neu ansetzt. */
    private static void retune(BlockPos pos, int packed) {
        Pending w = WAITING.get(pos);
        if (w != null) w.tone().unpack(packed);
        RadioSound s = PLAYING.get(pos);
        if (s == null) return;
        s.server = packed;
        Tone t = SoundSettings.mix(Tone.of(packed));
        s.tone.volume = t.volume;
        if (t.bass != s.tone.bass || t.treble != s.tone.treble || t.sub != s.tone.sub || t.boost != s.tone.boost) RETUNE.put(pos, new Retune(packed, System.currentTimeMillis()));
        else RETUNE.remove(pos);
    }

    /** Eigene Regler verstellt: auf alles anwenden, was gerade läuft. */
    public static void settingsChanged() {
        PLAYING.forEach((pos, s) -> retune(pos, s.server));
    }

    /** Jeden Client-Tick: Klänge, an deren Reglern gerade niemand mehr dreht, neu ansetzen. */
    public static void tick() {
        if (RETUNE.isEmpty()) return;
        long now = System.currentTimeMillis();
        for (Iterator<Map.Entry<BlockPos, Retune>> it = RETUNE.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<BlockPos, Retune> e = it.next();
            if (now - e.getValue().since() < 250) continue;
            it.remove();
            RadioSound s = PLAYING.get(e.getKey());
            if (s == null) continue;
            Minecraft.getInstance().getSoundManager().stop(s);
            start(e.getKey(), s.restarted(e.getKey(), Tone.of(e.getValue().tone())));
        }
    }

    private static void start(BlockPos pos, RadioSound s) {
        PLAYING.put(pos.immutable(), s);
        Minecraft.getInstance().getSoundManager().play(s);
    }

    private static void stop(BlockPos pos) {
        WAITING.remove(pos);
        RETUNE.remove(pos);
        RadioSound s = PLAYING.remove(pos);
        if (s != null) Minecraft.getInstance().getSoundManager().stop(s);
    }

    /** Beim Verlassen der Welt alles vergessen. */
    public static void reset() {
        PLAYING.values().forEach(s -> Minecraft.getInstance().getSoundManager().stop(s));
        PLAYING.clear();
        WAITING.clear();
        RETUNE.clear();
        TrackCache.forgetPending();
    }
}
