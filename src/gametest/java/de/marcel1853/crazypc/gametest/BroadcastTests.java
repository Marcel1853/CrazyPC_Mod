package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.computer.PartKind;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.enet.DataBroadcast;
import de.marcel1853.crazypc.enet.RadioBlockEntity;
import de.marcel1853.crazypc.enet.RadioKind;
import de.marcel1853.crazypc.music.MusicRadioBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

/** Musik über Funk: Computer sendet, zweiter Computer und Radio-Block empfangen. */
final class BroadcastTests {
    private BroadcastTests() {
    }

    private static ComputerBlockEntity rig(GameTestHelper h, BlockPos pos, BlockPos modem, int drive) {
        ComputerBlockEntity be = TestRig.computer(h, pos, drive);
        be.getParts().setItem(7, TestRig.part(PartKind.SOUND_CARD_1));
        TestRig.power(h, pos);
        h.setBlock(modem.below(), ModBlocks.CREATIVE_ENERGY.get());
        h.setBlock(modem, ModBlocks.RADIO_MODEM.get());
        return be;
    }

    private static MusicRadioBlockEntity radio(GameTestHelper h, BlockPos pos, int frequency, int mode) {
        TestRig.radio(h, pos);
        MusicRadioBlockEntity r = de.marcel1853.crazypc.gametest.PortTests.be(h, pos, MusicRadioBlockEntity.class);
        r.setFrequency(frequency);
        r.setMode(mode);
        return r;
    }

    static void funk(GameTestHelper h) {
        BlockPos a = new BlockPos(1, 2, 1), b = new BlockPos(6, 2, 6), modemA = a.south();
        ComputerBlockEntity send = rig(h, a, modemA, 9781), recv = rig(h, b, b.north(), 9782);
        h.setBlock(b.west(), ModBlocks.SPEAKER.get());
        MusicRadioBlockEntity on = radio(h, new BlockPos(1, 2, 6), 61, MusicRadioBlockEntity.RECEIVE);
        MusicRadioBlockEntity off = radio(h, new BlockPos(3, 2, 6), 62, MusicRadioBlockEntity.RECEIVE);
        MusicRadioBlockEntity loud = radio(h, b.east(), 62, MusicRadioBlockEntity.RECEIVE);   // steht am Empfangs-Computer
        try {
            Path dir = TestRig.driveDir(h, 9781);
            Files.createDirectories(dir);
            Files.write(dir.resolve("funk.mp3"), MusicTests.silentMp3());
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        // 2,6 s langes Lied in Schleife; Ende mit Stopp
        TestRig.script(h, 9781, """
                for i = 1, 60 do if enet.isAvailable() then break end sleep(0.1) end
                check("ohne Box", function() assert(not music.play("funk.mp3"), "spielt ohne Box") end)
                check("Frequenz", function() assert(not pcall(music.broadcast, 100) and not pcall(music.tune, 0)) end)
                check("senden", function()
                  local ram = hw.getRamUsed()
                  assert(music.broadcast(61))
                  assert(music.play("funk.mp3"))
                  local st = music.getState()
                  assert(st.playing and st.speakers == 0 and st.broadcast == 61, tostring(st.broadcast))
                  assert(hw.getRamUsed() - ram > 200000, "RAM")
                end)
                for i = 1, 4 do os.pullEvent("music_end") if i < 4 then music.play("funk.mp3") end end
                check("aus", function()
                  assert(music.broadcast() and music.getState().broadcast == nil)
                end)
                """);
        TestRig.script(h, 9782, """
                for i = 1, 60 do if enet.isAvailable() then break end sleep(0.1) end
                check("Lautstärke am Radio", function()
                  local r = peripheral.find("radio")
                  assert(r.getVolume() == 100 and r.setVolume(250) == 100 and r.setVolume(35) == 35 and r.getState().volume == 35)
                end)
                check("einstellen", function() assert(music.tune(61) and music.getState().tuned == 61) end)
                check("empfangen", function()
                  for i = 1, 80 do if music.getState().playing then break end sleep(0.1) end
                  local st = music.getState()
                  assert(st.playing and st.title == "funk" and st.speakers == 1, tostring(st.title) .. " " .. st.speakers)
                  assert(not music.pause(), "Empfang lässt sich anhalten")
                end)
                check("Signal weg", function()
                  local wecker = os.startTimer(16)
                  while true do
                    local ev, f, titel = os.pullEvent()
                    assert(not (ev == "timer" and f == wecker), "kein music_signal")
                    if ev == "music_signal" and titel == nil then assert(f == 61) break end
                  end
                  music.tune()
                  assert(music.getState().tuned == nil)
                end)
                """);
        boolean[] seen = new boolean[2];
        h.onEachTick(() -> {
            seen[0] |= on.isPlaying() && on.title().equals("funk");
            RadioBlockEntity m = de.marcel1853.crazypc.gametest.PortTests.be(h, modemA, RadioBlockEntity.class);
            seen[1] |= m.onAir() && m.drain() == RadioKind.MODEM.drain + 4;
            h.assertTrue(!off.isPlaying(), "Radio auf anderer Frequenz spielt");
        });
        h.runAfterDelay(5, () -> {
            recv.getComputer().turnOn();
            send.getComputer().turnOn();
        });
        h.succeedWhen(() -> {
            NetTests.passed(h, 9781, send.getComputer().terminal);
            NetTests.passed(h, 9782, recv.getComputer().terminal);
            h.assertTrue(loud.volume() == 35 && loud.saveWithoutMetadata(h.getLevel().registryAccess()).getInt("Volume") == 35 && on.volume() == 100, "Lautstärke je Radio");
            h.assertTrue(seen[0], "Radio hat nicht empfangen");
            h.assertTrue(seen[1], "Senden kostet keinen zusätzlichen Strom");
            h.assertTrue(!on.isPlaying(), "Radio spielt ohne Sender weiter");
        });
    }

    /** Weiterleitung: Radio in 200 Blöcken hört das Funkmodul (64) erst, wenn dazwischen Antenne bzw. Mast stehen. */
    static void relais(GameTestHelper h) {
        BlockPos a = new BlockPos(1, 60, 1), ant = a.offset(60, 0, 0), far = a.offset(200, 0, 0), mast = a.offset(0, 0, 60), farZ = a.offset(0, 0, 500);
        for (BlockPos p : new BlockPos[]{a, ant, far, mast, farZ}) force(h, p, true);
        ComputerBlockEntity send = rig(h, a, a.south(), 9787);
        try {
            Files.createDirectories(TestRig.driveDir(h, 9787));
            Files.write(TestRig.driveDir(h, 9787).resolve("funk.mp3"), MusicTests.silentMp3());
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
        TestRig.writeFile(h, 9787, "startup.lua", """
                while not enet.isAvailable() do sleep(0.1) end
                music.broadcast(63)
                while true do music.play("funk.mp3") os.pullEvent("music_end") end""");
        MusicRadioBlockEntity viaAntenna = radio(h, far, 63, MusicRadioBlockEntity.RECEIVE), viaMast = radio(h, farZ, 63, MusicRadioBlockEntity.RECEIVE);
        h.runAfterDelay(5, () -> send.getComputer().turnOn());
        int[] quiet = {0};
        h.succeedWhen(() -> {
            // Erst 60 Ticks lang senden: ohne Relais darf nichts ankommen
            if (quiet[0] < 60) {
                h.assertTrue(send.getComputer().music.state().playing(), "Sender spielt nicht: " + TestRig.screen(send.getComputer().terminal));
                for (BlockPos p : new BlockPos[]{far, farZ}) h.assertTrue(h.getLevel().isPositionEntityTicking(h.absolutePos(p)), "Radio tickt nicht");
                if (viaAntenna.isPlaying() || viaMast.isPlaying()) quiet[0] = -100_000;
                if (++quiet[0] == 60) relays(h, ant, mast);
            }
            h.assertTrue(quiet[0] >= 60, "Radio empfängt ohne Relais oder Wartezeit läuft: " + quiet[0]);
            h.assertTrue(viaAntenna.isPlaying() && viaAntenna.title().equals("funk"), "Antenne leitet Musik nicht weiter");
            h.assertTrue(viaMast.isPlaying(), "Mast leitet Musik nicht weiter");
            send.getComputer().shutdown();
            for (BlockPos p : new BlockPos[]{a, ant, far, mast, farZ}) force(h, p, false);
        });
    }

    private static void relays(GameTestHelper h, BlockPos ant, BlockPos mast) {
        h.setBlock(ant.below(), ModBlocks.CREATIVE_ENERGY.get());
        h.setBlock(ant, ModBlocks.RADIO_ANTENNA.get());
        h.setBlock(mast.below(), ModBlocks.CREATIVE_ENERGY.get());
        h.setBlock(mast, ModBlocks.RADIO_MAST.get());
        h.setBlock(mast.above(), ModBlocks.RADIO_MAST_SEGMENT.get());
        h.setBlock(mast.above(2), ModBlocks.RADIO_MAST_TOP.get());
    }

    private static void force(GameTestHelper h, BlockPos p, boolean on) {
        var c = new net.minecraft.world.level.ChunkPos(h.absolutePos(p));
        h.getLevel().setChunkForced(c.x, c.z, on);
        // Nachbarn gleich mitladen: nur dann tickt der Chunk schon nach wenigen Ticks
        if (on) for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) h.getLevel().getChunk(c.x + x, c.z + z);
    }

    /** Daten und Bilder: kommen in der Nähe heil an, Bandbreite bremst, falsche Frequenz bleibt stumm. */
    static void daten(GameTestHelper h) {
        BlockPos a = new BlockPos(1, 2, 1), b = new BlockPos(6, 2, 6);
        ComputerBlockEntity send = rig(h, a, a.south(), 9785), recv = rig(h, b, b.north(), 9786);
        TestRig.script(h, 9785, """
                for i = 1, 60 do if enet.isAvailable() then break end sleep(0.1) end
                check("Grenzen", function()
                  assert(broadcast.getBandwidth() == 4096 and broadcast.getSize({"abcd", true}) == 9, broadcast.getSize({"abcd", true}))
                  assert(not pcall(broadcast.send, 0, "x") and not pcall(broadcast.send, 5, print))
                  assert(not broadcast.send(71, ("x"):rep(20000)), "zu groß ging durch")
                end)
                sleep(2)
                check("Bandbreite", function()
                  local t = os.clock()
                  assert(broadcast.send(72, "falsche Frequenz"))
                  assert(broadcast.send(71, {bild = {"0f0", "f0f"}, n = 7}))
                  for i = 1, 3 do assert(broadcast.send(71, ("x"):rep(4096))) end
                  local d = os.clock() - t
                  assert(d >= 1.8 and d < 3.5, "Dauer " .. d)
                end)
                """);
        TestRig.script(h, 9786, """
                for i = 1, 60 do if broadcast.open(71) then break end sleep(0.1) end
                check("Bild", function()
                  local d, q, von, f = broadcast.receive(nil, 12)
                  assert(d and f == 71 and q == 1 and type(von) == "number", tostring(f) .. " " .. tostring(q))
                  assert(d.n == 7 and d.bild[1] == "0f0" and d.bild[2] == "f0f")
                end)
                check("Text", function() assert(broadcast.receive(71, 5) == ("x"):rep(4096)) end)
                check("zu", function()
                  broadcast.close(71)
                  assert(not broadcast.isOpen(71))
                end)
                check("vergrößern", function()
                  gpu.clear(colors.black)
                  gpu.drawImage(3, 3, {"e "}, 2)
                  assert(gpu.getPixel(4, 4) == colors.red and gpu.getPixel(5, 4) == colors.black)
                end)
                """);
        recv.getParts().setItem(6, TestRig.part(PartKind.GPU_2));
        h.runAfterDelay(5, () -> {
            recv.getComputer().turnOn();
            send.getComputer().turnOn();
        });
        h.succeedWhen(() -> {
            NetTests.passed(h, 9785, send.getComputer().terminal);
            NetTests.passed(h, 9786, recv.getComputer().terminal);
        });
    }

    /** Signal: bis zur halben Reichweite 1, am Rand 0, darüber nichts; Rauschen trifft etwa den erwarteten Anteil. */
    static void rauschen(GameTestHelper h) {
        double[] want = {1, 1, 0.5, 0, 0};
        int[] x = {10, 32, 48, 64, 65};
        for (int i = 0; i < x.length; i++) {
            double q = DataBroadcast.quality(RadioKind.MODEM, BlockPos.ZERO, 64, RadioKind.MODEM, new BlockPos(x[i], 0, 0));
            h.assertTrue(Math.abs(q - want[i]) < 1e-9, x[i] + " Blöcke: " + q);
        }
        String row = "7".repeat(10_000);
        String noisy = (String) DataBroadcast.damage(row, 0.3, new Random(1));
        long bad = noisy.chars().filter(c -> c != '7').count();
        h.assertTrue(noisy.length() == row.length() && bad > 2_500 && bad < 3_100, "gestört: " + bad);
        h.assertTrue(noisy.chars().allMatch(c -> Character.digit(c, 16) >= 0), "Bildzeile enthält fremde Zeichen");
        h.assertTrue(DataBroadcast.damage(row, 0, new Random(1)).equals(row), "ohne Verlust verändert");
        h.succeed();
    }
}
