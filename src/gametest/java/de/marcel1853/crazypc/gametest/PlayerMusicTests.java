package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.computer.FileSystem;
import de.marcel1853.crazypc.computer.PartKind;
import de.marcel1853.crazypc.computer.PlayerMusicMount;
import de.marcel1853.crazypc.music.MusicFiles;
import de.marcel1853.crazypc.music.MusicPlayer;
import de.marcel1853.crazypc.music.PlayerMusic;
import de.marcel1853.crazypc.music.SoundGroup;
import de.marcel1853.crazypc.music.VoiceBridge;
import de.marcel1853.crazypc.network.PlayerMusicPayloads.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/** Spieltest: Lieder vom PC eines Spielers – Liste, Übertragung, Abspielen, nur mit Voice-Chat. Alles in einem Tick, damit kein anderer Test es merkt. */
final class PlayerMusicTests {
    private PlayerMusicTests() {
    }

    static void vomPc(GameTestHelper h) {
        ComputerBlockEntity be = SoundCardTests.rig(h, new BlockPos(3, 2, 3), 9762, PartKind.SOUND_CARD_1);
        h.runAfterDelay(5, () -> be.getComputer().turnOn());
        h.runAfterDelay(20, () -> {
            ServerPlayer p = h.makeMockServerPlayerInLevel();
            boolean[] hears = {false};
            int[] starts = {0};
            VoiceBridge.set(new VoiceBridge.Impl() {
                public boolean hears(ServerPlayer x) { return x == p && hears[0]; }

                public boolean start(SoundGroup g, ServerLevel l, List<BlockPos> spots, MusicFiles.Track t, long offsetMs, int bass) { starts[0]++; return true; }

                public void stop(SoundGroup g) { }

                public boolean near(ServerLevel l, List<BlockPos> spots, int range) { return true; }
            });
            try {
                check(h, be.getComputer().music, p, hears, starts, Files.readAllBytes(TestRig.driveDir(h, 9762).resolve("lied.mp3")));
            } catch (java.io.IOException e) {
                throw new IllegalStateException(e);
            } finally {
                be.getComputer().music.stop();
                VoiceBridge.set(null);
                h.getLevel().getServer().getPlayerList().remove(p);
                PlayerMusic.refresh(h.getLevel().getServer());
            }
            h.succeed();
        });
    }

    private static void check(GameTestHelper h, MusicPlayer music, ServerPlayer p, boolean[] hears, int[] starts, byte[] lied) {
        var server = h.getLevel().getServer();
        UUID id = p.getUUID();
        String name = p.getScoreboardName();
        FileSystem fs = new FileSystem();
        fs.mount("spieler", new PlayerMusicMount());
        PlayerMusic.announce(id, name, List.of(new Entry("Mein Lied.mp3", lied.length, 1), new Entry("kaputt.mp3", 10, 1), new Entry("../böse.mp3", 9, 1),
                new Entry("a/b.mp3", 9, 1), new Entry("text.txt", 9, 1), new Entry("riesig.mp3", MusicFiles.MAX_BYTES + 1, 1)));
        PlayerMusic.refresh(server);
        h.assertTrue(fs.list("spieler").isEmpty() && PlayerMusic.songs(id).isEmpty(), "ohne Voice-Chat sichtbar");
        hears[0] = true;
        PlayerMusic.refresh(server);
        String path = "spieler/" + name + "/Mein Lied.mp3";
        h.assertTrue(fs.list("spieler/" + name).equals(List.of("Mein Lied.mp3", "kaputt.mp3")) && fs.exists(path) && fs.size(path) == lied.length, "Liste: " + fs.list("spieler/" + name));
        h.assertTrue(fs.realPath(path) == null, "Datei schon vor dem Abspielen da");
        PlayerMusic.Song song = PlayerMusic.find(name, "Mein Lied.mp3"), bad = PlayerMusic.find(name, "kaputt.mp3");
        String key = PlayerMusic.begin(song);
        h.assertTrue(music.fetch(song, path) == null && music.state().loading() && music.state().title().equals("Mein Lied"), "lädt nicht");
        PlayerMusic.receive(UUID.randomUUID(), key, 0, lied);   // Fremder: wird überhört
        int half = lied.length / 2;
        PlayerMusic.receive(id, key, 0, Arrays.copyOf(lied, half));
        music.tick();
        h.assertTrue(music.state().loading() && !PlayerMusic.failed(song), "halb übertragen, aber nicht mehr am Laden");
        PlayerMusic.receive(id, key, 1, Arrays.copyOfRange(lied, half, lied.length));
        await(h, song);
        h.assertTrue(PlayerMusic.ready(song) != null && PlayerMusic.isTemp(fs.realPath(path)), "Lied kommt nicht an");
        music.tick();
        h.assertTrue(!music.state().loading() && music.state().playing() && music.state().title().equals("Mein Lied") && starts[0] == 1, "spielt nicht: " + music.state());
        try {
            fs.read(path);
            h.fail("Inhalt lässt sich lesen");
        } catch (de.marcel1853.crazypc.lua.LuaError ignored) {
        }
        // Falsche Reihenfolge und zu viele Daten brechen ab, eine unbrauchbare Datei zählt als gescheitert
        PlayerMusic.receive(id, PlayerMusic.begin(bad), 1, new byte[5]);
        h.assertTrue(PlayerMusic.failed(bad), "falsches Stück angenommen");
        PlayerMusic.receive(id, PlayerMusic.begin(bad), 0, new byte[11]);
        h.assertTrue(PlayerMusic.failed(bad), "mehr Daten als angekündigt");
        PlayerMusic.receive(id, PlayerMusic.begin(bad), 0, new byte[10]);
        await(h, bad);
        h.assertTrue(PlayerMusic.failed(bad), "kaputtes Lied angenommen");
        hears[0] = false;
        PlayerMusic.refresh(server);
        h.assertFalse(fs.exists(path), "nach dem Abschalten noch sichtbar");
    }

    /** Die Länge bestimmt ein anderer Thread. */
    private static void await(GameTestHelper h, PlayerMusic.Song song) {
        try {
            for (int i = 0; i < 300 && PlayerMusic.ready(song) == null && !PlayerMusic.failed(song); i++) Thread.sleep(10);
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }
}
