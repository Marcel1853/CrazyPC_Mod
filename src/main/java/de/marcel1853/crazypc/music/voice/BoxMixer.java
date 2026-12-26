package de.marcel1853.crazypc.music.voice;

import de.marcel1853.crazypc.music.SoundGroup;
import de.marcel1853.crazypc.music.Tone;
import de.marcel1853.crazypc.music.ToneFilter;
import de.maxhenkel.voicechat.api.audiochannel.LocationalAudioChannel;
import de.maxhenkel.voicechat.api.opus.OpusEncoder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

/**
 * Bekommt das Lied unbearbeitet und macht daraus den Klang jeder Box. Gerechnet und kodiert wird nur einmal je
 * verschiedener Einstellung; alle Boxen bekommen dasselbe Stück im selben Augenblick und bleiben so im Takt. Läuft auf
 * dem Audio-Thread von Simple Voice Chat: Was encode zurückgibt, sendet er an den ersten Kanal, den Rest senden wir.
 */
final class BoxMixer implements OpusEncoder {
    /** So leise liefert {@link PcmFeed} das Lied an, damit beim Umrechnen nichts abgeschnitten wird. */
    static final float HEADROOM = 0.75f;

    private static final class Voice {
        final Tone tone = new Tone();
        final OpusEncoder encoder;
        final ToneFilter filter;
        final List<Integer> boxes = new ArrayList<>();

        Voice(OpusEncoder encoder, int packed) {
            this.encoder = encoder;
            tone.unpack(packed);
            filter = new ToneFilter(tone, PcmFeed.RATE, true);
        }
    }

    private final List<SoundGroup.Out> outs;
    private final List<LocationalAudioChannel> channels;
    private final Supplier<OpusEncoder> encoders;
    private List<Voice> voices = List.of();
    private int[] packed = {};
    private boolean closed;

    BoxMixer(List<SoundGroup.Out> outs, List<LocationalAudioChannel> channels, Supplier<OpusEncoder> encoders) {
        this.outs = outs;
        this.channels = channels;
        this.encoders = encoders;
        regroup();
    }

    /** Boxen mit gleicher Einstellung zusammenfassen; wer schon einen Filter hat, behält ihn, damit nichts knackt. */
    private void regroup() {
        int[] now = outs.stream().mapToInt(o -> o.tone().pack()).toArray();
        if (Arrays.equals(now, packed)) return;
        packed = now;
        List<Voice> old = new ArrayList<>(voices), next = new ArrayList<>();
        for (int i = 0; i < now.length; i++) {
            int box = i, want = now[i];
            Voice v = next.stream().filter(x -> x.tone.pack() == want).findFirst().orElse(null);
            if (v == null) {
                v = old.stream().filter(x -> x.boxes.contains(box)).findFirst().orElse(null);
                if (v == null) v = new Voice(encoders.get(), want);
                else {
                    old.remove(v);
                    v.boxes.clear();
                    v.tone.unpack(want);
                }
                next.add(v);
            }
            v.boxes.add(box);
        }
        old.forEach(v -> v.encoder.close());
        voices = next;
    }

    @Override
    public synchronized byte[] encode(short[] song) {
        if (closed) return new byte[0];
        regroup();
        byte[] first = new byte[0];
        short[] out = new short[song.length];
        for (Voice v : voices) {
            v.filter.settings();
            for (int i = 0; i < song.length; i++) out[i] = (short) Math.round(v.filter.next(song[i] / (32767 * HEADROOM)) * 32767);
            byte[] data = v.encoder.encode(out);
            for (int box : v.boxes) {
                if (box == 0) first = data;
                else channels.get(box).send(data);
            }
        }
        return first;
    }

    @Override
    public synchronized void resetState() {
        voices.forEach(v -> v.encoder.resetState());
        for (int i = 1; i < channels.size(); i++) channels.get(i).flush();
    }

    @Override
    public boolean isClosed() {
        return closed;
    }

    @Override
    public synchronized void close() {
        closed = true;
        voices.forEach(v -> v.encoder.close());
        voices = List.of();
    }
}
