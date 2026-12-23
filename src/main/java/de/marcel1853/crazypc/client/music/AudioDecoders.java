package de.marcel1853.crazypc.client.music;

import de.marcel1853.crazypc.music.PcmSources;
import de.marcel1853.crazypc.music.Tone;
import it.unimi.dsi.fastutil.floats.FloatConsumer;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.ChunkedSampleByteBuf;
import net.minecraft.client.sounds.FloatSampleSource;

import javax.sound.sampled.AudioFormat;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Path;

/**
 * Macht aus einer Musikdatei ({@link PcmSources}) einen Mono-Strom für OpenAL.
 * Mono, weil OpenAL nur Mono-Klänge im Raum verortet (leiser mit Abstand).
 */
final class AudioDecoders {
    private AudioDecoders() {
    }

    static AudioStream open(Path file, long offsetMs, int bass, Tone tone) throws IOException {
        return new MonoStream(tone.apply(PcmSources.open(file, offsetMs), bass, false));
    }

    /** Mischt alle Kanäle zu Mono und liefert 16-Bit-Blöcke so, wie Minecraft sie für Streams erwartet. */
    static final class MonoStream implements AudioStream {
        private final PcmSources.Source src;
        private final AudioFormat format;
        private float sum;
        private int got;
        private FloatConsumer target;

        MonoStream(PcmSources.Source src) {
            this.src = src;
            this.format = new AudioFormat(src.rate(), 16, 1, true, false);
        }

        private boolean pump(FloatConsumer out) throws IOException {
            target = out;
            int ch = Math.max(1, src.channels());
            return src.next(v -> {
                sum += v;
                if (++got < ch) return;
                float mono = sum / ch;
                sum = 0;
                got = 0;
                target.accept(mono);
            });
        }

        @Override
        public AudioFormat getFormat() {
            return format;
        }

        @Override
        public ByteBuffer read(int expectedSize) throws IOException {
            ChunkedSampleByteBuf out = new ChunkedSampleByteBuf(expectedSize + FloatSampleSource.EXPECTED_MAX_FRAME_SIZE);
            while (out.size() < expectedSize && pump(out)) {
            }
            return out.get();
        }

        @Override
        public void close() throws IOException {
            src.close();
        }
    }
}
