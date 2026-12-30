package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.block.DiskDriveBlockEntity;
import de.marcel1853.crazypc.block.MonitorBlockEntity;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.core.init.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;

/** Spieltests für Lua, Monitor, Laufwerk, Lautsprecher und Redstone. */
final class BasicTests {
    private BasicTests() {
    }

    private static final BlockPos PC = new BlockPos(2, 1, 2);

    // ==================================================================
    // Lua-Interpreter und Betriebssystem
    // ==================================================================

    static void computerLua(GameTestHelper h) {
        int drive = 9001;
        ComputerBlockEntity be = TestRig.computer(h, PC, drive);
        TestRig.power(h, PC);
        TestRig.writeFile(h, drive, "helfer.lua", "local M = {}\nfunction M.doppelt(x) return x * 2 end\nreturn M\n");
        TestRig.script(h, drive, """
                check("Rechnen", function() assert(2 + 3 * 4 == 14) assert(7 // 2 == 3) assert(7 % 3 == 1) assert(2 ^ 10 == 1024) end)
                check("Texte", function()
                  assert(("abc"):upper() == "ABC") assert(#"Hallo" == 5) assert(string.rep("x", 3) == "xxx")
                  assert(string.format("%d-%s", 4, "a") == "4-a") assert(("a,b"):find(",") == 2)
                  assert(("Größe"):len() > 0)
                end)
                check("Tabellen", function()
                  local t = {3, 1, 2} table.sort(t) assert(t[1] == 1 and t[3] == 3)
                  table.insert(t, 9) assert(#t == 4) assert(table.concat(t, ",") == "1,2,3,9")
                  local n = 0 for k, v in pairs({a = 1, b = 2}) do n = n + v end assert(n == 3)
                end)
                check("Funktionen", function()
                  local function fak(n) if n <= 1 then return 1 end return n * fak(n - 1) end
                  assert(fak(10) == 3628800)
                  local function multi() return 1, 2, 3 end local a, b, c = multi() assert(c == 3)
                  assert(select("#", multi()) == 3)
                end)
                check("Koroutinen", function()
                  local co = coroutine.create(function(a) local b = coroutine.yield(a + 1) return b * 2 end)
                  local _, x = coroutine.resume(co, 1) assert(x == 2)
                  local _, y = coroutine.resume(co, 5) assert(y == 10)
                end)
                check("Fehler", function()
                  local ok, err = pcall(error, "kaputt") assert(not ok and tostring(err):find("kaputt"))
                end)
                check("Dateien", function()
                  local f = fs.open("probe.txt", "w") f.write("Zeile eins") f.close()
                  assert(fs.exists("probe.txt"))
                  local r = fs.open("probe.txt", "r") local inhalt = r.readAll() r.close()
                  assert(inhalt == "Zeile eins", inhalt)
                  fs.makeDir("ordner") assert(fs.isDir("ordner"))
                  fs.delete("probe.txt") assert(not fs.exists("probe.txt"))
                end)
                check("require", function() local m = require("helfer") assert(m.doppelt(21) == 42) end)
                check("parallel gibt Koroutinen frei", function()
                  local function wartet() while true do coroutine.yield("nie") end end
                  for i = 1, 300 do
                    parallel.waitForAny(function() parallel.waitForAny(wartet, wartet) end, wartet, function() end)
                  end
                  local co = coroutine.create(wartet) coroutine.resume(co)
                  assert(coroutine.close(co) and coroutine.status(co) == "dead")
                end)
                check("format", function()
                  assert(string.format("%05d|%-4d|%+d|%.3d|%x|%X|%5.1f", -42, 7, 3, 5, 255, 255, 2.25):find("^%-0042|7   |%+3|005|ff|FF|  2%.%d$"))
                  assert(string.format("%d %5.2f %s", 3, 1.005, "x") == "3  1.00 x" or string.format("%5.2f", 1.005) == " 1.01")
                  assert(string.format("%.1f %.1f", 1 / 0, -1 / 0) == "inf -inf")
                  assert(not pcall(string.format, "%999999999d", 1) and not pcall(string.format, "%9999s", "a"))
                  assert(0xFFFFFFFFFFFFFFFFFF > 1e20)
                end)
                check("Umbenennen und Kopieren", function()
                  local f = fs.open("a.txt", "w") f.write("inhalt") f.close()
                  fs.move("a.txt", "neu/b.txt") assert(fs.exists("neu/b.txt") and not fs.exists("a.txt"))
                  fs.move("neu", "alt") assert(fs.exists("alt/b.txt") and not fs.exists("neu"))
                  assert(not pcall(fs.copy, "", "alles") and not fs.exists("alles"))
                  assert(not pcall(fs.move, "rom/bios.lua", "bios.lua") and not fs.exists("bios.lua"))
                  assert(not pcall(fs.move, "alt", "alt/innen") and fs.exists("alt/b.txt"))
                end)
                check("edit startet mit Strg+R auch aus einem Ordner", function()
                  fs.makeDir("mein ordner")
                  local f = fs.open("mein ordner/x y.lua", "w") f.write("local f = fs.open('lief.txt', 'w') f.write('ja') f.close()") f.close()
                  shell.setDir("mein ordner")
                  for _, k in ipairs({"leftCtrl", "r", "a", "leftCtrl", "q"}) do os.queueEvent("key", keys[k]) end
                  shell.run('edit "x y.lua"') shell.setDir("")
                  assert(fs.exists("lief.txt"), "nicht gestartet")
                end)
                check("Timer", function()
                  local id = os.startTimer(0.1)
                  repeat local ev, got = os.pullEvent("timer") until got == id
                end)
                check("Hardware", function() assert(os.getComputerID() ~= nil) assert(os.getDriveID() == """ + drive + """
) shell.run("id") end)
                """);
        CrazyGameTests.bootLater(h, be);
        h.runAfterDelay(30, () -> {   // „Neue Datei“ darf eine vorhandene nicht leeren
            var fs = be.getComputer().fileSystem();
            try {
                de.marcel1853.crazypc.network.FsNetwork.create(fs, "helfer.lua");
                h.fail("vorhandene Datei überschrieben");
            } catch (de.marcel1853.crazypc.lua.LuaError expected) {
                h.assertTrue(fs.read("helfer.lua").contains("doppelt"), "Inhalt weg");
            }
            de.marcel1853.crazypc.network.FsNetwork.create(fs, "neu.lua");
            h.assertTrue(fs.exists("neu.lua"), "nicht angelegt");
        });
        TestRig.succeedWhenScriptPassed(h, drive, be);
    }

    // ==================================================================
    // Monitore
    // ==================================================================

    static void monitor(GameTestHelper h) {
        int drive = 9002;
        ComputerBlockEntity be = TestRig.computer(h, PC, drive);
        TestRig.power(h, PC);
        h.setBlock(PC.east(), ModBlocks.MONITOR.get());
        TestRig.script(h, drive, """
                check("Monitor finden", function() assert(peripheral.find("monitor"), "kein Monitor") end)
                check("Textgröße", function()
                  local m = peripheral.find("monitor")
                  local w1 = m.getSize() m.setTextScale(2)
                  assert(m.getTextScale() == 2) assert(m.getSize() < w1, "Breite unverändert")
                end)
                check("Monitor schreiben", function()
                  local m = peripheral.find("monitor")
                  m.clear() m.setCursorPos(1, 1) m.write("Hallo")
                end)
                """);
        CrazyGameTests.bootLater(h, be);
        h.succeedWhen(() -> {
            String res = TestRig.readFile(h, drive, "ergebnis.txt");
            if (res == null || !res.contains("FERTIG")) throw new net.minecraft.gametest.framework.GameTestAssertException("Kein Ergebnis: " + TestRig.screen(be.getComputer().terminal));
            if (res.contains("FEHLER")) throw new net.minecraft.gametest.framework.GameTestAssertException(res);
            MonitorBlockEntity mon = de.marcel1853.crazypc.gametest.PortTests.be(h, PC.east(), MonitorBlockEntity.class);
            if (mon.terminal == null || !TestRig.screenContains(mon.terminal, "Hallo")) {
                throw new net.minecraft.gametest.framework.GameTestAssertException("Text fehlt auf dem Monitor");
            }
        });
    }

    static void monitorVerbund(GameTestHelper h) {
        BlockPos start = new BlockPos(1, 1, 4);
        for (int i = 0; i < 3; i++) {
            h.setBlock(start.east(i), ModBlocks.ADVANCED_EXPANDABLE_MONITOR.get());
            h.setBlock(start.east(i).above(), ModBlocks.ADVANCED_EXPANDABLE_MONITOR.get());
        }
        h.succeedWhen(() -> {
            MonitorBlockEntity any = de.marcel1853.crazypc.gametest.PortTests.be(h, start, MonitorBlockEntity.class);
            MonitorBlockEntity origin = any.getOrigin();
            if (origin == null) throw new net.minecraft.gametest.framework.GameTestAssertException("Kein Ursprung gefunden");
            if (origin.width != 3 || origin.height != 2) {
                throw new net.minecraft.gametest.framework.GameTestAssertException("Verbund ist " + origin.width + "×" + origin.height + " statt 3×2");
            }
            // Farbe gibt es erst mit einem Computer mit Grafikkarte (siehe gpu_monitore)
            if (origin.terminal == null || !origin.isAdvanced()) throw new net.minecraft.gametest.framework.GameTestAssertException("Erweiterter Monitor ohne Bildschirm");
        });
    }

    /** Einfache Monitore wachsen nicht zusammen. */
    static void monitorEinzeln(GameTestHelper h) {
        BlockPos start = new BlockPos(1, 1, 4);
        h.setBlock(start, ModBlocks.MONITOR.get());
        h.setBlock(start.east(), ModBlocks.MONITOR.get());
        h.runAfterDelay(5, () -> {
            for (BlockPos p : new BlockPos[]{start, start.east()}) {
                MonitorBlockEntity m = de.marcel1853.crazypc.gametest.PortTests.be(h, p, MonitorBlockEntity.class);
                h.assertTrue(m.width == 1 && m.height == 1 && m.isOrigin(), "Monitor nicht einzeln: " + m.width + "×" + m.height);
            }
            h.succeed();
        });
    }

    // ==================================================================
    // Laufwerk, Lautsprecher, Redstone
    // ==================================================================

    static void laufwerk(GameTestHelper h) {
        int drive = 9003, floppy = 9103;
        ComputerBlockEntity be = TestRig.computer(h, PC, drive);
        TestRig.power(h, PC);
        h.setBlock(PC.east(), ModBlocks.DISK_DRIVE.get());
        ItemStack disk = new ItemStack(ModItems.FLOPPY_DISK.get());
        disk.set(ModComponents.DRIVE_ID.get(), floppy);
        de.marcel1853.crazypc.gametest.PortTests.be(h, PC.east(), DiskDriveBlockEntity.class).insert(disk);
        TestRig.script(h, drive, """
                check("Diskette erkannt", function()
                  local d = peripheral.find("drive") assert(d, "kein Laufwerk")
                  assert(d.isDiskPresent()) assert(d.getDiskID() == 9103)
                end)
                check("Auf Diskette schreiben", function()
                  local p = peripheral.find("drive").getMountPath() assert(p, "nicht eingehängt")
                  local f = fs.open(p .. "/hallo.txt", "w") f.write("von der Diskette") f.close()
                end)
                check("Name setzen", function()
                  local d = peripheral.find("drive") d.setDiskLabel("Backup") assert(d.getDiskLabel() == "Backup")
                end)
                """);
        CrazyGameTests.bootLater(h, be);
        h.succeedWhen(() -> {
            String res = TestRig.readFile(h, drive, "ergebnis.txt");
            if (res == null || !res.contains("FERTIG")) throw new net.minecraft.gametest.framework.GameTestAssertException("Kein Ergebnis: " + TestRig.screen(be.getComputer().terminal));
            if (res.contains("FEHLER")) throw new net.minecraft.gametest.framework.GameTestAssertException(res);
            if (!"von der Diskette".equals(TestRig.readFile(h, floppy, "hallo.txt"))) {
                throw new net.minecraft.gametest.framework.GameTestAssertException("Datei fehlt auf der Diskette");
            }
        });
    }

    static void lautsprecher(GameTestHelper h) {
        int drive = 9004;
        ComputerBlockEntity be = TestRig.computer(h, PC, drive);
        TestRig.power(h, PC);
        h.setBlock(PC.east(), ModBlocks.SPEAKER.get());
        TestRig.script(h, drive, """
                check("Lautsprecher finden", function() assert(peripheral.find("speaker"), "kein Lautsprecher") end)
                check("Note spielen", function() assert(peripheral.find("speaker").playNote("harp", 1, 12) == true) end)
                check("Sound spielen", function() assert(peripheral.find("speaker").playSound("minecraft:block.note_block.bell") == true) end)
                check("Falsches Instrument", function()
                  local ok = pcall(peripheral.find("speaker").playNote, "quatsch") assert(not ok)
                end)
                check("Begrenzung pro Tick", function()
                  local s, blocked = peripheral.find("speaker"), false
                  for i = 1, 30 do if not s.playNote("bass") then blocked = true end end
                  assert(blocked, "keine Begrenzung")
                end)
                """);
        CrazyGameTests.bootLater(h, be);
        TestRig.succeedWhenScriptPassed(h, drive, be);
    }

    static void redstone(GameTestHelper h) {
        int drive = 9005;
        ComputerBlockEntity be = TestRig.computer(h, PC, drive);
        TestRig.power(h, PC);
        h.setBlock(PC.above(), Blocks.REDSTONE_LAMP);
        TestRig.script(h, drive, """
                check("Ausgang setzen", function() redstone.setOutput("top", true) end)
                """);
        CrazyGameTests.bootLater(h, be);
        h.succeedWhen(() -> {
            if (!h.getBlockState(PC.above()).getValue(RedstoneLampBlock.LIT)) {
                throw new net.minecraft.gametest.framework.GameTestAssertException("Lampe leuchtet nicht. Bildschirm: " + TestRig.screen(be.getComputer().terminal));
            }
        });
    }
}
