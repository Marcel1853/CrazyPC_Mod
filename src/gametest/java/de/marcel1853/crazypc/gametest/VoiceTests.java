package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.computer.Ids;
import de.marcel1853.crazypc.config.CrazyConfig;
import de.marcel1853.crazypc.music.MusicFiles;
import de.marcel1853.crazypc.music.SoundGroup;
import de.marcel1853.crazypc.music.SoundMix;
import de.marcel1853.crazypc.music.Tone;
import de.marcel1853.crazypc.music.VoiceBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Spieltest: Voice-Chat per Befehl abschalten und auf bestimmte Spieler begrenzen. Alles in einem Tick, damit kein anderer Test es merkt. */
final class VoiceTests {
    private VoiceTests() {
    }

    static void erlaubnis(GameTestHelper h) {
        boolean on = CrazyConfig.voiceEnabled(), listed = CrazyConfig.voiceOnlyListed();
        List<String> before = CrazyConfig.voicePlayers();
        int[] calls = new int[2];
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        String name = p.getGameProfile().getName();
        BlockPos spot = new BlockPos(2, 1, 2);
        Vec3 at = h.absoluteVec(new Vec3(3.5, 1, 3.5));
        p.setPos(at.x, at.y, at.z);
        SoundGroup g = new SoundGroup(new Tone());
        try {
            VoiceBridge.set(new VoiceBridge.Impl() {
                public boolean hears(ServerPlayer x) { return x == p; }

                public boolean start(SoundGroup s, ServerLevel l, List<BlockPos> spots, MusicFiles.Track t, long offsetMs) { calls[0]++; return true; }

                public void stop(SoundGroup s) { calls[1]++; }
            });
            for (String s : before) CrazyConfig.setVoicePlayer(s, false);
            run(h, "on");
            run(h, "everyone");
            h.assertTrue(VoiceBridge.hears(p), "eingeschaltet, hört aber nichts");
            Path song = Ids.baseDir(h.getLevel().getServer()).resolve("voice_test.wav");
            Files.createDirectories(song.getParent());
            MusicTests.silentWav(song);
            g.play(h.getLevel(), List.of(h.absolutePos(spot)), MusicFiles.track(song), h.getLevel().getGameTime());
            expect(h, calls, 1, 0, "Start");
            // Dasselbe Lied an einer zweiten Stelle: Der Spieler hört es nur von der lauteren
            SoundGroup far = new SoundGroup(new Tone());
            BlockPos there = h.absolutePos(new BlockPos(7, 5, 7));
            far.play(h.getLevel(), List.of(there), MusicFiles.track(song), h.getLevel().getGameTime());
            h.assertTrue(h.absolutePos(spot).equals(SoundMix.spot(p.getUUID(), g)) && SoundMix.spot(p.getUUID(), far) == null, "hört nicht die nähere Stelle");
            g.tone().volume = 20;
            SoundMix.tick();
            h.assertTrue(SoundMix.spot(p.getUUID(), g) == null && there.equals(SoundMix.spot(p.getUUID(), far)), "hört nicht die lautere Stelle");
            far.stop();
            h.assertTrue(SoundMix.spot(p.getUUID(), g) != null, "still, obwohl noch eine Stelle spielt");
            calls[0] = 1;
            calls[1] = 0;
            run(h, "off");
            h.assertFalse(VoiceBridge.hears(p), "ausgeschaltet, hört aber");
            g.update();
            expect(h, calls, 1, 1, "mitten im Lied ausgeschaltet");
            run(h, "on");
            g.update();
            expect(h, calls, 2, 1, "wieder ein");
            run(h, "listed");
            g.update();
            expect(h, calls, 2, 2, "nicht auf der Liste");
            CrazyConfig.setVoicePlayer(name.toUpperCase(java.util.Locale.ROOT), true);
            CrazyConfig.setVoicePlayer(name, true);
            h.assertTrue(CrazyConfig.voicePlayers().equals(List.of(name)), "doppelt: " + CrazyConfig.voicePlayers());
            g.update();
            expect(h, calls, 3, 2, "auf der Liste");
            CrazyConfig.setVoicePlayer(name, false);
            h.assertFalse(VoiceBridge.allowed(p), "entfernt, darf aber");
        } catch (Exception e) {
            throw new IllegalStateException(e);
        } finally {
            g.stop();
            VoiceBridge.set(null);
            CrazyConfig.setVoiceEnabled(on);
            CrazyConfig.setVoiceOnlyListed(listed);
            for (String s : before) CrazyConfig.setVoicePlayer(s, true);
            h.getLevel().getServer().getPlayerList().remove(p);
        }
        h.succeed();
    }

    private static void run(GameTestHelper h, String what) {
        var server = h.getLevel().getServer();
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), "crazypc voice " + what);
    }

    private static void expect(GameTestHelper h, int[] calls, int starts, int stops, String when) {
        h.assertTrue(calls[0] == starts && calls[1] == stops, when + ": " + calls[0] + " gestartet, " + calls[1] + " gestoppt");
    }
}
