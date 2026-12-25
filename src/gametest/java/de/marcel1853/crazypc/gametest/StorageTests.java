package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.block.PowerCellBlockEntity;
import de.marcel1853.crazypc.block.PumpBlockEntity;
import de.marcel1853.crazypc.block.StorageBlockEntity;
import de.marcel1853.crazypc.block.TankBlockEntity;
import de.marcel1853.crazypc.computer.PartKind;
import de.marcel1853.crazypc.conduit.ConduitTypes;
import de.marcel1853.crazypc.conduit.CoolingLoops;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.menu.StorageMenu;
import net.minecraft.core.BlockPos;
import de.marcel1853.crazypc.port.Capabilities;
import de.marcel1853.crazypc.port.Transaction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.inventory.SimpleContainerData;

/** Spieltests für Stromkabel, Powercell und Wassertank. */
final class StorageTests {
    private StorageTests() {
    }

    /** Kreativ-Energie → Stromkabel → Computer: der Computer bekommt Strom, ohne die Quelle zu berühren. */
    static void stromkabel(GameTestHelper h) {
        h.setBlock(new BlockPos(1, 1, 1), ModBlocks.CREATIVE_ENERGY.get());
        for (int x = 2; x <= 4; x++) NetTests.conduit(h, new BlockPos(x, 1, 1), ConduitTypes.POWER);
        ComputerBlockEntity pc = TestRig.computer(h, new BlockPos(5, 1, 1), 9801);
        h.succeedWhen(() -> h.assertTrue(pc.energy.getAmountAsInt() > 0, "Computer hat keinen Strom bekommen"));
    }

    /** Zwei Powercells übereinander werden über das Kabel geladen, teilen sich die Ladung und leuchten. */
    static void powercell(GameTestHelper h) {
        h.setBlock(new BlockPos(1, 1, 1), ModBlocks.CREATIVE_ENERGY.get());
        for (int x = 2; x <= 3; x++) NetTests.conduit(h, new BlockPos(x, 1, 1), ConduitTypes.POWER);
        h.setBlock(new BlockPos(4, 1, 1), ModBlocks.POWER_CELL.get());
        h.setBlock(new BlockPos(4, 2, 1), ModBlocks.POWER_CELL.get());
        h.succeedWhen(() -> {
            PowerCellBlockEntity low = de.marcel1853.crazypc.gametest.PortTests.be(h, new BlockPos(4, 1, 1), PowerCellBlockEntity.class);
            PowerCellBlockEntity high = de.marcel1853.crazypc.gametest.PortTests.be(h, new BlockPos(4, 2, 1), PowerCellBlockEntity.class);
            h.assertTrue(low.energy.getAmountAsInt() > 0 && high.energy.getAmountAsInt() > 0, "Ladung nicht verteilt");
            h.assertTrue(Math.abs(low.energy.getAmountAsInt() - high.energy.getAmountAsInt()) <= PowerCellBlockEntity.RATE,
                    "ungleich: " + low.energy.getAmountAsInt() + " / " + high.energy.getAmountAsInt());
            h.assertTrue(low.look() == 1, "unterste Zelle leuchtet nicht");
            h.assertTrue(low.group().members().size() == 2, "Gruppe nicht erkannt");
            StorageBlockEntity.Snapshot snap = high.snapshot();   // Fenster zeigt die ganze Batterie
            h.assertTrue(snap.blocks() == 2 && snap.dy() == 2 && snap.capacity() == 2L * PowerCellBlockEntity.CAPACITY, "Fenster: " + snap);
        });
    }

    /** Batterie 2 × 3: Andere Mods (Jade, Leitungen) sehen an jedem Block alle 3 Millionen FE; beim Tank genauso. */
    static void verbundAnzeige(GameTestHelper h) {
        var level = h.getLevel();
        for (int x = 1; x <= 2; x++) for (int y = 1; y <= 3; y++) {
            h.setBlock(new BlockPos(x, y, 1), ModBlocks.POWER_CELL.get());
            h.setBlock(new BlockPos(x + 3, y, 1), ModBlocks.TANK.get());
        }
        h.runAfterDelay(2, () -> {
            for (int x = 1; x <= 2; x++) for (int y = 1; y <= 3; y++) {
                de.marcel1853.crazypc.gametest.PortTests.be(h, new BlockPos(x, y, 1), PowerCellBlockEntity.class).energy.set(x == 1 && y == 1 ? 0 : PowerCellBlockEntity.CAPACITY);
            }
            de.marcel1853.crazypc.gametest.PortTests.be(h, new BlockPos(4, 1, 1), TankBlockEntity.class).fill(40 * TankBlockEntity.BUCKET);
            for (int x = 1; x <= 2; x++) for (int y = 1; y <= 3; y++) {
                var e = Capabilities.find(level, Capabilities.Energy.BLOCK, h.absolutePos(new BlockPos(x, y, 1)), null);
                h.assertTrue(e.getAmountAsLong() == 2_500_000 && e.getCapacityAsLong() == 3_000_000, "Batterie: " + e.getAmountAsLong() + " / " + e.getCapacityAsLong());
                var f = Capabilities.find(level, Capabilities.Fluid.BLOCK, h.absolutePos(new BlockPos(x + 3, y, 1)), null);
                h.assertTrue(f.getAmountAsLong(0) == 40_000 && f.getCapacityAsLong(0, f.getResource(0)) == 96_000, "Tank: " + f.getAmountAsLong(0));
            }
            // Licht geht durch den Tank wie durch Glas, durch die Powercell nicht
            var glass = level.getBlockState(h.absolutePos(new BlockPos(4, 1, 1)));
            h.assertTrue(glass.getLightBlock(level, h.absolutePos(new BlockPos(4, 1, 1))) == 0 && glass.getShadeBrightness(level, h.absolutePos(new BlockPos(4, 1, 1))) == 1, "Tank wirft Schatten");
            // Am leeren Block kommt der Strom aus der übrigen Batterie, abgebrochene Übertragungen ändern nichts
            var e = Capabilities.find(level, Capabilities.Energy.BLOCK, h.absolutePos(new BlockPos(1, 1, 1)), null);
            try (Transaction tx = Transaction.openRoot()) {
                h.assertTrue(e.extract(50_000, tx) == PowerCellBlockEntity.RATE, "Entnahme");
            }
            h.assertTrue(e.getAmountAsLong() == 2_500_000, "Abbruch: " + e.getAmountAsLong());
            try (Transaction tx = Transaction.openRoot()) {
                e.extract(5_000, tx);
                tx.commit();
            }
            h.assertTrue(e.getAmountAsLong() == 2_495_000, "Nach Entnahme: " + e.getAmountAsLong());
            h.succeed();
        });
    }

    /** 20 Eimer in einen Tank aus zwei Blöcken: unten voll (16), oben 4 Eimer (Wasserhöhe 4). */
    static void wassertank(GameTestHelper h) {
        BlockPos low = new BlockPos(2, 1, 2), high = new BlockPos(2, 2, 2);
        h.setBlock(low, ModBlocks.TANK.get());
        h.setBlock(high, ModBlocks.TANK.get());
        h.runAfterDelay(2, () -> {
            TankBlockEntity top = de.marcel1853.crazypc.gametest.PortTests.be(h, high, TankBlockEntity.class);
            h.assertTrue(top.fill(20 * TankBlockEntity.BUCKET) == 20 * TankBlockEntity.BUCKET, "nicht alles passte hinein");
        });
        h.runAfterDelay(4, () -> h.succeedWhen(() -> {
            TankBlockEntity bottom = de.marcel1853.crazypc.gametest.PortTests.be(h, low, TankBlockEntity.class);
            TankBlockEntity top = de.marcel1853.crazypc.gametest.PortTests.be(h, high, TankBlockEntity.class);
            h.assertTrue(bottom.water() == TankBlockEntity.CAPACITY, "unten: " + bottom.water());
            h.assertTrue(top.water() == 4 * TankBlockEntity.BUCKET, "oben: " + top.water());
            h.assertTrue(bottom.look() == 16 && top.look() == 4, "Füllstand: " + bottom.look() + " / " + top.look());
            h.assertTrue(top.drain(TankBlockEntity.BUCKET) && bottom.total() == 19 * TankBlockEntity.BUCKET, "Eimer abfüllen");
        }));
    }

    /** Kühlflüssigkeit im Tank an der Pumpe: Kreislauf kühlt × 1,5, kein Mischen mit Wasser, Fenster zeigt alles. */
    static void kuehlfluessigkeit(GameTestHelper h) {
        BlockPos pc = new BlockPos(2, 1, 2), pump = new BlockPos(5, 1, 2), tank = new BlockPos(6, 1, 2);
        ComputerBlockEntity be = TestRig.computer(h, pc, 9731);
        be.getParts().setItem(ComputerBlockEntity.SLOT_COOL1, TestRig.part(PartKind.WATER_BLOCK));
        NetTests.conduit(h, new BlockPos(3, 1, 2), ConduitTypes.WATER);
        NetTests.conduit(h, new BlockPos(4, 1, 2), ConduitTypes.WATER);
        h.setBlock(new BlockPos(4, 2, 2), ModBlocks.RADIATOR.get());
        h.setBlock(pump, ModBlocks.PUMP.get());
        h.setBlock(pump.below(), ModBlocks.CREATIVE_ENERGY.get());
        h.setBlock(tank, ModBlocks.TANK.get());
        h.setBlock(tank.above(), ModBlocks.TANK.get());
        h.runAfterDelay(2, () -> {
            TankBlockEntity t = de.marcel1853.crazypc.gametest.PortTests.be(h, tank.above(), TankBlockEntity.class);
            h.assertTrue(t.fill(2 * TankBlockEntity.BUCKET, true) == 2 * TankBlockEntity.BUCKET, "Kühlflüssigkeit passte nicht");
            h.assertTrue(t.fill(TankBlockEntity.BUCKET, false) == 0, "Wasser mischt sich mit Kühlflüssigkeit");
        });
        h.runAfterDelay(4, () -> h.succeedWhen(() -> {
            PumpBlockEntity p = de.marcel1853.crazypc.gametest.PortTests.be(h, pump, PumpBlockEntity.class);
            h.assertTrue(p.usesCoolant(), "Pumpe nutzt keine Kühlflüssigkeit: " + p.describe().getString());
            CoolingLoops.Status s = CoolingLoops.status(h.getLevel(), h.absolutePos(pc), 1);
            double radiator = CoolingLoops.radiatorPower(h.getLevel(), h.absolutePos(new BlockPos(4, 2, 2)));
            double want = Math.min(radiator, CoolingLoops.RADIATORS_PER_PUMP * CoolingLoops.PER_RADIATOR) * CoolingLoops.COOLANT;
            h.assertTrue(s.coolant() && Math.abs(s.capacity() - want) < 1e-6, "Kreislauf: " + s + ", erwartet " + want);
            TankBlockEntity low = de.marcel1853.crazypc.gametest.PortTests.be(h, tank, TankBlockEntity.class);
            h.assertTrue((low.look() & 32) != 0, "Tank zeigt keine Kühlflüssigkeit: " + low.look());
            StorageBlockEntity.Snapshot snap = low.snapshot();
            // Nach außen (Jade, Rohre anderer Mods) ist es eine eigene Flüssigkeit, die sich entnehmen und einfüllen lässt
            var coolant = de.marcel1853.crazypc.port.FluidResource.of(de.marcel1853.crazypc.core.init.ModFluids.COOLANT.get());
            h.assertTrue(low.fluids.getResource(0).equals(coolant) && low.fluids.getAmountAsLong(0) == 2 * TankBlockEntity.BUCKET, "von außen: " + low.fluids.getResource(0));
            try (var tx = de.marcel1853.crazypc.port.Transaction.openRoot()) {
                var water = de.marcel1853.crazypc.port.FluidResource.of(net.minecraft.world.level.material.Fluids.WATER);
                h.assertTrue(low.fluids.extract(0, water, 500, tx) == 0 && low.fluids.insert(0, water, 500, tx) == 0, "Wasser mischt sich mit Kühlflüssigkeit");
                h.assertTrue(low.fluids.extract(0, coolant, 500, tx) == 500 && low.fluids.insert(0, coolant, 300, tx) == 300 && low.total() == 1800 && low.coolant(), "Entnehmen: " + low.total());
            }
            h.assertTrue(snap.tank() && snap.coolant() && snap.blocks() == 2 && snap.amount() == 2 * TankBlockEntity.BUCKET, "Fenster: " + snap);
            // große Zahlen und negative Raten kommen über die 16-Bit-Fensterwerte heil an
            StorageBlockEntity.Snapshot big = new StorageBlockEntity.Snapshot(400_000_000L, 500_000_000L, -12_345, 1000, 10, 10, 10, false, false, false, 0, 0, 0);
            SimpleContainerData data = new SimpleContainerData(StorageMenu.DATA_COUNT);
            for (int i = 0; i < StorageMenu.DATA_COUNT; i++) data.set(i, (short) StorageMenu.encode(big, i));
            StorageMenu m = new StorageMenu(0, h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL).getInventory(), data, BlockPos.ZERO, null);
            h.assertTrue(m.amount() == 400_000_000L && m.capacity() == 500_000_000L && m.flow() == -12_345, "Übertragung: "
                    + m.amount() + " / " + m.capacity() + " / " + m.flow());
        }));
    }
}
