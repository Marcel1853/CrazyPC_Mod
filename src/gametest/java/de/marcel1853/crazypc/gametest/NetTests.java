package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.block.ComputerUnit;
import de.marcel1853.crazypc.block.PumpBlockEntity;
import de.marcel1853.crazypc.block.ServerRackBlockEntity;
import de.marcel1853.crazypc.block.TestAccess;
import de.marcel1853.crazypc.computer.PartKind;
import de.marcel1853.crazypc.conduit.ConduitBlockEntity;
import de.marcel1853.crazypc.conduit.ConduitTypes;
import de.marcel1853.crazypc.conduit.CoolingLoops;
import de.marcel1853.crazypc.conduit.WiredNetworks;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.core.init.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;

/** Spieltests für Netzwerkkabel, Wasserkühlung und Server-Rack. */
final class NetTests {
    private NetTests() {
    }

    private static final int RED = DyeColor.RED.getId(), LIME = DyeColor.LIME.getId();   // andere Farbgruppe als Rot (fester Platz 3 statt 4)

    /** Leitungsbündel mit den angegebenen Leitungen setzen. */
    static void conduit(GameTestHelper h, BlockPos pos, int... types) {
        h.setBlock(pos, ModBlocks.CONDUIT.get());
        ConduitBlockEntity be = de.marcel1853.crazypc.gametest.PortTests.be(h, pos, ConduitBlockEntity.class);
        for (int t : types) be.add(t);
    }

    /** Feste Plätze: jede Art liegt überall gleich, auch allein; zwei Netzwerkkabel derselben Farbgruppe passen nicht zusammen. */
    static void plaetze(GameTestHelper h) {
        int lime = 5, red = 14, yellow = 4;
        conduit(h, new BlockPos(2, 1, 1), lime);
        conduit(h, new BlockPos(2, 1, 2), ConduitTypes.WATER, ConduitTypes.POWER, lime, red);
        conduit(h, new BlockPos(3, 1, 2), red);
        ConduitBlockEntity alone = de.marcel1853.crazypc.gametest.PortTests.be(h, new BlockPos(2, 1, 1), ConduitBlockEntity.class);
        ConduitBlockEntity bundle = de.marcel1853.crazypc.gametest.PortTests.be(h, new BlockPos(2, 1, 2), ConduitBlockEntity.class);
        h.assertTrue(alone.slotOf(lime) == 2 && bundle.slotOf(lime) == 2, "Limette nicht auf Platz 3");
        h.assertTrue(bundle.slotOf(ConduitTypes.WATER) == 0 && bundle.slotOf(ConduitTypes.POWER) == 1 && bundle.slotOf(red) == 3,
                "Bündel: Wasser " + bundle.slotOf(ConduitTypes.WATER) + ", Strom " + bundle.slotOf(ConduitTypes.POWER) + ", Rot " + bundle.slotOf(red));
        h.assertTrue(de.marcel1853.crazypc.gametest.PortTests.be(h, new BlockPos(3, 1, 2), ConduitBlockEntity.class).slotOf(red) == 3, "Rot allein nicht auf Platz 4");
        h.assertTrue(!alone.canAdd(yellow) && !alone.add(yellow), "Gelb passt neben Limette");
        h.assertTrue(alone.add(red), "Rot passt nicht neben Limette");
        chunkGrenze(h);
        h.succeed();
    }

    /** Leitung an der Chunkgrenze: Kommt der Nachbarchunk dazu, wird das Netz neu gesucht, bei einem fernen nicht. */
    private static void chunkGrenze(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos p = h.absolutePos(new BlockPos(3, 1, 3)).above(30);
        p = new BlockPos(p.getX() | 15, p.getY(), p.getZ());
        level.setBlockAndUpdate(p, ModBlocks.CONDUIT.get().defaultBlockState());
        ((ConduitBlockEntity) level.getBlockEntity(p)).add(RED);
        WiredNetworks.reachable(level, p.below(), false);
        long before = WiredNetworks.version();
        int cx = p.getX() >> 4, cz = p.getZ() >> 4;
        WiredNetworks.chunkChanged(level, new net.minecraft.world.level.ChunkPos(cx + 9, cz));
        boolean far = WiredNetworks.version() != before;
        WiredNetworks.chunkChanged(level, new net.minecraft.world.level.ChunkPos(cx + 1, cz));
        boolean next = WiredNetworks.version() != before;
        level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
        h.assertTrue(!far && next, "Netz neu gesucht: ferner Chunk " + far + ", Nachbarchunk " + next);
    }

    /** Zwei Computer über ein rotes Kabel: Nachricht senden und empfangen, Lautsprecher am Kabel als "speaker_N" sichtbar. */
    static void nachricht(GameTestHelper h) {
        BlockPos a = new BlockPos(1, 1, 1), b = new BlockPos(6, 1, 1);
        ComputerBlockEntity pcA = TestRig.computer(h, a, 9701);
        ComputerBlockEntity pcB = TestRig.computer(h, b, 9702);
        TestRig.power(h, a);
        TestRig.power(h, b);
        for (int x = 2; x <= 5; x++) conduit(h, new BlockPos(x, 1, 1), RED);
        h.setBlock(new BlockPos(4, 2, 1), ModBlocks.SPEAKER.get());
        TestRig.script(h, 9701, """
                local peers
                for i = 1, 60 do
                  peers = network.getComputers()
                  if #peers > 0 and peers[1].on then break end
                  sleep(0.1)
                end
                check("verbunden", function() assert(network.isConnected(), "kein Kabel") end)
                check("anderer Computer", function() assert(#peers == 1 and peers[1].on, "gefunden: " .. #peers) end)
                check("senden", function() assert(network.send(peers[1].id, {text = "hallo", n = 42}, "test"), "nicht zugestellt") end)
                check("lautsprecher", function()
                  local found
                  for _, n in ipairs(peripheral.getNames()) do
                    if peripheral.getType(n) == "speaker" then found = n end
                  end
                  assert(found and found:match("^speaker_%d+$"), "kein Lautsprecher im Netz")
                  assert(peripheral.wrap(found).playNote, "Methoden fehlen")
                end)
                """);
        TestRig.script(h, 9702, """
                local from, msg, proto = network.receive("test", 8)
                check("empfangen", function() assert(msg, "keine Nachricht") end)
                check("inhalt", function() assert(msg.text == "hallo" and msg.n == 42 and proto == "test", tostring(msg and msg.text)) end)
                check("absender", function() assert(type(from) == "number", "kein Absender") end)
                """);
        h.runAfterDelay(3, () -> {
            pcB.getComputer().turnOn();
            pcA.getComputer().turnOn();
        });
        h.succeedWhen(() -> {
            passed(h, 9701, pcA.getComputer().terminal);
            passed(h, 9702, pcB.getComputer().terminal);
        });
    }

    /** Verschiedene Kabelfarben sind getrennte Netze; ein Bündel mit beiden Farben verbindet nur gleiche Farben. */
    static void farben(GameTestHelper h) {
        BlockPos a = new BlockPos(1, 1, 1), b = new BlockPos(5, 1, 1);
        TestRig.computer(h, a, 9711);
        TestRig.computer(h, b, 9712);
        conduit(h, new BlockPos(2, 1, 1), RED);
        conduit(h, new BlockPos(3, 1, 1), RED, LIME);
        conduit(h, new BlockPos(4, 1, 1), LIME);
        h.runAfterDelay(2, () -> {
            var level = h.getLevel();
            BlockPos absA = h.absolutePos(a);
            if (!WiredNetworks.view(level, absA, null).computers().isEmpty()) {
                throw new net.minecraft.gametest.framework.GameTestAssertException("Rot und Limette sind verbunden");
            }
            // Jetzt Rot zum Limette-Stück dazulegen → verbunden
            de.marcel1853.crazypc.gametest.PortTests.be(h, new BlockPos(4, 1, 1), ConduitBlockEntity.class).add(RED);
            if (WiredNetworks.view(level, absA, null).computers().size() != 1) {
                throw new net.minecraft.gametest.framework.GameTestAssertException("Gleiche Farbe verbindet nicht");
            }
            // Abklemmen an der Seite zum Computer B trennt wieder
            ConduitBlockEntity last = de.marcel1853.crazypc.gametest.PortTests.be(h, new BlockPos(4, 1, 1), ConduitBlockEntity.class);
            last.setBlocked(LIME, net.minecraft.core.Direction.EAST, de.marcel1853.crazypc.conduit.ConduitGeometry.OFF);
            if (WiredNetworks.view(level, absA, null).computers().size() != 1) {
                throw new net.minecraft.gametest.framework.GameTestAssertException("Rot muss trotz abgeklemmter Limette verbunden bleiben");
            }
            last.setBlocked(RED, net.minecraft.core.Direction.EAST, de.marcel1853.crazypc.conduit.ConduitGeometry.OFF);
            if (!WiredNetworks.view(level, absA, null).computers().isEmpty()) {
                throw new net.minecraft.gametest.framework.GameTestAssertException("Abgeklemmte Seite ist noch verbunden");
            }
            h.succeed();
        });
    }

    /** Wasserkreislauf: Pumpe (Wasser + Strom), Radiator und ein Computer mit Wasserkühler. */
    static void wasserkuehlung(GameTestHelper h) {
        BlockPos pc = new BlockPos(2, 1, 2);
        ComputerBlockEntity be = TestRig.computer(h, pc, 9721);
        be.getParts().setItem(ComputerBlockEntity.SLOT_COOL1, TestRig.part(PartKind.WATER_BLOCK));
        conduit(h, new BlockPos(3, 1, 2), ConduitTypes.WATER);
        conduit(h, new BlockPos(4, 1, 2), ConduitTypes.WATER, RED);
        h.setBlock(new BlockPos(4, 2, 2), ModBlocks.RADIATOR.get());
        BlockPos pump = new BlockPos(5, 1, 2);
        h.setBlock(pump, ModBlocks.PUMP.get());
        h.setBlock(pump.below(), ModBlocks.CREATIVE_ENERGY.get());
        h.setBlock(new BlockPos(6, 1, 1), Blocks.GLASS);
        h.setBlock(new BlockPos(6, 1, 3), Blocks.GLASS);
        h.setBlock(new BlockPos(7, 1, 2), Blocks.GLASS);
        h.setBlock(new BlockPos(6, 1, 2), Blocks.WATER);
        h.runAfterDelay(2, () -> TestAccess.setTemperature(be, 90));
        h.succeedWhen(() -> {
            PumpBlockEntity p = de.marcel1853.crazypc.gametest.PortTests.be(h, pump, PumpBlockEntity.class);
            if (!p.isRunning()) throw new net.minecraft.gametest.framework.GameTestAssertException("Pumpe läuft nicht: " + p.describe().getString());
            CoolingLoops.Status s = CoolingLoops.status(h.getLevel(), h.absolutePos(pc), 1);
            if (s.radiators() != 1 || s.capacity() <= 0) throw new net.minecraft.gametest.framework.GameTestAssertException("Kreislauf: " + s);
            // Ein Radiator für einen Wasserkühler: die volle Radiatorleistung (hängt vom Biom ab), höchstens MAX_PER_BLOCK
            double perBlock = CoolingLoops.coolingPerBlock(h.getLevel(), h.absolutePos(pc), 1);
            double radiator = CoolingLoops.radiatorPower(h.getLevel(), h.absolutePos(new BlockPos(4, 2, 2)));
            double ambient = de.marcel1853.crazypc.computer.ComputerHeat.ambient(h.getLevel(), h.absolutePos(pc));
            if (Math.abs(perBlock - Math.min(CoolingLoops.MAX_PER_BLOCK, radiator)) > 1e-6 || perBlock <= 0) {
                throw new net.minecraft.gametest.framework.GameTestAssertException("Kühlung " + perBlock + ", Radiator " + radiator + ", Umgebung " + ambient);
            }
            if (be.getTemperature() > ambient + 15) {
                throw new net.minecraft.gametest.framework.GameTestAssertException("Noch zu warm: " + Math.round(be.getTemperature()) + " °C bei " + ambient + " °C Umgebung");
            }
            if ((be.unit().data.get(5) & 12) != 12) throw new net.minecraft.gametest.framework.GameTestAssertException("Teile-Fenster zeigt kein fließendes Wasser");
        });
    }

    /** Server-Einschub mit Teilen bauen. */
    static ItemStack blade(int driveId) {
        return blade(driveId, false);
    }

    static ItemStack blade(int driveId, boolean waterBlock) {
        List<ItemStack> parts = new ArrayList<>();
        for (int i = 0; i < ComputerUnit.BLADE_SLOTS; i++) parts.add(ItemStack.EMPTY);
        parts.set(ComputerUnit.SLOT_CPU, TestRig.part(PartKind.CPU_1));
        parts.set(ComputerUnit.SLOT_RAM1, TestRig.part(PartKind.RAM_1));
        parts.set(ComputerUnit.SLOT_RAM3, TestRig.part(PartKind.RAM_1));
        ItemStack ssd = TestRig.part(PartKind.SSD);
        ssd.set(ModComponents.DRIVE_ID.get(), driveId);
        parts.set(ComputerUnit.SLOT_STORAGE, ssd);
        if (waterBlock) parts.set(ComputerUnit.SLOT_COOL1, TestRig.part(PartKind.WATER_BLOCK));
        ItemStack blade = new ItemStack(ModItems.SERVER_BLADE.get());
        blade.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(parts));
        return blade;
    }

    /** Zwei Einschübe im selben Rack laufen und reden miteinander (ohne Kabel); Herausnehmen behält die Teile. */
    static void serverRack(GameTestHelper h) {
        BlockPos pos = new BlockPos(2, 1, 2);
        h.setBlock(pos, ModBlocks.SERVER_RACK.get());
        TestRig.power(h, pos);
        ServerRackBlockEntity rack = de.marcel1853.crazypc.gametest.PortTests.be(h, pos, ServerRackBlockEntity.class);
        rack.insert(0, blade(9731));
        rack.insert(2, blade(9732));
        // Anblick fürs Blockmodell: CPU 1, zwei RAM-Riegel (Platz 1 und 3), SSD, keine GPU
        int look = de.marcel1853.crazypc.block.RackLook.of(rack.unit(0));
        if (de.marcel1853.crazypc.block.RackLook.cpu(look) != 1 || de.marcel1853.crazypc.block.RackLook.ram(look, 0) != 1
                || de.marcel1853.crazypc.block.RackLook.ram(look, 2) != 1 || de.marcel1853.crazypc.block.RackLook.ram(look, 1) != 0
                || de.marcel1853.crazypc.block.RackLook.storage(look) != 2 || de.marcel1853.crazypc.block.RackLook.gpu(look) != 0) {
            throw new net.minecraft.gametest.framework.GameTestAssertException("Anblick falsch: " + Integer.toBinaryString(look));
        }
        TestRig.script(h, 9731, """
                local peers
                for i = 1, 60 do
                  peers = network.getComputers()
                  if #peers > 0 and peers[1].on then break end
                  sleep(0.1)
                end
                check("nachbar im rack", function() assert(#peers == 1, "gefunden: " .. #peers) end)
                check("4 RAM-Plätze", function() assert(#hw.getParts().ram == 2, "RAM: " .. #hw.getParts().ram) end)
                check("senden", function() assert(network.send(peers[1].id, "ping"), "nicht zugestellt") end)
                """);
        TestRig.script(h, 9732, """
                local from, msg = network.receive(nil, 8)
                check("empfangen", function() assert(msg == "ping", tostring(msg)) end)
                """);
        h.runAfterDelay(3, () -> {
            rack.unit(2).getComputer().turnOn();
            rack.unit(0).getComputer().turnOn();
        });
        h.runAfterDelay(4, () -> h.succeedWhen(() -> {
            passed(h, 9731, rack.unit(0).getComputer().terminal);
            passed(h, 9732, rack.unit(2).getComputer().terminal);
            ItemStack out = rack.extract(2);
            if (rack.unit(2) != null) throw new net.minecraft.gametest.framework.GameTestAssertException("Einschub steckt noch");
            long parts = out.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyStream().count();
            if (parts != 4) throw new net.minecraft.gametest.framework.GameTestAssertException("Teile verloren: " + parts);
            if (out.get(ModComponents.BLADE_ID.get()) == null) throw new net.minecraft.gametest.framework.GameTestAssertException("ID verloren");
        }));
    }

    /** Mit /clone kopierte Geräte bekommen einen eigenen Namen, das Original behält seinen; auch schon doppelte trennen sich. */
    static void names(GameTestHelper h) {
        for (var block : List.of(ModBlocks.POWER_METER.get(), ModBlocks.NETWORK_STORAGE.get())) {
            BlockPos a = new BlockPos(1, 2, 1), b = new BlockPos(3, 2, 1), c = new BlockPos(5, 2, 1);
            h.setBlock(a, block);
            String first = netName(h, a);
            clone(h, a, b);
            String second = netName(h, b);
            clone(h, b, c);
            h.assertTrue(java.util.Set.of(first, second, netName(h, c)).size() == 3, "doppelt: " + first + " " + second + " " + netName(h, c));
            h.assertTrue(netName(h, a).equals(first) && netName(h, b).equals(second), "Original umbenannt");
        }
        // aus älteren Versionen: zwei Blöcke mit derselben Nummer, ohne gespeicherte Stelle
        BlockPos a = new BlockPos(1, 2, 4), b = new BlockPos(3, 2, 4);
        for (BlockPos p : List.of(a, b)) {
            h.setBlock(p, ModBlocks.SENSOR_STATION.get());
            BlockPos q = h.absolutePos(p);
            run(h, "data merge block " + q.getX() + " " + q.getY() + " " + q.getZ() + " {NetId:987654}");
        }
        h.assertTrue(netName(h, a).equals("sensor_station_987654") && !netName(h, b).equals(netName(h, a)), "alte Doppelte: " + netName(h, a) + " " + netName(h, b));
        h.succeed();
    }

    private static String netName(GameTestHelper h, BlockPos p) {
        return ((de.marcel1853.crazypc.computer.PeripheralProvider) h.getLevel().getBlockEntity(h.absolutePos(p))).getPeripheral(net.minecraft.core.Direction.UP).networkName();
    }

    private static void clone(GameTestHelper h, BlockPos from, BlockPos to) {
        BlockPos f = h.absolutePos(from), t = h.absolutePos(to);
        String at = f.getX() + " " + f.getY() + " " + f.getZ();
        run(h, "clone " + at + " " + at + " " + t.getX() + " " + t.getY() + " " + t.getZ());
    }

    static void run(GameTestHelper h, String command) {
        var server = h.getLevel().getServer();
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withLevel(h.getLevel()), command);
    }

    static void passed(GameTestHelper h, int driveId, de.marcel1853.crazypc.computer.Terminal term) {
        String res = TestRig.readFile(h, driveId, "ergebnis.txt");
        if (res == null || !res.contains("FERTIG")) {
            throw new net.minecraft.gametest.framework.GameTestAssertException("Kein Ergebnis " + driveId + ": " + TestRig.screen(term));
        }
        if (res.contains("FEHLER")) {
            throw new net.minecraft.gametest.framework.GameTestAssertException(res.lines().filter(l -> l.startsWith("FEHLER")).reduce((x, y) -> x + " | " + y).orElse(""));
        }
    }
}
