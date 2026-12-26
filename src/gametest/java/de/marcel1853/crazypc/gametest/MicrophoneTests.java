package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.block.SpeakerBlockEntity;
import de.marcel1853.crazypc.computer.PartKind;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.microphone.MicSound;
import de.marcel1853.crazypc.microphone.MicStandBlock;
import de.marcel1853.crazypc.microphone.MicrophoneBlockEntity;
import de.marcel1853.crazypc.station.StationBlock;
import de.marcel1853.crazypc.music.VoiceBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Mikrofon: wann es bereit ist, wer was aus welcher Box hört, Lua und die Lautstärke der Stimme. */
final class MicrophoneTests {
    private MicrophoneTests() {
    }

    /** Computer mit zwei Boxen: Umkreis, Mithören, lauteste Box, Ereignis, leisere Musik und Ausschalten. */
    static void durchsage(GameTestHelper h) {
        BlockPos pc = new BlockPos(3, 2, 3), at = pc.north();
        ComputerBlockEntity be = SoundCardTests.rig(h, pc, 9763, PartKind.SOUND_CARD_1);
        h.setBlock(at, ModBlocks.MICROPHONE.get());
        MicrophoneBlockEntity mic = de.marcel1853.crazypc.gametest.PortTests.be(h, at, MicrophoneBlockEntity.class);
        TestRig.script(h, 9763, """
                local m = peripheral.find("microphone")
                check("Werte", function()
                  assert(m.isOn() and m.getVolume() == 100 and m.getRange() == 3 and m.getTalker() == nil)
                  m.setVolume(999) m.setRange(0)
                  assert(m.getVolume() == 200 and m.getRange() == 1)
                  m.setVolume(100) m.setRange(3) m.setOn(false)
                  assert(not m.isOn())
                  m.setOn(true)
                end)
                check("Musik", function() assert(music.play("lied.wav")) end)
                """);
        Vec3 here = h.absoluteVec(Vec3.atCenterOf(at));
        mic.refresh();
        h.assertTrue(MicSound.find(h.getLevel(), here) == null, "bereit, obwohl der Computer aus ist");
        CrazyGameTests.bootLater(h, be);
        int[] step = {0};
        h.succeedWhen(() -> {
            String res = TestRig.readFile(h, 9763, "ergebnis.txt");
            h.assertTrue(res != null && res.contains("FERTIG") && !res.contains("FEHLER"), "Ergebnis: " + res + " / " + TestRig.screen(be.getComputer().terminal));
            if (step[0] == 0) {
                ears(h, mic, here, de.marcel1853.crazypc.gametest.PortTests.be(h, pc.east(), SpeakerBlockEntity.class));
                mic.heard("Test");
                step[0] = 1;
            }
            h.assertTrue(h.getBlockState(at).getValue(StationBlock.ON), "Lampe aus");
            if (step[0] == 1) {
                h.assertTrue(be.getComputer().music.isQuiet(), "Musik nicht leiser");
                step[0] = 2;
            }
            h.assertTrue(!be.getComputer().music.isQuiet(), "Musik bleibt leise");
            h.getLevel().removeBlock(h.absolutePos(at), false);
            h.assertTrue(MicSound.find(h.getLevel(), here) == null, "abgebaut, aber noch aktiv");
        });
    }

    private static void ears(GameTestHelper h, MicrophoneBlockEntity mic, Vec3 here, SpeakerBlockEntity east) {
        mic.refresh();
        MicSound.Live l = MicSound.find(h.getLevel(), here.add(0, 0, -2.5));
        h.assertTrue(l != null && l.mic() == mic && l.boxes().size() == 2, "nicht bereit oder Boxen fehlen: " + l);
        MicSound.Live far = MicSound.find(h.getLevel(), here.add(0, 0, -3.5));
        h.assertTrue(far == null || far.mic() != mic, "hört zu weit");
        h.assertTrue(MicSound.target(l, true, here, here) == null, "Sprecher hört sich selbst");
        h.assertTrue(MicSound.target(l, false, here, here.add(5, 0, 0)) == null, "Nachbar hört doppelt");
        h.assertTrue(MicSound.target(l, false, here, here.add(500, 0, 0)) == null, "zu weit weg");
        MicSound.Box right = MicSound.target(l, false, here, here.add(20, 0, 0)), left = MicSound.target(l, false, here, here.add(-20, 0, 0));
        h.assertTrue(right != null && left != null && right.pos().x > left.pos().x, "nicht die nächste Box");
        east.setVolume(0);
        mic.refresh();
        l = MicSound.find(h.getLevel(), here);
        h.assertTrue(l != null && l.boxes().size() == 1, "stumme Box spielt mit");
        east.setVolume(100);
        mic.refresh();
    }

    /** Der Ständer kann dasselbe wie das Tischmikrofon, auch am Netzwerkkabel. */
    static void staender(GameTestHelper h) {
        BlockPos pc = new BlockPos(3, 2, 3), at = pc.north(2);
        ComputerBlockEntity be = SoundCardTests.rig(h, pc, 9764, PartKind.SOUND_CARD_1);
        ConduitTests.line(h, pc.north(), 5);
        h.setBlock(at, ModBlocks.MICROPHONE_STAND.get());
        MicrophoneBlockEntity mic = de.marcel1853.crazypc.gametest.PortTests.be(h, at, MicrophoneBlockEntity.class);
        h.runAfterDelay(5, () -> be.getComputer().turnOn());
        h.succeedWhen(() -> {
            MicSound.Live l = MicSound.find(h.getLevel(), h.absoluteVec(Vec3.atCenterOf(at)).add(0, 1.1, -1.5));
            h.assertTrue(l != null && l.mic() == mic && l.boxes().size() == 2, "Ständer nicht bereit");
            // zwei Blöcke hoch: oben abbauen nimmt beide weg und gibt genau einen Ständer zurück
            BlockPos low = h.absolutePos(at);
            h.getLevel().setBlock(low.above(), h.getBlockState(at).setValue(MicStandBlock.UPPER, true), 3);
            h.assertTrue(h.getLevel().getBlockEntity(low.above()) == null, "oben noch ein Gerät");
            h.getLevel().destroyBlock(low.above(), true);
            h.assertTrue(h.getLevel().getBlockState(low).isAir(), "untere Hälfte bleibt stehen");
            int drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(low).inflate(2)).stream()
                    .filter(e -> e.getItem().is(ModBlocks.MICROPHONE_STAND.get().asItem())).mapToInt(e -> e.getItem().getCount()).sum();
            h.assertTrue(drops == 1, "Ständer fallen gelassen: " + drops);
        });
    }

    /** Lauter ohne hartes Abschneiden, leiser genau im Verhältnis. */
    static void stimme(GameTestHelper h) {
        for (String s : List.of(VoiceBridge.RADIO_ID, VoiceBridge.RADIO_NAME, VoiceBridge.MIC_ID, VoiceBridge.MIC_NAME)) {
            h.assertTrue(s.length() <= VoiceBridge.MAX_CATEGORY, "zu lang für die Voice-Mod: " + s);
        }
        short[] in = {0, 1000, -1000, 20000, 32767, -32768};
        short[] half = MicSound.amplify(in, 0.5f), twice = MicSound.amplify(in, 2);
        h.assertTrue(half[0] == 0 && Math.abs(half[1] - 500) <= 1 && Math.abs(half[3] - 10000) <= 1, "leiser: " + half[1] + " " + half[3]);
        h.assertTrue(Math.abs(twice[1] - 2000) <= 1 && twice[2] == -twice[1], "lauter: " + twice[1]);
        h.assertTrue(twice[3] > 22000 && twice[4] >= twice[3] && twice[4] < 32767 && twice[5] < -22000, "Grenze: " + twice[3] + " " + twice[4]);
        h.succeed();
    }
}
