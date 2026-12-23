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
            PowerCellBlockEntity low = h.getBlockEntity(new BlockPos(4, 1, 1), PowerCellBlockEntity.class);
            PowerCellBlockEntity high = h.getBlockEntity(new BlockPos(4, 2, 1), PowerCellBlockEntity.class);
            h.assertTrue(low.energy.getAmountAsInt() > 0 && high.energy.getAmountAsInt() > 0, "Ladung nicht verteilt");
            h.assertTrue(Math.abs(low.energy.getAmountAsInt() - high.energy.getAmountAsInt()) <= PowerCellBlockEntity.RATE,
                    "ungleich: " + low.energy.getAmountAsInt() + " / " + high.energy.getAmountAsInt());
            h.assertTrue(low.look() == 1, "unterste Zelle leuchtet nicht");
            h.assertTrue(low.group().members().size() == 2, "Gruppe nicht erkannt");
            StorageBlockEntity.Snapshot snap = high.snapshot();   // Fenster zeigt die ganze Batterie
            h.assertTrue(snap.blocks() == 2 && snap.dy() == 2 && snap.capacity() == 2L * PowerCellBlockEntity.CAPACITY, "Fenster: " + snap);
        });
    }

    /** 20 Eimer in einen Tank aus zwei Blöcken: unten voll (16), oben 4 Eimer (Wasserhöhe 4). */
    static void wassertank(GameTestHelper h) {
        BlockPos low = new BlockPos(2, 1, 2), high = new BlockPos(2, 2, 2);
        h.setBlock(low, ModBlocks.TANK.get());
        h.setBlock(high, ModBlocks.TANK.get());
        h.runAfterDelay(2, () -> {
            TankBlockEntity top = h.getBlockEntity(high, TankBlockEntity.class);
            h.assertTrue(top.fill(20 * TankBlockEntity.BUCKET) == 20 * TankBlockEntity.BUCKET, "nicht alles passte hinein");
        });
        h.runAfterDelay(4, () -> h.succeedWhen(() -> {
            TankBlockEntity bottom = h.getBlockEntity(low, TankBlockEntity.class);
            TankBlockEntity top = h.getBlockEntity(high, TankBlockEntity.class);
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
            TankBlockEntity t = h.getBlockEntity(tank.above(), TankBlockEntity.class);
            h.assertTrue(t.fill(2 * TankBlockEntity.BUCKET, true) == 2 * TankBlockEntity.BUCKET, "Kühlflüssigkeit passte nicht");
            h.assertTrue(t.fill(TankBlockEntity.BUCKET, false) == 0, "Wasser mischt sich mit Kühlflüssigkeit");
        });
        h.runAfterDelay(4, () -> h.succeedWhen(() -> {
            PumpBlockEntity p = h.getBlockEntity(pump, PumpBlockEntity.class);
            h.assertTrue(p.usesCoolant(), "Pumpe nutzt keine Kühlflüssigkeit: " + p.describe().getString());
            CoolingLoops.Status s = CoolingLoops.status(h.getLevel(), h.absolutePos(pc), 1);
            double radiator = CoolingLoops.radiatorPower(h.getLevel(), h.absolutePos(new BlockPos(4, 2, 2)));
            double want = Math.min(radiator, CoolingLoops.RADIATORS_PER_PUMP * CoolingLoops.PER_RADIATOR) * CoolingLoops.COOLANT;
            h.assertTrue(s.coolant() && Math.abs(s.capacity() - want) < 1e-6, "Kreislauf: " + s + ", erwartet " + want);
            TankBlockEntity low = h.getBlockEntity(tank, TankBlockEntity.class);
            h.assertTrue((low.look() & 32) != 0, "Tank zeigt keine Kühlflüssigkeit: " + low.look());
            StorageBlockEntity.Snapshot snap = low.snapshot();
            h.assertTrue(snap.tank() && snap.coolant() && snap.blocks() == 2 && snap.amount() == 2 * TankBlockEntity.BUCKET, "Fenster: " + snap);
            // große Zahlen und negative Raten kommen über die 16-Bit-Fensterwerte heil an
            StorageBlockEntity.Snapshot big = new StorageBlockEntity.Snapshot(400_000_000L, 500_000_000L, -12_345, 1000, 10, 10, 10, false, false);
            SimpleContainerData data = new SimpleContainerData(StorageMenu.DATA_COUNT);
            for (int i = 0; i < StorageMenu.DATA_COUNT; i++) data.set(i, (short) StorageMenu.encode(big, i));
            StorageMenu m = new StorageMenu(0, null, data, BlockPos.ZERO, null);
            h.assertTrue(m.amount() == 400_000_000L && m.capacity() == 500_000_000L && m.flow() == -12_345, "Übertragung: "
                    + m.amount() + " / " + m.capacity() + " / " + m.flow());
        }));
    }
}
