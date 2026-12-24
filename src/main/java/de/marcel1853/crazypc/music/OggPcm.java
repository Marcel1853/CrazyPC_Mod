package de.marcel1853.crazypc.music;

import static de.marcel1853.crazypc.Lang.tr;

import it.unimi.dsi.fastutil.floats.FloatConsumer;
import net.minecraft.client.sounds.JOrbisAudioStream;

import java.io.IOException;
import java.io.InputStream;

/** OGG über Minecrafts JOrbis-Decoder. Nur laden, wenn {@link PcmSources#OGG} stimmt (Client-Klasse). */
final class OggPcm {
    private OggPcm() {
    }

    static PcmSources.Source open(InputStream in) throws IOException {
        if (!PcmSources.OGG) throw new IOException(tr("OGG geht hier nicht (kein Client)"));
        JOrbisAudioStream o = new JOrbisAudioStream(in);
        return new PcmSources.Source() {
            public int channels() { return o.getFormat().getChannels(); }

            public float rate() { return o.getFormat().getSampleRate(); }

            public boolean next(FloatConsumer out) throws IOException { return o.readChunk(out); }

            public void close() throws IOException { o.close(); }
        };
    }
}
