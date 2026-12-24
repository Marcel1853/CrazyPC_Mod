package de.marcel1853.crazypc.accel;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.music.MusicFiles;
import de.marcel1853.crazypc.music.PcmSources;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.Semaphore;

/** Wandelt mp3, ogg und wav in eine kleine Mono-WAV um. */
final class AudioShrink {
    private AudioShrink() {
    }

    private static final int HEAD = 44, MAX_OUT = 32 << 20;
    /** Dekodieren braucht viel Rechenzeit: höchstens zwei Lieder gleichzeitig auf dem ganzen Server. */
    private static final Semaphore SLOTS = new Semaphore(2);

    static byte[] toWav(Path file, int rate, int bits, long free) throws Exception {
        if (Files.size(file) > MusicFiles.MAX_BYTES) throw new IOException(tr("Datei ist defekt oder zu groß"));
        if (!PcmSources.canDecode(file)) throw new IOException(tr("OGG kann dieser Server nicht umwandeln"));
        long ms = MusicFiles.duration(file), need = HEAD + ms * rate / 1000 * (bits / 8);
        if (ms <= 0 || need > MAX_OUT) throw new IOException(tr("Datei ist defekt oder zu groß"));
        if (need > free) throw new IOException(tr("Zu wenig Platz: es fehlen ") + (need - free + 1023) / 1024 + " KB");
        SLOTS.acquire();
        try (PcmSources.Source s = PcmSources.open(file, 0)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream((int) need);
            Mixer mix = new Mixer(out, Math.max(1, s.channels()), rate / (double) s.rate(), bits);
            while (out.size() < MAX_OUT && s.next(mix::sample)) {
                if (Thread.interrupted()) throw new InterruptedException();
            }
            return withHead(out.toByteArray(), rate, bits);
        } finally {
            SLOTS.release();
        }
    }

    /** Mischt die Kanäle zusammen und mittelt über die Samples, die auf ein neues fallen (sonst zischelt es). */
    private static final class Mixer {
        private final ByteArrayOutputStream out;
        private final int channels, bits;
        private final double step;
        private int channel;
        private float frame;
        private double phase, sum;
        private int count;

        Mixer(ByteArrayOutputStream out, int channels, double step, int bits) {
            this.out = out;
            this.channels = channels;
            this.step = step;
            this.bits = bits;
        }

        void sample(float v) {
            frame += v;
            if (++channel < channels) return;
            sum += frame / channels;
            count++;
            channel = 0;
            frame = 0;
            phase += step;
            if (phase < 1) return;
            double mean = Math.max(-1, Math.min(1, sum / count));
            for (; phase >= 1; phase--) put(mean);
            sum = 0;
            count = 0;
        }

        private void put(double v) {
            if (bits == 8) {
                out.write((int) Math.round(v * 127) + 128);
            } else {
                int s = (int) Math.round(v * 32767);
                out.write(s);
                out.write(s >> 8);
            }
        }
    }

    private static byte[] withHead(byte[] data, int rate, int bits) {
        int block = bits / 8;
        ByteBuffer b = ByteBuffer.allocate(HEAD + data.length).order(ByteOrder.LITTLE_ENDIAN);
        b.put("RIFF".getBytes(StandardCharsets.US_ASCII)).putInt(36 + data.length).put("WAVEfmt ".getBytes(StandardCharsets.US_ASCII));
        b.putInt(16).putShort((short) 1).putShort((short) 1).putInt(rate).putInt(rate * block).putShort((short) block).putShort((short) bits);
        return b.put("data".getBytes(StandardCharsets.US_ASCII)).putInt(data.length).put(data).array();
    }
}
