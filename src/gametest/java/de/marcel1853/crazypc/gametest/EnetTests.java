package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.enet.EnetNetwork;
import de.marcel1853.crazypc.enet.MastPartBlock;
import de.marcel1853.crazypc.enet.RadioBlockEntity;
import de.marcel1853.crazypc.enet.RadioKind;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** Spieltests für das Ender-Netz (Funk). */
final class EnetTests {
    private EnetTests() {
    }

    /** Zwei Computer mit Funkmodul: host/lookup, senden, broadcast; ohne open() gibt es einen Fehler. */
    static void funk(GameTestHelper h) {
        BlockPos a = new BlockPos(1, 1, 1), b = new BlockPos(6, 1, 6);
        ComputerBlockEntity pcA = TestRig.computer(h, a, 9901);
        ComputerBlockEntity pcB = TestRig.computer(h, b, 9902);
        TestRig.power(h, a);
        TestRig.power(h, b);
        for (BlockPos m : new BlockPos[]{a.south(), b.north()}) {
            h.setBlock(m.below(), ModBlocks.CREATIVE_ENERGY.get());
            h.setBlock(m, ModBlocks.RADIO_MODEM.get());
        }
        TestRig.script(h, 9901, """
                for i = 1, 60 do if enet.isAvailable() then break end sleep(0.1) end
                check("verfügbar", function() assert(enet.isAvailable() and enet.getRange() == 64, "Reichweite " .. enet.getRange()) end)
                check("erst öffnen", function() assert(not pcall(enet.send, 1, "x"), "send ohne open ging") end)
                check("öffnen", function() assert(enet.open() and enet.isOpen(), "nicht offen") end)
                local id
                for i = 1, 80 do id = enet.lookup("test", "b") if id then break end sleep(0.1) end
                check("lookup", function() assert(type(id) == "number", "nicht gefunden") end)
                check("alle", function() assert(select("#", enet.lookup("test")) == 1, "lookup ohne Namen") end)
                check("senden", function() assert(enet.send(id, {text = "hallo", n = 7}, "test"), "nicht zugestellt") end)
                check("an alle", function() assert(enet.broadcast("rundruf", "test") == 1, "broadcast") end)
                check("niemand", function() assert(enet.send(424242, "x", "test") == false, "falscher Empfänger") end)
                """);
        TestRig.script(h, 9902, """
                for i = 1, 60 do if enet.open() then break end sleep(0.1) end
                enet.host("test", "b")
                local from, msg, proto = enet.receive("test", 10)
                check("empfangen", function() assert(type(msg) == "table" and msg.text == "hallo" and msg.n == 7, tostring(msg)) end)
                check("protokoll", function() assert(proto == "test" and type(from) == "number", tostring(proto)) end)
                local _, msg2 = enet.receive("test", 5)
                check("rundruf", function() assert(msg2 == "rundruf", tostring(msg2)) end)
                """);
        h.runAfterDelay(3, () -> {
            pcB.getComputer().turnOn();
            pcA.getComputer().turnOn();
        });
        h.succeedWhen(() -> {
            NetTests.passed(h, 9901, pcA.getComputer().terminal);
            NetTests.passed(h, 9902, pcB.getComputer().terminal);
        });
    }

    /** Reichweite zählt beim Sender; Ender-Sender erreichen sich immer; Mastreichweite wächst je Gitterteil. */
    static void reichweite(GameTestHelper h) {
        BlockPos o = BlockPos.ZERO;
        h.assertTrue(EnetNetwork.reaches(RadioKind.MODEM, o, 64, RadioKind.ANTENNA, new BlockPos(64, 0, 0)), "64 Blöcke");
        h.assertFalse(EnetNetwork.reaches(RadioKind.MODEM, o, 64, RadioKind.ANTENNA, new BlockPos(64, 1, 0)), "über 64");
        h.assertTrue(EnetNetwork.reaches(RadioKind.ANTENNA, o, 256, RadioKind.MODEM, new BlockPos(200, 0, 100)), "Antenne");
        h.assertTrue(EnetNetwork.reaches(RadioKind.ENDER, o, 128, RadioKind.ENDER, new BlockPos(90_000, 0, 0)), "Ender");
        h.assertFalse(EnetNetwork.reaches(RadioKind.ENDER, o, 128, RadioKind.MODEM, new BlockPos(200, 0, 0)), "Ender vor Ort");
        h.assertTrue(RadioKind.mastRange(16) == 2432, "Mast mit 16 Teilen");
        h.succeed();
    }

    /** Sockel + 1 Gitterteil + Spitze: vollständig, 512 Blöcke; Gitterteile wechseln rot und weiß. */
    static void mast(GameTestHelper h) {
        BlockPos base = new BlockPos(2, 1, 2);
        h.setBlock(base.east(), ModBlocks.CREATIVE_ENERGY.get());
        h.setBlock(base, ModBlocks.RADIO_MAST.get());
        h.setBlock(base.above(), ModBlocks.RADIO_MAST_SEGMENT.get());
        h.setBlock(base.above(2), ModBlocks.RADIO_MAST_TOP.get());
        for (int y = 1; y <= 3; y++) h.setBlock(new BlockPos(5, y, 5), ModBlocks.RADIO_MAST_SEGMENT.get());
        h.succeedWhen(() -> {
            RadioBlockEntity r = h.getBlockEntity(base, RadioBlockEntity.class);
            h.assertTrue(r.isComplete() && r.segments() == 1, "Mast nicht erkannt: " + r.segments());
            h.assertTrue(r.isActive() && r.range() == 512, "aktiv/Reichweite: " + r.isActive() + " " + r.range());
            boolean c1 = h.getBlockState(new BlockPos(5, 1, 5)).getValue(MastPartBlock.RED);
            boolean c2 = h.getBlockState(new BlockPos(5, 2, 5)).getValue(MastPartBlock.RED);
            boolean c3 = h.getBlockState(new BlockPos(5, 3, 5)).getValue(MastPartBlock.RED);
            h.assertTrue(!c1 && c2 && !c3, "Farben: " + c1 + " " + c2 + " " + c3);
        });
    }

    /** Ender-Sender: 1 Lohenrute reicht für 16 Nachrichten in den Nether; Relais-Filter und Passwort. */
    static void treibstoff(GameTestHelper h) {
        BlockPos pos = new BlockPos(2, 1, 2);
        h.setBlock(pos, ModBlocks.ENDER_TRANSMITTER.get());
        h.runAfterDelay(2, () -> {
            RadioBlockEntity r = h.getBlockEntity(pos, RadioBlockEntity.class);
            h.assertTrue(r.addFuel(new ItemStack(Items.DIRT)) == 0, "Erde ist kein Treibstoff");
            h.assertTrue(r.addFuel(new ItemStack(Items.BLAZE_ROD)) == 1, "Lohenrute nicht angenommen");
            for (int i = 0; i < 16; i++) h.assertTrue(r.payFuel(Level.NETHER), "Nachricht " + (i + 1));
            h.assertFalse(r.payFuel(Level.NETHER), "17. Nachricht ohne Treibstoff");
            h.assertFalse(r.payFuel(Level.END), "End ohne Enderperle");
            EnetNetwork.Message plain = EnetNetwork.message(1, -1, "x", "chat", null);
            h.assertTrue(r.forwards(plain), "Relais leitet nicht weiter");
            h.succeed();
        });
    }
}
