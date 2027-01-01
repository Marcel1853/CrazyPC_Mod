package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.blueprint.Graph;
import de.marcel1853.crazypc.blueprint.LuaCompiler;
import de.marcel1853.crazypc.blueprint.Node;
import de.marcel1853.crazypc.blueprint.NodeLibrary;
import de.marcel1853.crazypc.computer.PartKind;
import de.marcel1853.crazypc.core.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;

/** Spieltests zu Fehlern aus der Durchsicht des ganzen Codes: Lua-Sprache, Zeitgeber in Blueprints und ui, neu gesetzte Geräte. */
final class ReviewTests {
    private ReviewTests() {
    }

    static void sprache(GameTestHelper h) {
        BlockPos pc = new BlockPos(2, 1, 2);
        ComputerBlockEntity be = TestRig.computer(h, pc, 9876);
        TestRig.power(h, pc);
        TestRig.script(h, 9876, """
                local function same(a, b) assert(a == b, tostring(a) .. " statt " .. tostring(b)) end
                check("goto", function()
                  local s = ""
                  for i = 1, 5 do
                    if i % 2 == 0 then goto continue end
                    local quadrat = i * i
                    s = s .. quadrat .. ","
                    ::continue::
                  end
                  same(s, "1,9,25,")
                  for i = 1, 3 do for j = 1, 3 do if i * j == 4 then s = i .. ":" .. j goto raus end end end
                  ::raus:: same(s, "2:2")
                  local n = 0
                  ::nochmal:: n = n + 1
                  if n < 4 then goto nochmal end
                  same(n, 4)
                  local fns = {}
                  do local k = 1 ::a:: local x = k fns[k] = function() return x end k = k + 1 if k <= 3 then goto a end end
                  same(fns[1]() + fns[3](), 4)
                  local f, err = load("goto weg") assert(not f and err:find("no visible label 'weg'"), err)
                  f, err = load("goto z local x = 1 ::z:: print(x)") assert(not f and err:find("local 'x'"), err)
                  f, err = load("::a:: ::a::") assert(not f and err:find("already defined"), err)
                  assert(load("while true do if x then goto z end local y = 1 ::z:: ; end"))
                end)
                check("Zeile bei error", function()
                  same(load("local function f()\\nerror('x', 2)\\nend\\nlocal ok, e = pcall(function()\\nf()\\nend)\\nreturn e", "t")(), "t:5: x")
                  same(load("local ok, e = pcall(function()\\nerror('x')\\nend)\\nreturn e", "t")(), "t:2: x")
                  same(select(2, pcall(error, "x", 0)), "x")
                end)
                check("Warteschlange", function()
                  local q, kopf = {}, 1
                  for i = 1, 5000 do q[i] = i if i > 3 then same(q[kopf], kopf) q[kopf] = nil kopf = kopf + 1 end end
                  local n = 0 for k, v in pairs(q) do same(k, v) n = n + 1 end same(n, 3)
                  for i = 1, 200 do q[i] = -i end same(#q, 200) same(q[4999], 4999)
                end)
                check("Löschen in pairs", function()
                  local t = {1, 2, 3, a = 4} local n = 0
                  for k in pairs(t) do n = n + 1 if k == 3 then table.remove(t) end end
                  same(n, 4) same(#t, 2) assert(not pcall(next, t, "gibtsnicht"))
                end)
                check("Texte", function()
                  same((""):rep(1e9), "") same("\\u{e4}\\u{1F600}", "ä😀") assert(not load("return '\\\\u{zz}'"))
                  same(load("\\u{FEFF}return 5")(), 5)
                  assert(not pcall(string.gsub, ("x"):rep(100000), "x*", ("%0"):rep(100000)))
                end)
                check("Rechnen", function()
                  same(-7 % 3, 2) same(7 % -3, -2) same(-7 // 2, -4) same(2 ^ 10, 1024) same("5" + 1, 6) same(1 << 4 | 3, 19) same(~0, -1)
                  same(1 < 2 and 2 <= 2 and 3 > 2 and 3 >= 3 and "a" < "b" and 1 ~= 2, true)
                end)
                check("Sortieren", function()
                  local t, fragen = {}, 0
                  for i = 1, 300 do t[i] = {math.random(20), i} end
                  table.sort(t, function(a, b) fragen = fragen + 1 return a[1] < b[1] end)
                  for i = 2, 300 do local a, b = t[i - 1], t[i] assert(a[1] < b[1] or a[1] == b[1] and a[2] < b[2], i) end
                  assert(fragen < 2500, fragen)
                  table.sort(t, function() return true end) same(#t, 300)
                  local z = {3, 1, 2} table.sort(z) same(table.concat(z), "123")
                  assert(not pcall(table.sort, {1, "a"}))
                end)
                check("Datum und Zeitgeber", function()
                  same(os.date("%Y-%m-%d %H:%M:%S", os.time({year = 2026, month = 14, day = 1, hour = 3})), "2027-02-01 03:00:00")
                  local spaet, bald = os.startTimer(1e12), os.startTimer(0.2)
                  local _, id repeat _, id = os.pullEvent("timer") until id == spaet or id == bald
                  same(id, bald) os.cancelTimer(spaet)
                end)
                check("Kleinigkeiten", function()
                  parallel.waitForAll()
                  local t = textutils.unserialize(textutils.serialize({math.huge, -math.huge, 0/0}))
                  same(t[1], math.huge) same(t[2], -math.huge) assert(t[3] ~= t[3])
                  same(rawset({}, 1, 2)[1], 2)
                end)
                """);
        CrazyGameTests.bootLater(h, be);
        TestRig.succeedWhenScriptPassed(h, 9876, be);
    }

    /** Wartet ein Ablauf, dürfen die anderen Zeitgeber nicht für immer stehen bleiben. */
    static void zeitgeber(GameTestHelper h) {
        NodeLibrary lib = new NodeLibrary();
        BlockPos pc = new BlockPos(2, 1, 2);
        ComputerBlockEntity be = TestRig.computer(h, pc, 9877);
        be.getParts().setItem(6, TestRig.part(PartKind.GPU_2));
        TestRig.power(h, pc);

        Graph g = new Graph();
        Node slow = g.add(lib.get("ev_timer"), 0, 0), fast = g.add(lib.get("ev_timer"), 0, 0), wait = g.add(lib.get("fl_wait"), 0, 0);
        slow.values.put("sekunden", "0.2");
        fast.values.put("sekunden", "0.3");
        Node count = g.add(lib.get("lua_code"), 0, 0);
        count.values.put("code", "zahl = (zahl or 0) + 1 if zahl == 4 then error('geschafft', 0) end");
        h.assertTrue(g.connect(slow, "then", wait, "in") && g.connect(fast, "then", count, "in"), "Verbindungen");
        String plan = LuaCompiler.compile(g, "plan").lua();

        TestRig.script(h, 9877, "local plan = [==[" + plan + "]==]\n" + """
                check("Blueprint", function()
                  local ok, err = pcall(assert(load(plan, "plan")))
                  assert(not ok and err == "geschafft", tostring(err))
                end)
                check("ui", function()
                  local app, n = require("ui").new(), 0
                  app:every(0.2, function() sleep(0.5) end)
                  app:every(0.3, function() n = n + 1 if n == 4 then app:stop() end end)
                  app:run()
                  assert(n == 4)
                end)
                """);
        CrazyGameTests.bootLater(h, be);
        TestRig.succeedWhenScriptPassed(h, 9877, be);
    }

    /** Jeder „Wenn“-Baustein, dessen Ausgänge wieder zusammenführen, verdoppelt den Code: Das muss eine Grenze haben. */
    static void grosserBlueprint(GameTestHelper h) {
        NodeLibrary lib = new NodeLibrary();
        Graph g = new Graph();
        Node before = g.add(lib.get("ev_start"), 0, 0), sum = g.add(lib.get("da_concat"), 0, 0);
        for (int i = 0; i < 60; i++) {
            Node branch = g.add(lib.get("fl_if"), 0, 0), next = g.add(lib.get("da_concat"), 0, 0);
            for (String out : before.def.id.equals("ev_start") ? new String[]{"then"} : new String[]{"dann", "sonst"}) h.assertTrue(g.connect(before, out, branch, "in"), out);
            g.connect(sum, "ergebnis", next, "a");
            g.connect(sum, "ergebnis", next, "b");
            before = branch;
            sum = next;
        }
        Node print = g.add(lib.get("ac_print"), 0, 0);
        g.connect(before, "dann", print, "in");
        g.connect(sum, "ergebnis", print, "text");
        LuaCompiler.Result r = LuaCompiler.compile(g, "gross");
        h.assertTrue(r.lua().length() < 1_000_000 && !r.warnings().isEmpty(), "Länge " + r.lua().length());
        h.assertTrue(LuaCompiler.Ctx.ident("end").equals("end_") && LuaCompiler.Ctx.ident("ende").equals("ende"), "Name");
        h.succeed();
    }

    /** Ein Programm hält das Gerät aus peripheral.wrap fest; nach Ab- und Aufbau muss es das neue treffen. */
    static void neuGesetzt(GameTestHelper h) {
        BlockPos pc = new BlockPos(3, 1, 3), mon = pc.east();
        ComputerBlockEntity be = TestRig.computer(h, pc, 9878);
        TestRig.power(h, pc);
        h.setBlock(mon, ModBlocks.ADVANCED_MONITOR.get());
        TestRig.script(h, 9878, """
                check("Monitor neu gesetzt", function()
                  local name, m
                  for _, n in ipairs(peripheral.getNames()) do if peripheral.getType(n) == "monitor" then name, m = n, peripheral.wrap(n) end end
                  m.write("alt")
                  fs.open("bereit.txt", "w").close()
                  os.pullEvent("peripheral_detach")
                  assert(not pcall(m.write, "weg"))
                  os.pullEvent("peripheral")
                  m.setCursorPos(1, 1) m.write("neu")
                  assert(peripheral.wrap(name).getLine(1):find("neu"), "Bild nicht auf dem neuen Monitor")
                end)
                """);
        int[] at = {0};
        h.onEachTick(() -> {
            if (at[0] == 0 && TestRig.readFile(h, 9878, "bereit.txt") == null) return;
            if (at[0]++ == 2) h.setBlock(mon, Blocks.AIR);
            if (at[0] == 40) h.setBlock(mon, ModBlocks.ADVANCED_MONITOR.get());
        });
        CrazyGameTests.bootLater(h, be);
        TestRig.succeedWhenScriptPassed(h, 9878, be);
    }
}
