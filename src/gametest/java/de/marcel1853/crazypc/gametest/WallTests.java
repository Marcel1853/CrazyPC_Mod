package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.block.ServerRackBlockEntity;
import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.conduit.ConduitTypes;
import de.marcel1853.crazypc.conduit.CoolingLoops;
import de.marcel1853.crazypc.conduit.WiredNetworks;
import de.marcel1853.crazypc.core.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;

/** Spieltests für die Serverwand: zwei Racks nebeneinander zählen als ein Server. */
final class WallTests {
    private WallTests() {
    }

    /** Strom, Wasser und Netzwerkkabel nur an Rack A – Rack B bekommt alles über die Wand mit. */
    static void serverwand(GameTestHelper h) {
        BlockPos a = new BlockPos(2, 1, 2), b = new BlockPos(3, 1, 2), pump = new BlockPos(2, 1, 5);
        h.setBlock(a, ModBlocks.SERVER_RACK.get());
        h.setBlock(b, ModBlocks.SERVER_RACK.get());
        TestRig.power(h, a);                                                      // Strom nur unter A
        ServerRackBlockEntity rackA = de.marcel1853.crazypc.gametest.PortTests.be(h, a, ServerRackBlockEntity.class);
        ServerRackBlockEntity rackB = de.marcel1853.crazypc.gametest.PortTests.be(h, b, ServerRackBlockEntity.class);
        rackA.insert(0, NetTests.blade(9741));
        rackB.insert(0, NetTests.blade(9742, true));                             // B hat einen Wasserkühler
        // Wasserkreislauf nur an A: Leitung südlich, Radiator, Pumpe mit Wasser
        NetTests.conduit(h, new BlockPos(2, 1, 3), ConduitTypes.WATER);
        NetTests.conduit(h, new BlockPos(2, 1, 4), ConduitTypes.WATER);
        h.setBlock(new BlockPos(2, 2, 4), ModBlocks.RADIATOR.get());
        h.setBlock(pump, ModBlocks.PUMP.get());
        h.setBlock(pump.below(), ModBlocks.CREATIVE_ENERGY.get());
        h.setBlock(new BlockPos(1, 1, 6), Blocks.GLASS);
        h.setBlock(new BlockPos(3, 1, 6), Blocks.GLASS);
        h.setBlock(new BlockPos(2, 1, 7), Blocks.GLASS);
        h.setBlock(new BlockPos(2, 1, 6), Blocks.WATER);
        // Netzwerkkabel nur an A: Computer C westlich davon
        NetTests.conduit(h, new BlockPos(1, 1, 2), 14);
        ComputerBlockEntity c = TestRig.computer(h, new BlockPos(0, 1, 2), 9743);
        h.succeedWhen(() -> {
            h.assertTrue(rackB.energy.getAmountAsInt() > 0, "Rack B hat keinen Strom über die Wand bekommen");
            Computer bladeA = rackA.unit(0).getComputer(), bladeB = rackB.unit(0).getComputer();
            h.assertTrue(WiredNetworks.view(h.getLevel(), h.absolutePos(b), bladeB).computers().contains(bladeA), "Einschübe der Wand nicht verbunden");
            h.assertTrue(WiredNetworks.view(h.getLevel(), h.absolutePos(b), bladeB).computers().contains(c.unit().getComputer()),
                    "Kabel an A gilt nicht für B");
            h.assertTrue(WiredNetworks.view(h.getLevel(), h.absolutePos(new BlockPos(0, 1, 2)), null).computers().contains(bladeB),
                    "Computer C sieht den Einschub in B nicht");
            CoolingLoops.Status s = CoolingLoops.status(h.getLevel(), h.absolutePos(b), rackB.waterBlocks());
            h.assertTrue(s.waterBlocks() == 1 && s.capacity() > 0, "Kühlung über die Wand: " + s);
            CoolingLoops.Status p = CoolingLoops.status(h.getLevel(), h.absolutePos(pump), 0);
            h.assertTrue(p.waterBlocks() == 1, "Pumpe zählt die Wand falsch: " + p);
            h.assertTrue(CoolingLoops.coolingPerBlock(h.getLevel(), h.absolutePos(b), rackB.waterBlocks()) > 0, "B wird nicht gekühlt");
        });
    }

    /** Server-Konsole am Netzwerkkabel: listet PC und beide Einschübe, startet per Lua einen Einschub, sich selbst nicht. */
    static void serverKonsole(GameTestHelper h) {
        konsole(h, 9761, false, """
                check("starten", function() assert(k.start(blade.id) == true) end)
                check("kein startAll", function() assert(k.startAll == nil) end)
                """);
    }

    /** Holo-Steuertisch: zusätzlich Sammelbefehle – startAll startet beide Einschübe, nicht den eigenen PC. */
    static void holoKonsole(GameTestHelper h) {
        konsole(h, 9771, true, """
                check("startAll", function() local n = k.startAll() assert(n == 2, "gestartet: " .. tostring(n)) end)
                """);
    }

    private static void konsole(GameTestHelper h, int drive, boolean holo, String act) {
        BlockPos pc = new BlockPos(1, 1, 2), rack = new BlockPos(4, 1, 2);
        ComputerBlockEntity be = TestRig.computer(h, pc, drive);
        TestRig.power(h, pc);
        NetTests.conduit(h, new BlockPos(2, 1, 2), 14);
        NetTests.conduit(h, new BlockPos(3, 1, 2), 14);
        h.setBlock(rack, ModBlocks.SERVER_RACK.get());
        TestRig.power(h, rack);
        ServerRackBlockEntity r = de.marcel1853.crazypc.gametest.PortTests.be(h, rack, ServerRackBlockEntity.class);
        r.insert(0, NetTests.blade(drive + 1));
        r.insert(1, NetTests.blade(drive + 2));
        h.setBlock(new BlockPos(3, 1, 3), (holo ? ModBlocks.HOLO_CONSOLE : ModBlocks.SERVER_CONSOLE).get());
        TestRig.power(h, new BlockPos(3, 1, 3));
        TestRig.script(h, drive, """
                local name
                for _, n in ipairs(peripheral.getNames()) do if n:find("server_console") then name = n end end
                check("Konsole gefunden", function() assert(name, "keine Konsole im Netz") end)
                local k = peripheral.wrap(name)
                local list = k.list()
                check("drei Einträge", function() assert(#list == 3, "Einträge: " .. #list) end)
                local blade, me
                for _, e in ipairs(list) do
                  if e.blade and not blade then blade = e end
                  if not e.blade then me = e end
                end
                check("Einschub aus", function() assert(blade and not blade.on and blade.water == "none") end)
                """ + act + """
                check("sich selbst nicht", function() assert(k.stop(me.id) == false) end)
                local on = false
                for i = 1, 40 do
                  for _, e in ipairs(k.list()) do if e.id == blade.id and e.on then on = true end end
                  if on then break end
                  sleep(0.1)
                end
                check("läuft danach", function() assert(on, "Einschub läuft nicht") end)
                """);
        CrazyGameTests.bootLater(h, be);
        TestRig.succeedWhenScriptPassed(h, drive, be);
    }
}
