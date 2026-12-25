package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.block.DiskDriveBlock;
import de.marcel1853.crazypc.block.DiskDriveBlockEntity;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.core.init.ModItems;
import de.marcel1853.crazypc.item.Media;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Spieltests fürs Laufwerk: Diskette und USB-Sticks, Kapazität, Blockzustand (was steckt, LED). */
final class DriveTests {
    private DriveTests() {
    }

    private static final BlockPos PC = new BlockPos(2, 1, 2);

    private static DiskDriveBlockEntity driveWith(GameTestHelper h, Item item, int mediaId) {
        h.setBlock(PC.east(), ModBlocks.DISK_DRIVE.get());
        ItemStack stack = new ItemStack(item);
        stack.set(ModComponents.DRIVE_ID.get(), mediaId);
        DiskDriveBlockEntity drive = de.marcel1853.crazypc.gametest.PortTests.be(h, PC.east(), DiskDriveBlockEntity.class);
        drive.insert(stack);
        return drive;
    }

    /** USB-Stick (8 MB): Art, Kapazität, Blockzustand, LED blinkt beim Schreiben, Auswerfen. */
    static void usbStick(GameTestHelper h) {
        int drive = 9301, stick = 9401;
        ComputerBlockEntity be = TestRig.computer(h, PC, drive);
        TestRig.power(h, PC);
        driveWith(h, ModItems.USB_STICK_3.get(), stick);
        if (h.getBlockState(PC.east()).getValue(DiskDriveBlock.MEDIA) != Media.USB_3) {
            throw new net.minecraft.gametest.framework.GameTestAssertException("Blockzustand zeigt den USB-Stick nicht");
        }
        TestRig.script(h, drive, """
                check("USB erkannt", function()
                  local d = peripheral.find("drive")
                  assert(d.getMediaType() == "usb", tostring(d.getMediaType()))
                  assert(d.getCapacity() == 8 * 1024 * 1024, tostring(d.getCapacity()))
                end)
                check("Viel schreiben", function()
                  local p = peripheral.find("drive").getMountPath()
                  local block = string.rep("x", 1024)
                  for i = 1, 40 do local f = fs.open(p .. "/teil" .. i .. ".txt", "w") f.write(block) f.close() sleep(0.05) end
                  assert(fs.getFreeSpace(p) < 8 * 1024 * 1024)
                end)
                """);
        CrazyGameTests.bootLater(h, be);
        boolean[] blinked = {false};
        h.onEachTick(() -> {
            if (h.getBlockState(PC.east()).getValue(DiskDriveBlock.BUSY)) blinked[0] = true;
        });
        h.succeedWhen(() -> {
            String res = TestRig.readFile(h, drive, "ergebnis.txt");
            if (res == null || !res.contains("FERTIG")) throw new net.minecraft.gametest.framework.GameTestAssertException("Kein Ergebnis: " + TestRig.screen(be.getComputer().terminal));
            if (res.contains("FEHLER")) throw new net.minecraft.gametest.framework.GameTestAssertException(res);
            if (!blinked[0]) throw new net.minecraft.gametest.framework.GameTestAssertException("LED hat beim Zugriff nicht geblinkt");
            if (TestRig.readFile(h, stick, "teil40.txt") == null) throw new net.minecraft.gametest.framework.GameTestAssertException("Dateien fehlen auf dem Stick");
            DiskDriveBlockEntity d = de.marcel1853.crazypc.gametest.PortTests.be(h, PC.east(), DiskDriveBlockEntity.class);
            if (d.hasDisk()) {
                d.eject();
                if (h.getBlockState(PC.east()).getValue(DiskDriveBlock.MEDIA) != Media.NONE) {
                    throw new net.minecraft.gametest.framework.GameTestAssertException("Nach dem Auswerfen zeigt der Block noch ein Medium");
                }
            }
            h.assertEntityPresent(EntityType.ITEM);
        });
    }

    /** Diskette: Art "floppy", 128 KB – mehr passt nicht drauf. */
    static void disketteVoll(GameTestHelper h) {
        int drive = 9302, floppy = 9402;
        ComputerBlockEntity be = TestRig.computer(h, PC, drive);
        TestRig.power(h, PC);
        driveWith(h, ModItems.FLOPPY_DISK.get(), floppy);
        if (h.getBlockState(PC.east()).getValue(DiskDriveBlock.MEDIA) != Media.FLOPPY) {
            throw new net.minecraft.gametest.framework.GameTestAssertException("Blockzustand zeigt die Diskette nicht");
        }
        TestRig.script(h, drive, """
                check("Diskette erkannt", function()
                  local d = peripheral.find("drive")
                  assert(d.getMediaType() == "floppy") assert(d.getCapacity() == 128 * 1024)
                end)
                check("Diskette läuft voll", function()
                  local p = peripheral.find("drive").getMountPath()
                  local ok = pcall(function() local f = fs.open(p .. "/gross.txt", "w") f.write(string.rep("y", 200 * 1024)) f.close() end)
                  assert(not ok, "200 KB passten auf eine 128-KB-Diskette")
                end)
                """);
        CrazyGameTests.bootLater(h, be);
        TestRig.succeedWhenScriptPassed(h, drive, be);
    }
}
