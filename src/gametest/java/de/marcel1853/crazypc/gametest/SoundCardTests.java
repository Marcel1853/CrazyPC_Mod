package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.computer.PartKind;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.music.MusicFiles;
import de.marcel1853.crazypc.music.MusicPlayer;
import de.marcel1853.crazypc.music.PcmSources;
import de.marcel1853.crazypc.music.SoundGroup;
import de.marcel1853.crazypc.music.VoiceBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Soundkarte und Lua-API music: ohne und mit Voice-Chat. */
final class SoundCardTests {
    private static final int SOUND_SLOT = 7;

    private SoundCardTests() {
    }

    /** Computer mit Karte, zwei Boxen links und rechts, Subwoofer obendrauf, Strom darunter. */
    private static ComputerBlockEntity rig(GameTestHelper h, BlockPos pos, int drive, PartKind card) {
        ComputerBlockEntity be = TestRig.computer(h, pos, drive);
        if (card != null) be.getParts().setItem(SOUND_SLOT, TestRig.part(card));
        TestRig.power(h, pos);
        h.setBlock(pos.east(), ModBlocks.SPEAKER.get());
        h.setBlock(pos.west(), ModBlocks.SPEAKER.get());
        h.setBlock(pos.above(), ModBlocks.SUBWOOFER.get());
        try {
            Path dir = TestRig.driveDir(h, drive);
            Files.createDirectories(dir);
            Files.write(dir.resolve("lied.mp3"), MusicTests.silentMp3());
            MusicTests.silentWav(dir.resolve("lied.wav"));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        return be;
    }

    /** Ohne Voice-Chat, alles über Lua: abspielen, Pause, Ereignis am Ende, Verbrauch, Fehlermeldungen. */
    static void lua(GameTestHelper h) {
        BlockPos pos = new BlockPos(3, 2, 3);
        ComputerBlockEntity be = rig(h, pos, 9751, PartKind.SOUND_CARD_2);
        TestRig.script(h, 9751, """
                check("Teile", function() assert(hw.getParts().sound == "sound_card_2" and music.getTier() == 2) end)
                check("Musikordner", function()
                  assert(fs.isDir("musik") and fs.isReadOnly("musik"))
                  assert(not pcall(function() local f = fs.open("musik/x.txt", "w") f.write("x") f.close() end), "schreibbar")
                end)
                check("Fehler", function()
                  assert(not music.play("nix.mp3"))
                  assert(not music.play("startup.lua"))
                end)
                check("Boxen", function()
                  local ram = hw.getRamUsed()
                  assert(music.play("lied.wav"))
                  local st = music.getState()
                  assert(st.playing and st.speakers == 2 and st.subwoofers == 1, st.speakers .. "/" .. st.subwoofers)
                  assert(st.title == "lied" and math.abs(st.length - 1) < 0.01, st.title .. " " .. st.length)
                  assert(hw.getRamUsed() - ram > 200000, "RAM " .. (hw.getRamUsed() - ram))
                end)
                check("Ende", function()
                  local wecker = os.startTimer(5)
                  while true do
                    local ev, a = os.pullEvent()
                    if ev == "music_end" then assert(a == "lied.wav", a) break end
                    assert(not (ev == "timer" and a == wecker), "kein music_end")
                  end
                  assert(not music.getState().playing)
                end)
                check("Pause", function()
                  assert(music.play("lied.mp3"))
                  sleep(0.5)
                  assert(music.pause() and not music.pause())
                  local vorher = music.getState()
                  assert(vorher.paused and vorher.speakers == 0)
                  sleep(1)
                  assert(music.getState().position == vorher.position, "läuft in der Pause weiter")
                  assert(music.resume() and music.getState().playing)
                  music.stop()
                  assert(music.getState().file == "")
                end)
                """);
        h.runAfterDelay(5, () -> be.getComputer().turnOn());
        TestRig.succeedWhenScriptPassed(h, 9751, be);
    }

    /** Mit Voice-Chat (Attrappe): ein Kanalbündel für beide Boxen, eins für den Subwoofer. Dazu Kartenlimit und Belegung. */
    static void voice(GameTestHelper h) {
        BlockPos pos = new BlockPos(3, 2, 3);
        ComputerBlockEntity be = rig(h, pos, 9752, PartKind.SOUND_CARD_1);
        ComputerBlockEntity none = TestRig.computer(h, new BlockPos(5, 2, 3), 9753);   // teilt sich die rechte Box
        TestRig.power(h, new BlockPos(5, 2, 3));
        h.runAfterDelay(5, () -> {
            be.getComputer().turnOn();
            none.getComputer().turnOn();
        });
        h.runAfterDelay(20, () -> {
            MusicFiles.Track t = MusicFiles.track(TestRig.driveDir(h, 9752).resolve("lied.mp3"));
            List<String> calls = new ArrayList<>();
            VoiceBridge.set(new VoiceBridge.Impl() {
                public boolean hears(ServerPlayer p) { return true; }

                public boolean start(SoundGroup g, ServerLevel l, List<BlockPos> spots, MusicFiles.Track x, long offsetMs, int bass) {
                    calls.add("start " + spots.size() + " bass " + bass);
                    return true;
                }

                public void stop(SoundGroup g) { calls.add("stop"); }

                public boolean near(ServerLevel l, List<BlockPos> spots, int range) { return true; }
            });
            try {
                MusicPlayer m = be.getComputer().music;
                h.assertTrue(m.play(t, "lied.mp3") == null, "spielt nicht");
                h.assertTrue(calls.equals(List.of("start 2 bass 0")), "Stufe 1 (ohne Subwoofer): " + calls);
                h.assertTrue(none.getComputer().music.play(t, "lied.mp3") != null, "Computer ohne Karte spielt");
                m.stop();
                h.assertTrue(calls.equals(List.of("start 2 bass 0", "stop")) && m.activeBoxes() == 0, "Stopp: " + calls);
            } finally {
                VoiceBridge.set(null);
            }
            bass(h);
            h.succeed();
        });
    }

    /** Der Subwoofer-Filter lässt 60 Hz durch und dämpft 2 kHz. */
    private static void bass(GameTestHelper h) {
        double low = level(60), high = level(2000);
        h.assertTrue(low > 0.5 && high < 0.05, "Filter: 60 Hz " + low + ", 2 kHz " + high);
    }

    private static double level(double hz) {
        PcmSources.Source tone = new PcmSources.Source() {
            private int i;

            public int channels() { return 1; }

            public float rate() { return 44100; }

            public boolean next(it.unimi.dsi.fastutil.floats.FloatConsumer out) {
                for (int k = 0; k < 4410; k++) out.accept((float) (0.5 * Math.sin(2 * Math.PI * hz * i++ / 44100)));
                return i < 22050;
            }

            public void close() { }
        };
        double[] max = {0};
        int[] n = {0};
        try {
            PcmSources.Source s = PcmSources.lowPass(tone, 2);
            boolean more = true;
            while (more) more = s.next(v -> { if (n[0]++ > 8000) max[0] = Math.max(max[0], Math.abs(v)); });
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        return max[0];
    }
}
