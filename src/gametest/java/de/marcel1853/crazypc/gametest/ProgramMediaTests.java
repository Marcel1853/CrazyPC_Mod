package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.block.DiskDriveBlockEntity;
import de.marcel1853.crazypc.computer.PartKind;
import de.marcel1853.crazypc.computer.ProgramMedia;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.core.init.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/** Medien mit fertigem Programm: Beute im Datenbunker und Benutzung am Computer. */
final class ProgramMediaTests {
    private ProgramMediaTests() {
    }

    /** Gutes Programm extrem selten und nur im Tresor, Scherzprogramme öfter; nur auf Diskette, USB-Stick oder HDD. */
    static void beute(GameTestHelper h) {
        double[] vault = rate(h, "bunker_vault"), storage = rate(h, "bunker_storage");
        h.assertTrue(vault[0] > 0.003 && vault[0] < 0.02, "Radiosender im Tresor: " + vault[0]);
        h.assertTrue(vault[1] > 0.2 && vault[1] < 0.3, "Scherze im Tresor: " + vault[1]);
        h.assertTrue(vault[2] > 0.07 && vault[2] < 0.13 && storage[2] > 0.02 && storage[2] < 0.06, "Demos: " + vault[2] + " " + storage[2]);
        h.assertTrue(storage[0] == 0 && storage[1] > 0.03 && storage[1] < 0.07, "Lager: " + storage[0] + " " + storage[1]);
        h.succeed();
    }

    /** Anteil der Kisten mit gutem Programm und mit Scherzprogramm. */
    private static double[] rate(GameTestHelper h, String name) {
        LootTable table = h.getLevel().getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE,
                ResourceLocation.fromNamespaceAndPath("crazypc", "chests/" + name)));
        LootParams params = new LootParams.Builder(h.getLevel()).withParameter(LootContextParams.ORIGIN, Vec3.ZERO).create(LootContextParamSets.CHEST);
        double[] found = new double[3];
        for (int i = 1; i <= 4000; i++) {
            for (ItemStack s : table.getRandomItems(params, i * 7919L)) {
                String program = s.get(ModComponents.PROGRAM.get());
                if (program == null) continue;
                found[program.equals("radiosender") ? 0 : ProgramMedia.DEMOS.contains(program) ? 2 : 1] += 1 / 4000.0;
                String item = BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
                h.assertTrue(ProgramMedia.PROGRAMS.contains(program) || ProgramMedia.DEMOS.contains(program), "unbekanntes Programm " + program);
                h.assertTrue(item.equals("floppy_disk") || item.equals("hdd") || item.startsWith("usb_stick"), "falsches Medium " + item);
            }
        }
        return found;
    }

    /** Jedes Scherzprogramm läuft durch, lässt sich mit Strg+T abbrechen und lässt Dateien und Redstone in Ruhe. */
    static void scherze(GameTestHelper h) {
        BlockPos pc = new BlockPos(3, 1, 3);
        ComputerBlockEntity be = TestRig.computer(h, pc, 9795);
        be.getParts().setItem(6, TestRig.part(PartKind.GPU_2));
        TestRig.power(h, pc);
        StringBuilder names = new StringBuilder();
        for (String p : ProgramMedia.PROGRAMS) {
            if (p.equals("radiosender")) continue;
            int id = ProgramMedia.idOf(h.getLevel().getServer(), ProgramMedia.with(TestRig.part(PartKind.HDD), p));
            TestRig.writeFile(h, 9795, p + ".lua", TestRig.readFile(h, id, p + ".lua"));
            names.append('"').append(p).append("\", ");
        }
        TestRig.script(h, 9795, "local namen = {" + names + "}\n" + """
                local function zustand()
                  local t = {}
                  for _, n in ipairs(fs.list("")) do t[#t + 1] = n .. (fs.isDir(n) and "" or fs.getSize(n)) end
                  for _, s in ipairs(redstone.getSides()) do t[#t + 1] = tostring(redstone.getOutput(s)) end
                  return table.concat(t, ",")
                end
                local vorher = zustand()
                local fehler
                local function starte(name, schnell)
                  fehler = nil
                  local env = setmetatable({printError = function(e) fehler = tostring(e) end}, {__index = _G})
                  if schnell then
                    env.sleep = function() end
                    env.math = setmetatable({random = function(a, b) return b and a or a and 1 or 0.5 end}, {__index = math})
                  end
                  assert(loadfile(name .. ".lua", env))()
                  assert(not fehler, fehler)
                end
                for _, name in ipairs(namen) do
                  check(name .. " abbrechen", function()
                    os.queueEvent("terminate")
                    local t = os.clock()
                    starte(name, false)
                    assert(os.clock() - t < 3, "läuft weiter")
                  end)
                end
                for _, name in ipairs(namen) do
                  check(name .. " durchlaufen", function()
                    if name == "virenscanner" then os.queueEvent("mouse_click", 1, 3, 3, 1, 1, "Test") end
                    if name == "gratis_strom" then
                      local w, h = term.getSize()
                      os.queueEvent("mouse_click", 1, w // 2, h // 2 + 1, nil, nil, "Test")
                      for i = 1, 11 do os.queueEvent("mouse_click", 1, 5, 6, nil, nil, "Test") end
                      os.queueEvent("mouse_click", 1, w - 5, h - 3, nil, nil, "Test")
                      os.queueEvent("mouse_up", 1, w - 5, h - 3, nil, nil, "Test")
                    end
                    starte(name, true)
                  end)
                end
                check("nichts verändert", function() assert(zustand() == vorher, zustand()) end)
                """);
        h.runAfterDelay(5, () -> be.getComputer().turnOn());
        TestRig.succeedWhenScriptPassed(h, 9795, be);
    }

    /** Demos liegen nicht mehr im System, nur auf Fund-Medien; ohne Monitor und Grafikkarte kommt eine Meldung statt eines Fehlers. */
    static void demos(GameTestHelper h) {
        BlockPos pc = new BlockPos(3, 1, 3);
        ComputerBlockEntity be = TestRig.computer(h, pc, 9958);
        be.getParts().setItem(6, ItemStack.EMPTY);
        TestRig.power(h, pc);
        StringBuilder names = new StringBuilder();
        for (String p : ProgramMedia.DEMOS) {
            int id = ProgramMedia.idOf(h.getLevel().getServer(), ProgramMedia.with(TestRig.part(PartKind.HDD), p));
            TestRig.writeFile(h, 9958, p + ".lua", TestRig.readFile(h, id, p + ".lua"));
            names.append('"').append(p).append("\", ");
        }
        TestRig.script(h, 9958, "local namen = {" + names + "}\n" + """
                check("nicht im System", function() assert(not fs.exists("/rom/demos")) end)
                for _, name in ipairs(namen) do
                  check(name, function()
                    local text
                    assert(loadfile(name .. ".lua", setmetatable({print = function(t) text = t end}, {__index = _G})))()
                    assert(text, "keine Meldung")
                  end)
                end
                """);
        h.runAfterDelay(5, () -> be.getComputer().turnOn());
        TestRig.succeedWhenScriptPassed(h, 9958, be);
    }

    /** Diskette ins Laufwerk: Das Programm liegt darauf und lässt sich laden. HDD: liegt direkt im Hauptordner. */
    static void benutzen(GameTestHelper h) {
        ItemStack hdd = ProgramMedia.with(TestRig.part(PartKind.HDD), "radiosender");
        int id = ProgramMedia.idOf(h.getLevel().getServer(), hdd);
        String text = TestRig.readFile(h, id, "radiosender.lua");
        h.assertTrue(text != null && text.contains("require(\"ui\")"), "Programm fehlt auf der HDD");
        h.assertTrue(ProgramMedia.idOf(h.getLevel().getServer(), hdd) == id, "ID wechselt");
        BlockPos pc = new BlockPos(3, 1, 3), drive = pc.above();
        ComputerBlockEntity be = TestRig.computer(h, pc, 9794);
        TestRig.power(h, pc);
        h.setBlock(drive, ModBlocks.DISK_DRIVE.get());
        de.marcel1853.crazypc.gametest.PortTests.be(h, drive, DiskDriveBlockEntity.class).insert(ProgramMedia.with(new ItemStack(ModItems.FLOPPY_DISK.get()), "radiosender"));
        TestRig.script(h, 9794, """
                check("Programm auf Diskette", function()
                  for i = 1, 40 do if fs.exists("disk/radiosender.lua") then break end sleep(0.1) end
                  assert(loadfile("disk/radiosender.lua"))
                  assert(shell.resolveProgram("disk/radiosender"), "Start über disk/radiosender")
                end)
                """);
        h.runAfterDelay(5, () -> be.getComputer().turnOn());
        TestRig.succeedWhenScriptPassed(h, 9794, be);
    }
}
