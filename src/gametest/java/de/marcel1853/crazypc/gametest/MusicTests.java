package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.computer.Ids;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.music.MusicFiles;
import de.marcel1853.crazypc.music.MusicRadioBlock;
import de.marcel1853.crazypc.music.MusicRadioBlockEntity;
import de.marcel1853.crazypc.music.PcmSources;
import de.marcel1853.crazypc.music.SoundGroup;
import de.marcel1853.crazypc.music.Tone;
import de.marcel1853.crazypc.music.VoiceBridge;
import de.marcel1853.crazypc.music.voice.PcmFeed;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/** Radio: eigene Musik aus dem Musikordner (MP3 + WAV), Senden/Empfangen, Schallplatte. */
final class MusicTests {
    private MusicTests() {
    }

    /** 100 leere MPEG-1-Layer-III-Rahmen (128 kbit/s, 44,1 kHz) = 2,61 s Stille. */
    static byte[] silentMp3() {
        byte[] out = new byte[100 * 417];
        for (int f = 0; f < 100; f++) {
            int o = f * 417;
            out[o] = (byte) 0xFF; out[o + 1] = (byte) 0xFB; out[o + 2] = (byte) 0x90; out[o + 3] = (byte) 0x64;
        }
        return out;
    }

    /** 1 s Stille als WAV (8 kHz, 16 Bit, mono). */
    static void silentWav(Path file) throws Exception {
        AudioFormat f = new AudioFormat(8000, 16, 1, true, false);
        AudioSystem.write(new AudioInputStream(new ByteArrayInputStream(new byte[16000]), f, 8000), AudioFileFormat.Type.WAVE, file.toFile());
    }

    /** Voice-Chat-Weg ohne die Mod: 48-kHz-Umrechnung zählen, Start/Stopp über eine Attrappe der Brücke prüfen. */
    static void voice(GameTestHelper h) {
        Path dir = Ids.baseDir(h.getLevel().getServer()).resolve("musik");
        int[] calls = new int[2];
        boolean[] near = {false};
        try {
            Files.createDirectories(dir);
            Files.write(dir.resolve("a_test_mp3.mp3"), silentMp3());
            silentWav(dir.resolve("b_test_wav.wav"));
            h.assertTrue(frames(dir.resolve("b_test_wav.wav"), 0) == 50, "WAV 1 s ≠ 50 Voice-Rahmen: " + frames(dir.resolve("b_test_wav.wav"), 0));
            int mp3 = frames(dir.resolve("a_test_mp3.mp3"), 0), late = frames(dir.resolve("a_test_mp3.mp3"), 1000);
            h.assertTrue(Math.abs(mp3 - 130) <= 2 && Math.abs(late - 80) <= 2, "MP3-Rahmen: " + mp3 + " / ab 1 s: " + late);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        VoiceBridge.Impl fake = new VoiceBridge.Impl() {
            public boolean hears(net.minecraft.server.level.ServerPlayer p) { return true; }

            public boolean start(SoundGroup g, net.minecraft.server.level.ServerLevel l, java.util.List<BlockPos> spots, MusicFiles.Track t, long offsetMs) { calls[0]++; return true; }

            public void stop(SoundGroup g) { calls[1]++; }

            public boolean near(net.minecraft.server.level.ServerLevel l, SoundGroup g, int margin) { return near[0]; }
        };
        BlockPos pos = new BlockPos(2, 1, 2);
        TestRig.radio(h, pos);
        h.runAfterDelay(2, () -> {
            MusicRadioBlockEntity r = de.marcel1853.crazypc.gametest.PortTests.be(h, pos, MusicRadioBlockEntity.class);
            h.assertTrue(!r.saveWithoutMetadata(h.getLevel().registryAccess()).getBoolean("Play"), "Neues Radio spielt ungefragt");
            r.setFrequency(31);
            SoundGroup g = new SoundGroup(new Tone());
            java.util.List<BlockPos> spots = java.util.List.of(h.absolutePos(pos));
            // Erst hier und nur für diesen Tick: Alle Tests teilen sich die Brücke
            VoiceBridge.set(fake);
            try {
                r.play();
                h.assertTrue(calls[0] == 0, "Rechnet um, obwohl niemand zuhört");
                near[0] = true;
                r.stop();
                r.play();
                h.assertTrue(calls[0] == 1, "Voice-Kanal nicht gestartet");
                r.stop();
                h.assertTrue(calls[1] == 1, "Voice-Kanal nicht gestoppt");
                // Zuhörer geht und kommt wieder, das Lied läuft weiter
                g.play(h.getLevel(), spots, MusicFiles.track(dir.resolve("a_test_mp3.mp3")), h.getLevel().getGameTime());
                near[0] = false;
                g.update();
                g.update();
                h.assertTrue(calls[0] == 2 && calls[1] == 2, "Zuhörer weg: " + calls[0] + "/" + calls[1]);
                near[0] = true;
                g.update();
                g.update();
                h.assertTrue(calls[0] == 3 && calls[1] == 2, "Zuhörer zurück: " + calls[0] + "/" + calls[1]);
                g.stop();
            } finally {
                VoiceBridge.set(null);
            }
            h.succeed();
        });
    }

    private static int frames(Path file, long offsetMs) throws Exception {
        PcmFeed f = new PcmFeed(PcmSources.open(file, offsetMs));
        int n = 0;
        while (f.get() != null && n < 10_000) n++;
        f.close();
        return n;
    }

    static void musik(GameTestHelper h) {
        Path dir = Ids.baseDir(h.getLevel().getServer()).resolve("musik");
        try {
            Files.createDirectories(dir);
            Files.write(dir.resolve("a_test_mp3.mp3"), silentMp3());
            silentWav(dir.resolve("b_test_wav.wav"));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        long mp3 = MusicFiles.track(dir.resolve("a_test_mp3.mp3")).durationMs(), wav = MusicFiles.track(dir.resolve("b_test_wav.wav")).durationMs();
        h.assertTrue(Math.abs(mp3 - 2612) < 30, "MP3-Länge: " + mp3);
        h.assertTrue(Math.abs(wav - 1000) < 5, "WAV-Länge: " + wav);
        BlockPos send = new BlockPos(1, 1, 1), recv = new BlockPos(4, 1, 1), disc = new BlockPos(1, 1, 4), other = new BlockPos(4, 1, 4);
        for (BlockPos p : new BlockPos[]{send, recv, disc, other}) TestRig.radio(h, p);
        h.runAfterDelay(2, () -> {
            MusicRadioBlockEntity s = de.marcel1853.crazypc.gametest.PortTests.be(h, send, MusicRadioBlockEntity.class);
            s.setFrequency(7);
            s.play();
            h.assertTrue(s.title().equals("a_test_mp3"), "Sender spielt nicht das erste Lied: '" + s.title() + "' von " + s.playlist().size());
            MusicRadioBlockEntity r = de.marcel1853.crazypc.gametest.PortTests.be(h, recv, MusicRadioBlockEntity.class);
            r.setFrequency(7);
            r.setMode(MusicRadioBlockEntity.RECEIVE);
            MusicRadioBlockEntity d = de.marcel1853.crazypc.gametest.PortTests.be(h, disc, MusicRadioBlockEntity.class);
            d.setFrequency(8);
            d.slot.setItem(0, new ItemStack(Items.MUSIC_DISC_CAT));
            MusicRadioBlockEntity o = de.marcel1853.crazypc.gametest.PortTests.be(h, other, MusicRadioBlockEntity.class);
            o.setFrequency(9);
            o.setMode(MusicRadioBlockEntity.RECEIVE);
        });
        h.runAfterDelay(30, () -> {
            MusicRadioBlockEntity r = de.marcel1853.crazypc.gametest.PortTests.be(h, recv, MusicRadioBlockEntity.class);
            h.assertTrue(!r.isPlaying(), "Radio-Block sendet noch");   // senden können nur Computer
            h.assertTrue(h.getBlockState(send).getValue(MusicRadioBlock.LIT), "Radio leuchtet nicht");
            MusicRadioBlockEntity d = de.marcel1853.crazypc.gametest.PortTests.be(h, disc, MusicRadioBlockEntity.class);
            h.assertTrue(d.isPlaying() && d.sourceKind() == 1, "Schallplatte läuft nicht");
            h.assertTrue(!de.marcel1853.crazypc.gametest.PortTests.be(h, other, MusicRadioBlockEntity.class).isPlaying(), "Empfänger ohne Sender spielt");
            MusicRadioBlockEntity s = de.marcel1853.crazypc.gametest.PortTests.be(h, send, MusicRadioBlockEntity.class);
            s.skip(1);
            h.assertTrue(s.title().equals("b_test_wav"), "Weiterschalten: '" + s.title() + "'");
            s.stop();
        });
        h.runAfterDelay(55, () -> h.succeedWhen(() -> {
            h.assertTrue(!de.marcel1853.crazypc.gametest.PortTests.be(h, send, MusicRadioBlockEntity.class).isPlaying(), "spielt nach Stopp weiter");
            h.assertTrue(!h.getBlockState(send).getValue(MusicRadioBlock.LIT), "leuchtet noch");
        }));
    }
}
