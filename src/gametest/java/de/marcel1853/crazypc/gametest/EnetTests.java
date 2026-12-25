package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.enet.EnderMenu;
import de.marcel1853.crazypc.enet.EnetCrypt;
import de.marcel1853.crazypc.enet.EnetNetwork;
import de.marcel1853.crazypc.enet.MastPartBlock;
import de.marcel1853.crazypc.enet.RadioBlockEntity;
import de.marcel1853.crazypc.enet.RadioKind;
import de.marcel1853.crazypc.security.PlayerRef;
import de.marcel1853.crazypc.security.SecurityBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.UUID;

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
                check("an alle", function() assert(enet.broadcast("rundruf", "test") >= 1, "broadcast") end)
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
            RadioBlockEntity r = de.marcel1853.crazypc.gametest.PortTests.be(h, base, RadioBlockEntity.class);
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
            RadioBlockEntity r = de.marcel1853.crazypc.gametest.PortTests.be(h, pos, RadioBlockEntity.class);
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

    /** Fenster des Ender-Senders: Treibstoff einlegen, übrige Nachrichten, Weiterleiten umschalten, alles zurückholen. */
    static void enderFenster(GameTestHelper h) {
        BlockPos pos = new BlockPos(2, 1, 2);
        h.setBlock(pos, ModBlocks.ENDER_TRANSMITTER.get());
        h.runAfterDelay(2, () -> {
            RadioBlockEntity r = de.marcel1853.crazypc.gametest.PortTests.be(h, pos, RadioBlockEntity.class);
            var player = h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
            EnderMenu menu = new EnderMenu(1, player.getInventory(), r);
            h.assertTrue(!menu.getSlot(0).mayPlace(new ItemStack(Items.DIRT)), "Erde passt in den Treibstoffplatz");
            menu.getSlot(0).set(new ItemStack(Items.BLAZE_ROD, 3));
            menu.broadcastChanges();
            h.assertTrue(!menu.getSlot(0).hasItem() && menu.messages(0) == 48 && menu.messages(1) == 0, "Nether: " + menu.messages(0) + ", End: " + menu.messages(1));
            h.assertTrue(menu.messages(2) == -1, "eigene Dimension kostet: " + menu.messages(2));
            r.payFuel(Level.NETHER);
            h.assertTrue(menu.messages(0) == 47, "nach einer Nachricht: " + menu.messages(0));
            menu.clickMenuButton(player, EnderMenu.RELAY);
            h.assertTrue(!menu.relay() && !r.forwards(EnetNetwork.message(1, -1, "x", null, null)), "leitet noch weiter");
            menu.clickMenuButton(player, EnderMenu.TAKE);
            h.assertTrue(player.getInventory().countItem(Items.BLAZE_ROD) == 2 && menu.messages(0) == 15, "zurück: " + player.getInventory().countItem(Items.BLAZE_ROD));
            h.succeed();
        });
    }

    /** Verschlüsselung: Fremde lesen nichts mit, weder mit Schlüssel noch mit Sicherheitsblock; Erlaubte schon. */
    static void verschluesselt(GameTestHelper h) {
        BlockPos[] pcs = {new BlockPos(1, 1, 1), new BlockPos(1, 1, 5), new BlockPos(6, 1, 5)};
        ComputerBlockEntity[] pc = new ComputerBlockEntity[3];
        for (int i = 0; i < 3; i++) {
            pc[i] = TestRig.computer(h, pcs[i], 9903 + i);
            TestRig.power(h, pcs[i]);
            h.setBlock(pcs[i].south().below(), ModBlocks.CREATIVE_ENERGY.get());
            h.setBlock(pcs[i].south(), ModBlocks.RADIO_MODEM.get());
        }
        PlayerRef me = new PlayerRef(UUID.randomUUID(), "Ich"), other = new PlayerRef(UUID.randomUUID(), "Fremder");
        SecurityBlockEntity[] lock = new SecurityBlockEntity[2];
        for (int i = 0; i < 2; i++) {   // zwei Netze mit Sicherheitsblock, der dritte Computer hat keinen
            NetTests.conduit(h, pcs[i].east(), 14);
            h.setBlock(pcs[i].east(2), ModBlocks.SECURITY_BLOCK.get());
            lock[i] = de.marcel1853.crazypc.gametest.PortTests.be(h, pcs[i].east(2), SecurityBlockEntity.class);
            lock[i].energy.set(SecurityBlockEntity.CAPACITY);
            lock[i].setOwner(i == 0 ? me : other);
        }
        h.runAfterDelay(3, () -> {
            var a = List.of(lock[0]);
            var b = List.of(lock[1]);
            List<SecurityBlockEntity> none = List.of();
            h.assertTrue(lock[0].isPowered() && lock[1].isPowered(), "Sicherheitsblock ohne Strom");
            h.assertTrue(EnetCrypt.readable(null, none, null, none) && EnetCrypt.readable(null, a, null, a), "offen bzw. eigenes Netz");
            h.assertTrue(!EnetCrypt.readable(null, a, null, none) && !EnetCrypt.readable(null, none, null, a), "ungeschützter Fremder");
            h.assertTrue(EnetCrypt.readable("k", a, "k", none) && !EnetCrypt.readable("k", none, "x", none) && !EnetCrypt.readable("k", none, null, none), "Schlüssel");
            h.assertTrue(!EnetCrypt.readable(null, a, null, b), "fremdes Netz");
            lock[0].put(other, true);
            h.assertTrue(!EnetCrypt.readable(null, a, null, b), "einseitig erlaubt");
            lock[1].put(me, true);
            h.assertTrue(EnetCrypt.readable(null, a, null, b) && EnetCrypt.readable(null, b, null, a), "gegenseitig erlaubt");
            for (ComputerBlockEntity c : pc) c.getComputer().turnOn();
        });
        // Computer 0 und 1 dürfen sich lesen, Computer 2 steht daneben und bekommt nichts; erst mit gemeinsamem Schlüssel
        TestRig.script(h, 9903, """
                for i = 1, 60 do if enet.open() then break end sleep(0.1) end
                check("verschlüsselt", function() assert(enet.isEncrypted(), "offen") end)
                local id
                for i = 1, 80 do id = enet.lookup("krypto", "b") if id then break end sleep(0.1) end
                check("nur Erlaubte", function() assert(id and select("#", enet.lookup("krypto")) == 1, "Fremder gefunden") end)
                check("rundruf", function() assert(enet.broadcast("geheim", "krypto") == 1, "falsche Anzahl") end)
                enet.setKey("abc")
                check("schlüssel", function()
                  for i = 1, 80 do if enet.broadcast("mit", "krypto") == 1 then return end sleep(0.1) end
                  error("niemand mit Schlüssel")
                end)
                """);
        TestRig.script(h, 9904, """
                for i = 1, 60 do if enet.open() then break end sleep(0.1) end
                enet.host("krypto", "b")
                local _, msg, _, secret = enet.receive("krypto", 10)
                check("gelesen", function() assert(msg == "geheim" and secret == true, tostring(msg)) end)
                """);
        TestRig.script(h, 9905, """
                for i = 1, 60 do if enet.open() then break end sleep(0.1) end
                enet.host("krypto", "c")
                check("offen", function() assert(not enet.isEncrypted(), "verschlüsselt") end)
                local _, msg = enet.receive("krypto", 3)
                check("nichts mitgelesen", function() assert(msg == nil, tostring(msg)) end)
                enet.setKey("abc")
                local _, msg2, _, secret = enet.receive("krypto", 8)
                check("mit Schlüssel", function() assert(msg2 == "mit" and secret == true, tostring(msg2)) end)
                """);
        h.succeedWhen(() -> {
            for (int i = 0; i < 3; i++) NetTests.passed(h, 9903 + i, pc[i].getComputer().terminal);
        });
    }
}
