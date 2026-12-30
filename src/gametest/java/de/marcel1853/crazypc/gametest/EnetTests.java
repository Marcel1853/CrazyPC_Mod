package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.core.init.ModItems;
import de.marcel1853.crazypc.enet.DimensionNames;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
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
        // Direkt und über eine Leitung angeschlossen: Fällt eine Verbindung weg, bleibt der Empfang
        RadioBlockEntity radio = de.marcel1853.crazypc.gametest.PortTests.be(h, a.south(), RadioBlockEntity.class);
        radio.attach(pcA.getComputer(), "probe_1");
        radio.attach(pcA.getComputer(), "probe_2");
        radio.detach(pcA.getComputer(), "probe_1");
        h.assertTrue(radio.computers().contains(pcA.getComputer()), "Empfang weg, obwohl noch eine Leitung da ist");
        radio.detach(pcA.getComputer(), "probe_2");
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

    private static ItemStack shard(String dim, int n) {
        ItemStack s = new ItemStack(ModItems.DIMENSION_SHARD.get(), n);
        if (dim != null) s.set(ModComponents.DIMENSION.get(), DimensionNames.key(dim));
        return s;
    }

    /** Ender-Sender: Das Item bestimmt die eine Zielwelt, 1 Lohenrute reicht für 16 Nachrichten, ein anderes Item stellt um. */
    static void treibstoff(GameTestHelper h) {
        BlockPos pos = new BlockPos(2, 1, 2);
        h.setBlock(pos, ModBlocks.ENDER_TRANSMITTER.get());
        h.runAfterDelay(2, () -> {
            RadioBlockEntity r = de.marcel1853.crazypc.gametest.PortTests.be(h, pos, RadioBlockEntity.class);
            List<ItemStack> back = new ArrayList<>();
            h.assertTrue(r.target() == null && !r.payFuel(), "Ziel ohne Item");
            h.assertTrue(r.addFuel(new ItemStack(Items.DIRT), back) == 0 && r.addFuel(shard(null, 4), back) == 0, "Erde oder leerer Splitter angenommen");
            h.assertTrue(r.addFuel(new ItemStack(Items.BLAZE_ROD), back) == 1 && r.target() == Level.NETHER, "Lohenrute → Nether: " + r.target());
            for (int i = 0; i < 16; i++) h.assertTrue(r.payFuel(), "Nachricht " + (i + 1));
            h.assertFalse(r.payFuel(), "17. Nachricht ohne Treibstoff");
            r.addFuel(new ItemStack(Items.BLAZE_ROD, 5), back);
            h.assertTrue(r.addFuel(new ItemStack(Items.GRASS_BLOCK, 3), back) == 3 && r.target() == Level.OVERWORLD, "Grasblock → Oberwelt: " + r.target());
            h.assertTrue(back.size() == 1 && back.getFirst().is(Items.BLAZE_ROD) && back.getFirst().getCount() == 5, "Lohenruten nicht zurück: " + back);
            back.clear();
            // Welt einer anderen Mod: Splitter merkt sie sich, auch über Speichern und Laden
            r.addFuel(shard("testmod:mond", 7), back);
            r.payFuel();
            String saved = r.saveWithoutMetadata(h.getLevel().registryAccess()).getString("Fuel");
            h.assertTrue(saved.startsWith("crazypc:dimension_shard@testmod:mond=6=15;"), "gespeichert: " + saved);
            h.setBlock(pos.east(), ModBlocks.ENDER_TRANSMITTER.get());
            load(h, pos.east(), saved);
            RadioBlockEntity copy = de.marcel1853.crazypc.gametest.PortTests.be(h, pos.east(), RadioBlockEntity.class);
            h.assertTrue(copy.target() == DimensionNames.key("testmod:mond"), "geladen: " + copy.target());
            List<ItemStack> out = copy.takeAllFuel();
            h.assertTrue(out.size() == 1 && ItemStack.isSameItemSameComponents(out.getFirst(), shard("testmod:mond", 1)) && out.getFirst().getCount() == 6, "herausgenommen: " + out);
            // Sender aus einer älteren Version mit zwei Sorten: die erste zählt, beide kommen heraus
            load(h, pos.east(), "minecraft:ender_pearl=16=3;minecraft:blaze_rod=80=0;");
            h.assertTrue(copy.target() == Level.END, "alter Sender: " + copy.target());
            h.assertTrue(copy.takeAllFuel().stream().mapToInt(ItemStack::getCount).sum() == 96, "alter Sender gibt nicht alles heraus");
            h.assertTrue(DimensionNames.name(DimensionNames.key("twilightforest:twilight_forest")).getString().equals("Twilight Forest"), "Name der Welt");
            h.assertTrue(r.forwards(EnetNetwork.message(1, -1, "x", "chat", null)), "Relais leitet nicht weiter");
            h.succeed();
        });
    }

    private static void load(GameTestHelper h, BlockPos pos, String fuel) {
        BlockPos p = h.absolutePos(pos);
        var server = h.getLevel().getServer();
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withLevel(h.getLevel()).withSuppressedOutput(),
                "data merge block " + p.getX() + " " + p.getY() + " " + p.getZ() + " {Fuel:\"" + fuel + "\"}");
    }

    /** Weltensplitter: Rechtsklick merkt sich die Welt; eine andere überschreibt er nur beim Schleichen. */
    static void splitter(GameTestHelper h) {
        var player = h.makeMockServerPlayerInLevel();
        player.setItemInHand(InteractionHand.MAIN_HAND, shard(null, 5));
        ItemStack held = player.getMainHandItem();
        held.use(h.getLevel(), player, InteractionHand.MAIN_HAND);
        h.assertTrue(held.get(ModComponents.DIMENSION.get()) == Level.OVERWORLD && held.getCount() == 5, "gemerkt: " + held.getComponents());
        held.set(ModComponents.DIMENSION.get(), Level.END);
        held.use(h.getLevel(), player, InteractionHand.MAIN_HAND);
        h.assertTrue(held.get(ModComponents.DIMENSION.get()) == Level.END, "ohne Schleichen überschrieben");
        player.setShiftKeyDown(true);
        held.use(h.getLevel(), player, InteractionHand.MAIN_HAND);
        h.assertTrue(held.get(ModComponents.DIMENSION.get()) == Level.OVERWORLD, "mit Schleichen nicht umgestellt");
        player.discard();
        h.succeed();
    }

    /** Fenster des Ender-Senders: Item einlegen, Ziel und übrige Nachrichten, umstellen, Weiterleiten, alles zurückholen. */
    static void enderFenster(GameTestHelper h) {
        BlockPos pos = new BlockPos(2, 1, 2);
        h.setBlock(pos, ModBlocks.ENDER_TRANSMITTER.get());
        h.runAfterDelay(2, () -> {
            RadioBlockEntity r = de.marcel1853.crazypc.gametest.PortTests.be(h, pos, RadioBlockEntity.class);
            var player = h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
            EnderMenu menu = new EnderMenu(1, player.getInventory(), r);
            h.assertTrue(!menu.getSlot(0).mayPlace(new ItemStack(Items.DIRT)) && menu.target() == null, "Erde passt in den Treibstoffplatz");
            menu.getSlot(0).set(new ItemStack(Items.GRASS_BLOCK, 2));
            menu.broadcastChanges();
            h.assertTrue(menu.target() == Level.OVERWORLD && menu.messages() == EnderMenu.SAME_WORLD, "eigene Welt: " + menu.target() + " " + menu.messages());
            menu.getSlot(0).set(new ItemStack(Items.BLAZE_ROD, 3));
            menu.broadcastChanges();
            h.assertTrue(!menu.getSlot(0).hasItem() && menu.target() == Level.NETHER && menu.messages() == 48 && menu.fuelCount() == 3, "Nether: " + menu.target() + " " + menu.messages());
            h.assertTrue(player.getInventory().countItem(Items.GRASS_BLOCK) == 2, "Grasblöcke nicht zurück");
            r.payFuel();
            h.assertTrue(menu.messages() == 47, "nach einer Nachricht: " + menu.messages());
            menu.clickMenuButton(player, EnderMenu.RELAY);
            h.assertTrue(!menu.relay() && !r.forwards(EnetNetwork.message(1, -1, "x", null, null)), "leitet noch weiter");
            menu.clickMenuButton(player, EnderMenu.TAKE);
            h.assertTrue(player.getInventory().countItem(Items.BLAZE_ROD) == 2 && menu.messages() == 15, "zurück: " + player.getInventory().countItem(Items.BLAZE_ROD));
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
