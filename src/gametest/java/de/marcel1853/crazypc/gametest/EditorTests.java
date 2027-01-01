package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.client.os.LuaCompletion;
import de.marcel1853.crazypc.client.os.LuaLibrary;
import de.marcel1853.crazypc.core.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;

import java.util.List;
import java.util.stream.Collectors;

/** Spieltest: Vorschläge im Editor. Das Nachschlagewerk muss genau zu den Funktionen eines echten Computers passen. */
final class EditorTests {
    private EditorTests() {
    }

    /** Vorschläge für die letzte Zeile, Cursor am Ende. */
    private static LuaCompletion.Result at(boolean explicit, String... lines) {
        List<String> l = List.of(lines);
        return LuaCompletion.complete(l, l.size() - 1, l.getLast().length(), explicit);
    }

    private static void expect(GameTestHelper h, String first, String... lines) {
        List<LuaCompletion.Item> items = at(false, lines).items();
        String got = items.isEmpty() ? "nichts" : items.getFirst().label();
        h.assertTrue(got.equals(first), String.join(" / ", lines) + ": " + got + " statt " + first);
    }

    static void vorschlaege(GameTestHelper h) {
        expect(h, "print", "pri");
        expect(h, "getMethods", "peripheral.getM");
        expect(h, "peripheral.getMethods", "for _, t in ipairs(getMeth");      // Bibliotheksname vergessen
        expect(h, "setTextScale", "local m = peripheral.find(\"monitor\")", "m.setTextS");
        expect(h, "playNote", "local box = peripheral.wrap(\"speaker_0\")", "box.play");
        expect(h, "readAll", "local f = fs.open(\"a.txt\", \"r\")", "local t = f.readA");
        expect(h, "monitor", "peripheral.find(\"mon");
        expect(h, "timer", "local e = os.pullEvent('ti");
        expect(h, "left", "redstone.setOutput(\"le");
        expect(h, "zaehler", "local zaehler = 1", "print(zae");
        expect(h, "function", "local func");
        expect(h, "for i = 1, 10 do", "for");
        expect(h, "write", "local m = peripheral.find(\"monitor\")", "m.");
        for (String none : new String[]{"-- pri", "print(\"pri", "local neu", "for se", "x = 12", "end", "repeat", "a ..", ""}) expect(h, "nichts", none);
        h.assertTrue(at(true, "").items().size() > 50 && at(true, "tsc").items().isEmpty() && !at(true, "term.scp").items().isEmpty(), "Strg+Leertaste");
        h.assertTrue(at(false, "pri").items().getFirst().insert().equals("print(¦)"), "Klammern");
        h.assertTrue(LuaCompletion.complete(List.of("pri(1)"), 0, 3, false).items().getFirst().insert().equals("print"), "doppelte Klammer");
        LuaCompletion.Call c = LuaCompletion.call(List.of("local f = fs.open(fs.combine(\"a\", \"b,c\"), "), 0, 42);
        h.assertTrue(c != null && c.entry().full().equals("fs.open") && c.arg() == 1, "Klammerhilfe: " + c);
        h.assertTrue(LuaCompletion.call(List.of("print(1) "), 0, 9) == null, "Klammerhilfe nach der Klammer");

        BlockPos pc = new BlockPos(2, 1, 2);
        ComputerBlockEntity be = TestRig.computer(h, pc, 9908);
        TestRig.power(h, pc);
        h.setBlock(pc.west(), ModBlocks.SPEAKER.get());
        h.setBlock(pc.east(), ModBlocks.ADVANCED_MONITOR.get());
        h.setBlock(pc.south(), ModBlocks.TANK.get());
        h.setBlock(pc.north(), ModBlocks.DISK_DRIVE.get());
        h.setBlock(pc.above(), ModBlocks.RADIO.get());
        StringBuilder want = new StringBuilder("local want = {");
        LuaLibrary.tables().forEach((t, list) -> want.append("[\"").append(t).append("\"] = {")
                .append(list.stream().map(e -> "[\"" + e.name() + "\"] = " + e.function()).collect(Collectors.joining(", "))).append("},\n"));
        TestRig.script(h, 9908, want + """
                }
                -- Britische Schreibweisen und Bibliotheken anderer Mods stehen nicht im Nachschlagewerk
                local function alias(n) return n:find("Colour") or n:find("Analogue") or n:find("serialise") or n:find("Grey") or n == "grey" end
                local function compare(name, list, real)
                  local bad = {}
                  for n, fn in pairs(list) do if (type(real[n]) == "function") ~= fn or real[n] == nil then bad[#bad + 1] = "gibt es nicht: " .. n end end
                  for n in pairs(real) do if list[n] == nil and not alias(n) then bad[#bad + 1] = "fehlt: " .. n end end
                  assert(#bad == 0, name .. " " .. table.concat(bad, ", "))
                end
                for t, list in pairs(want) do
                  if t ~= "global" and t ~= "robot" and t ~= "train" and t ~= "suit" and t ~= "event" and t ~= "file" and t:sub(1, 1) ~= "@" then
                    check(t, function() compare(t, list, t == "shell" and shell or _G[t]) end)
                  end
                end
                check("global", function()
                  local real = {}
                  for n, v in pairs(_G) do if type(v) == "function" then real[n] = v end end
                  compare("global", want.global, real)
                end)
                check("Datei", function()
                  local w = fs.open("x.txt", "w") for _, n in ipairs({"write", "writeLine", "flush", "close"}) do assert(w[n] and want.file[n], n) end w.close()
                  local r = fs.open("x.txt", "r") for _, n in ipairs({"readAll", "readLine", "read", "close"}) do assert(r[n] and want.file[n], n) end r.close()
                end)
                check("Geräte", function()
                  local seen = {}
                  for _, side in ipairs(peripheral.getNames()) do
                    local t = peripheral.getType(side) seen[t] = true
                    if want["@" .. t] then compare(t, want["@" .. t], peripheral.wrap(side)) end
                  end
                  for _, t in ipairs({"monitor", "speaker", "drive", "radio", "crazypc:tank"}) do assert(seen[t], "nicht gefunden: " .. t) end
                end)
                """);
        CrazyGameTests.bootLater(h, be);
        TestRig.succeedWhenScriptPassed(h, 9908, be);
    }
}
