package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.PartKind;
import de.marcel1853.crazypc.core.init.ModComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;

/** Hochfahren dauert je nach Laufwerk verschieden lang. */
final class BootTests {
    private BootTests() {
    }

    private static Computer computer(GameTestHelper h, BlockPos pos, int drive, PartKind kind) {
        ComputerBlockEntity be = TestRig.computer(h, pos, drive);
        ItemStack s = TestRig.part(kind);
        s.set(ModComponents.DRIVE_ID.get(), drive);
        be.getParts().setItem(ComputerBlockEntity.SLOT_STORAGE, s);
        TestRig.power(h, pos);
        return be.getComputer();
    }

    /** NVMe vor SSD vor HDD; Eingaben beim Hochfahren bleiben erhalten; Ausschalten bricht ab. */
    static void dauer(GameTestHelper h) {
        Computer nvme = computer(h, new BlockPos(1, 2, 1), 9951, PartKind.NVME);
        Computer ssd = computer(h, new BlockPos(3, 2, 1), 9952, PartKind.SSD);
        Computer hdd = computer(h, new BlockPos(5, 2, 1), 9953, PartKind.HDD);
        Computer off = computer(h, new BlockPos(1, 2, 4), 9954, PartKind.HDD);
        h.runAfterDelay(5, () -> {
            for (Computer c : new Computer[]{nvme, ssd, hdd, off}) c.powerOn();
            h.assertTrue(hdd.isOn() && hdd.isBooting(), "HDD fährt nicht hoch");
            h.assertTrue(hdd.bootProgress() == 0, "Startbildschirm beginnt nicht bei 0: " + hdd.bootProgress());
            hdd.queueEvent("crazyos_run", "echo angekommen");
            hdd.queueEvent("redstone");
        });
        h.runAfterDelay(25, () -> {
            h.assertTrue(TestRig.screenContains(hdd.terminal, "HDD"), "Startbild fehlt: " + TestRig.screen(hdd.terminal));
            h.assertTrue(hdd.bootProgress() > 50 && hdd.bootProgress() < 400, "Fortschritt: " + hdd.bootProgress());
            off.shutdown();
            h.assertTrue(off.bootProgress() == -1, "Startbildschirm bleibt nach dem Ausschalten stehen");
            h.assertTrue(!off.isOn() && !off.isBooting(), "Ausschalten bricht das Hochfahren nicht ab");
        });
        h.runAfterDelay(43, () -> h.assertTrue(!nvme.isBooting() && ssd.isBooting(), "nach 38 Ticks: NVMe fertig, SSD noch nicht"));
        h.runAfterDelay(65, () -> h.assertTrue(!ssd.isBooting() && hdd.isBooting(), "nach 60 Ticks: SSD fertig, HDD noch nicht"));
        h.runAfterDelay(130, () -> h.succeedWhen(() -> {
            h.assertTrue(!hdd.isBooting() && hdd.bootProgress() == -1 && !off.isOn(), "HDD nach 125 Ticks noch nicht fertig");
            h.assertTrue(TestRig.screenContains(hdd.terminal, "angekommen"), "Eingabe verloren: " + TestRig.screen(hdd.terminal));
        }));
    }

    /** Ohne Festplatte: mit Startdiskette am längsten, ganz ohne Medium kurz. */
    static void diskette(GameTestHelper h) {
        BlockPos pos = new BlockPos(3, 2, 3);
        ComputerBlockEntity be = TestRig.computer(h, pos, 9955);
        be.getParts().setItem(ComputerBlockEntity.SLOT_STORAGE, ItemStack.EMPTY);
        TestRig.power(h, pos);
        TestRig.writeFile(h, 9956, "startup.lua", "print('von Diskette')");
        h.setBlock(pos.east(), de.marcel1853.crazypc.core.init.ModBlocks.DISK_DRIVE.get());
        ItemStack disk = new ItemStack(de.marcel1853.crazypc.core.init.ModItems.FLOPPY_DISK.get());
        disk.set(ModComponents.DRIVE_ID.get(), 9956);
        h.getBlockEntity(pos.east(), de.marcel1853.crazypc.block.DiskDriveBlockEntity.class).insert(disk);
        Computer c = be.getComputer();
        h.runAfterDelay(5, c::powerOn);
        h.runAfterDelay(140, () -> h.assertTrue(c.isBooting(), "Diskette startet zu schnell: " + TestRig.screen(c.terminal)));
        h.runAfterDelay(170, () -> h.succeedWhen(() ->
                h.assertTrue(TestRig.screenContains(c.terminal, "von Diskette"), "Autostart von Diskette fehlt: " + TestRig.screen(c.terminal))));
    }

    /** HDD-Absturz: Meldung statt Programm, danach von selbst wieder an, Dateien heil. */
    static void absturz(GameTestHelper h) {
        TestRig.writeFile(h, 9957, "startup.lua", "print('wieder da')");
        Computer c = computer(h, new BlockPos(3, 2, 3), 9957, PartKind.HDD);
        h.runAfterDelay(5, c::turnOn);
        h.runAfterDelay(30, () -> {
            h.assertTrue(TestRig.screenContains(c.terminal, "wieder da"), "läuft nicht: " + TestRig.screen(c.terminal));
            c.hddCrash();
            h.assertTrue(c.getState() == Computer.State.CRASHED && TestRig.screenContains(c.terminal, "abgestürzt"), "Absturzbild fehlt: " + TestRig.screen(c.terminal));
        });
        h.runAfterDelay(220, () -> h.assertTrue(c.getState() == Computer.State.CRASHED, "startet zu früh neu"));
        h.runAfterDelay(240, () -> h.succeedWhen(() -> h.assertTrue(c.getState() == Computer.State.RUNNING && !c.isBooting()
                && TestRig.screenContains(c.terminal, "wieder da"), "kein Neustart: " + TestRig.screen(c.terminal))));
    }

    /** Kreativ-Computer: fertig bestückt, läuft ohne Strom, bleibt kühl und lässt sich im Überlebensmodus nicht ausschlachten. */
    static void kreativ(GameTestHelper h) {
        BlockPos pos = new BlockPos(3, 2, 3);
        h.setBlock(pos, de.marcel1853.crazypc.core.init.ModBlocks.CREATIVE_COMPUTER.get());
        ComputerBlockEntity be = h.getBlockEntity(pos, ComputerBlockEntity.class);
        Computer c = be.getComputer();
        h.runAfterDelay(5, () -> {
            for (int i = 0; i < ComputerBlockEntity.SLOTS; i++)
                h.assertTrue(be.getParts().getItem(i).getItem() instanceof de.marcel1853.crazypc.item.PartItem p && p.kind.creative(), "Platz " + i + " leer oder falsch");
            be.energy.set(0);
            c.powerOn();
            h.assertTrue(c.isOn(), "startet nicht ohne Strom: " + TestRig.screen(c.terminal));
        });
        h.runAfterDelay(80, () -> {
            h.assertTrue(c.getState() == Computer.State.RUNNING && TestRig.screenContains(c.terminal, "creative_cpu"), "läuft nicht: " + TestRig.screen(c.terminal));
            h.assertTrue(be.getTemperature() <= 20 && c.fileSystem().capacity("") == 64L * 1024 * 1024, "warm oder falscher Speicher: " + be.getTemperature());
            for (var mode : new net.minecraft.world.level.GameType[]{net.minecraft.world.level.GameType.SURVIVAL, net.minecraft.world.level.GameType.CREATIVE}) {
                var player = h.makeMockPlayer(mode);
                player.getAbilities().instabuild = mode.isCreative();
                var menu = be.createMenu(1, player.getInventory(), player);
                h.assertTrue(menu.getSlot(0).mayPickup(player) == mode.isCreative(), "Teile herausnehmen im Modus " + mode);
            }
            h.succeed();
        });
    }
}
