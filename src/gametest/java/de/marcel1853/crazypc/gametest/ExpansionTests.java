package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.computer.PartKind;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.expansion.ExpansionMenu;
import de.marcel1853.crazypc.expansion.ExpansionUnit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/** Erweiterungsblock: Karten zählen mit, gehören genau einem Computer und lassen sich nicht im Betrieb ziehen. */
final class ExpansionTests {
    private static final int NET = 5;

    private ExpansionTests() {
    }

    private static ExpansionUnit unit(GameTestHelper h, BlockPos pos, PartKind... parts) {
        h.setBlock(pos, ModBlocks.EXPANSION_UNIT.get());
        ExpansionUnit e = de.marcel1853.crazypc.gametest.PortTests.be(h, pos, ExpansionUnit.class);
        for (PartKind k : parts) {
            int slot = 0;
            while (!e.cards.getItem(slot).isEmpty() || !ExpansionUnit.fits(slot, TestRig.part(k))) slot++;
            e.cards.setItem(slot, TestRig.part(k));
        }
        return e;
    }

    private static boolean on(ComputerBlockEntity be) {
        return be.getComputer().isOn();
    }

    /** Alle Kartenarten wirken, das zweite Laufwerk ist /platte2; Kühlung darf man im Betrieb wechseln, RAM nicht. */
    static void cards(GameTestHelper h) {
        BlockPos pc = new BlockPos(2, 2, 2);
        ComputerBlockEntity be = TestRig.computer(h, pc, 9930);
        TestRig.power(h, pc);
        be.getParts().setItem(7, TestRig.part(PartKind.SOUND_CARD_3));
        ExpansionUnit e = unit(h, pc.east(), PartKind.RAM_1, PartKind.RAM_1, PartKind.GPU_1, PartKind.SOUND_CARD_3, PartKind.SOUND_CARD_3, PartKind.FAN);
        ItemStack disk = TestRig.part(PartKind.SSD);
        disk.set(ModComponents.DRIVE_ID.get(), 9931);
        e.cards.setItem(ExpansionUnit.STORAGE, disk);
        h.assertTrue(!ExpansionUnit.fits(0, TestRig.part(PartKind.CPU_1)) && !ExpansionUnit.fits(ExpansionUnit.COOLING, TestRig.part(PartKind.WATER_BLOCK)), "CPU oder Wasserkühler passt");
        TestRig.script(h, 9930, """
                local p, e = hw.getParts(), peripheral.find("expansion")
                check("Teile", function() assert(#p.ram == 3 and p.gpu == "gpu_1" and #p.cooling == 1 and #p.expansion == 7, #p.ram .. " " .. #p.expansion) end)
                check("Werte", function() assert(hw.getRamTotal() == 3 * 16384 * 48 and gpu.getMaxMonitors() == 2 and music.getMaxSpeakers() == 24) end)
                check("Gerät", function() assert(e.isActive() and e.getComputer() == os.getComputerID() and #e.getParts() == 7) end)
                check("Laufwerk", function() local f = fs.open("platte2/hallo.txt", "w") f.write("hier") f.close() assert(fs.exists("platte2/hallo.txt")) end)
                """);
        CrazyGameTests.bootLater(h, be);
        boolean[] pulled = {false};
        h.succeedWhen(() -> {
            String res = TestRig.readFile(h, 9930, "ergebnis.txt");
            h.assertTrue(res != null && res.contains("FERTIG") && !res.contains("FEHLER"), "Ergebnis: " + res + " / " + TestRig.screen(be.getComputer().terminal));
            if (!pulled[0]) {
                h.assertTrue("hier".equals(TestRig.readFile(h, 9931, "hallo.txt")), "Datei nicht auf dem zweiten Laufwerk");
                h.assertTrue(be.getComputer().hardware().maxSubwoofers() == 6, "Subwoofer");
                e.cards.setItem(ExpansionUnit.COOLING, ItemStack.EMPTY);
                h.assertTrue(on(be), "aus nach Wechsel der Kühlung");
                e.cards.setItem(ExpansionUnit.RAM, ItemStack.EMPTY);
                pulled[0] = true;
            }
            h.assertTrue(!on(be) && TestRig.screenContains(be.getComputer().terminal, "getauscht"), "läuft ohne RAM weiter: " + TestRig.screen(be.getComputer().terminal));
        });
    }

    /** Zwei Computer am selben Kabel: Nur einer bekommt die Karten, der Knopf wechselt, ohne Kabel geht der Computer aus. */
    static void cable(GameTestHelper h) {
        BlockPos line = new BlockPos(3, 2, 3);
        for (int x = 2; x <= 4; x++) ConduitTests.line(h, new BlockPos(x, 2, 3), NET);
        ComputerBlockEntity a = TestRig.computer(h, new BlockPos(1, 2, 3), 9932), b = TestRig.computer(h, new BlockPos(5, 2, 3), 9933);
        TestRig.power(h, new BlockPos(1, 2, 3));
        TestRig.power(h, new BlockPos(5, 2, 3));
        ExpansionUnit e = unit(h, line.north(), PartKind.RAM_2);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        var stand = h.absoluteVec(new net.minecraft.world.phys.Vec3(3, 2, 1));
        p.setPos(stand.x, stand.y, stand.z);
        h.getLevel().getServer().getPlayerList().remove(p);   // siehe DoorTests.build
        h.startSequence().thenIdle(5).thenExecute(() -> {
            a.getComputer().turnOn();
            b.getComputer().turnOn();
            h.assertTrue(a.getComputer().hardware().ram().size() == 2 && b.getComputer().hardware().ram().size() == 1, "Karten falsch verteilt");
        }).thenIdle(25).thenExecute(() -> {
            h.assertTrue(on(a) && on(b), "nach dem Start aus");
            h.useBlock(line.north(), p);
            h.assertTrue(p.containerMenu instanceof ExpansionMenu m && m.state() == 2 && m.computer() == a.getComputerId(), "Fenster");
            p.containerMenu.clickMenuButton(p, ExpansionMenu.NEXT);
            h.assertTrue(!on(a) && on(b) && ((ExpansionMenu) p.containerMenu).computer() == b.getComputerId() && ((ExpansionMenu) p.containerMenu).state() == 3, "Wechsel");
            p.closeContainer();
            b.getComputer().shutdown();
            b.getComputer().turnOn();
            a.getComputer().turnOn();
            h.assertTrue(b.getComputer().hardware().ram().size() == 2 && a.getComputer().hardware().ram().size() == 1, "nach dem Wechsel falsch verteilt");
            h.setBlock(line, Blocks.AIR);
        }).thenIdle(40).thenExecute(() -> h.assertTrue(on(a) && !on(b) && !e.isRemoved(), "Kabel getrennt: a " + on(a) + ", b " + on(b))).thenSucceed();
    }
}
