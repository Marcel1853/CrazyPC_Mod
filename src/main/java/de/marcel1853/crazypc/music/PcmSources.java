package de.marcel1853.crazypc.music;

import static de.marcel1853.crazypc.Lang.tr;

import it.unimi.dsi.fastutil.floats.FloatConsumer;
import javazoom.jl.decoder.Bitstream;
import javazoom.jl.decoder.Decoder;
import javazoom.jl.decoder.Header;
import javazoom.jl.decoder.SampleBuffer;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/**
 * Dekodiert Musikdateien zu verschachtelten Samples (-1…1), auf Client und Server. MP3 über JLayer, WAV über Java Sound,
 * OGG über Minecrafts JOrbis-Decoder – den gibt es nur, wo Client-Klassen da sind (Einzelspieler/LAN, nicht auf dem
 * reinen Server), siehe {@link #OGG}.
 */
public final class PcmSources {
    private PcmSources() {
    }

    public static final boolean OGG = classExists("net.minecraft.client.sounds.JOrbisAudioStream");

    public interface Source extends AutoCloseable {
        int channels();

        float rate();

        /** Ein Stück Samples (Kanäle verschachtelt) an out; false = Ende. */
        boolean next(FloatConsumer out) throws IOException;

        @Override
        void close() throws IOException;
    }

    public static boolean canDecode(Path file) {
        return !file.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".ogg") || OGG;
    }

    /** Öffnet file und spult auf offsetMs vor (MP3: Rahmen überspringen, sonst dekodieren und verwerfen). */
    public static Source open(Path file, long offsetMs) throws IOException {
        String n = file.getFileName().toString().toLowerCase(Locale.ROOT);
        InputStream in = new BufferedInputStream(Files.newInputStream(file), 65536);
        if (n.endsWith(".mp3")) return mp3(in, offsetMs);
        Source s = n.endsWith(".ogg") ? OggPcm.open(in) : wav(in);
        long skip = (long) (offsetMs / 1000.0 * s.rate()) * Math.max(1, s.channels());
        long[] left = {skip};
        while (left[0] > 0 && s.next(v -> left[0]--)) {
        }
        return s;
    }

    /** Nur die Tiefen (unter etwa 140 Hz) für Subwoofer, je Bassstufe 1–3 lauter; bass 0 = unverändert. */
    public static Source lowPass(Source s, int bass) {
        if (bass <= 0) return s;
        int ch = Math.max(1, s.channels());
        float k = (float) (1 - Math.exp(-2 * Math.PI * 140 / s.rate())), gain = 0.8f + 0.6f * bass;
        float[] a = new float[ch], b = new float[ch];
        int[] n = {0};
        return new Source() {
            public int channels() { return s.channels(); }

            public float rate() { return s.rate(); }

            public boolean next(FloatConsumer out) throws IOException {
                return s.next(v -> {
                    int c = n[0];
                    n[0] = (c + 1) % ch;
                    a[c] += k * (v - a[c]);
                    b[c] += k * (a[c] - b[c]);
                    out.accept(Math.max(-1f, Math.min(1f, b[c] * gain)));
                });
            }

            public void close() throws IOException { s.close(); }
        };
    }

    private static Source mp3(InputStream in, long offsetMs) throws IOException {
        Bitstream bs = new Bitstream(in);
        Decoder dec = new Decoder();
        try {
            double ms = 0;
            Header h;
            while (ms < offsetMs && (h = bs.readFrame()) != null) {
                ms += h.ms_per_frame();
                bs.closeFrame();
            }
            Header first = bs.readFrame();
            if (first == null) throw new IOException(tr("MP3 ohne Daten"));
            SampleBuffer firstOut = (SampleBuffer) dec.decodeFrame(first, bs);
            bs.closeFrame();
            int channels = dec.getOutputChannels();
            float rate = dec.getOutputFrequency();
            return new Source() {
                SampleBuffer pending = firstOut;

                public int channels() { return channels; }

                public float rate() { return rate; }

                public boolean next(FloatConsumer out) {
                    try {
                        SampleBuffer b = pending;
                        pending = null;
                        if (b == null) {
                            Header fh = bs.readFrame();
                            if (fh == null) return false;
                            b = (SampleBuffer) dec.decodeFrame(fh, bs);
                            bs.closeFrame();
                        }
                        short[] d = b.getBuffer();
                        for (int i = 0, len = b.getBufferLength(); i < len; i++) out.accept(d[i] / 32768f);
                        return true;
                    } catch (Exception e) {
                        return false;   // kaputter Rahmen am Ende: Lied gilt als fertig
                    }
                }

                public void close() {
                    try {
                        bs.close();
                    } catch (Exception ignored) {
                    }
                }
            };
        } catch (IOException e) {
            throw e;
        } catch (Exception e) {
            throw new IOException(e);
        }
    }

    private static Source wav(InputStream in) throws IOException {
        try {
            AudioInputStream raw = AudioSystem.getAudioInputStream(in);
            AudioFormat f = raw.getFormat();
            AudioFormat pcm = new AudioFormat(f.getSampleRate(), 16, f.getChannels(), true, false);
            AudioInputStream a = AudioSystem.getAudioInputStream(pcm, raw);
            byte[] buf = new byte[8192 * f.getChannels()];
            return new Source() {
                public int channels() { return pcm.getChannels(); }

                public float rate() { return pcm.getSampleRate(); }

                public boolean next(FloatConsumer out) throws IOException {
                    int n = a.readNBytes(buf, 0, buf.length) & ~1;
                    for (int i = 0; i < n; i += 2) out.accept((short) ((buf[i] & 0xFF) | buf[i + 1] << 8) / 32768f);
                    return n > 0;
                }

                public void close() throws IOException { a.close(); }
            };
        } catch (javax.sound.sampled.UnsupportedAudioFileException e) {
            throw new IOException(e);
        }
    }

    private static boolean classExists(String name) {
        try {
            Class.forName(name, false, PcmSources.class.getClassLoader());
            return true;
        } catch (Throwable t) {
            return false;
        }
    }
}
