package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;

/** Spieltest: Vorschläge und Verlauf der Eingabezeile. */
final class ShellTests {
    private ShellTests() {
    }

    static void vorschlaege(GameTestHelper h) {
        BlockPos pc = new BlockPos(2, 1, 2);
        ComputerBlockEntity be = TestRig.computer(h, pc, 9907);
        TestRig.power(h, pc);
        TestRig.script(h, 9907, """
                local function typed(text, ...)
                  for c in text:gmatch(".") do os.queueEvent("char", c) end
                  for _, k in ipairs({...}) do os.queueEvent("key", k) end
                  os.queueEvent("key", keys.enter)
                end
                check("Programm", function()
                  local all = table.concat(shell.complete("perip"), ",")
                  assert(all == "herals", all)
                end)
                check("Ordner und Dateien", function()
                  fs.makeDir("bauplan") fs.makeDir("bauplan/alt")
                  local f = fs.open("bauplan/neu.txt", "w") f.write("x") f.close()
                  assert(shell.complete("cat baup")[1] == "lan/")
                  assert(shell.complete("cat bauplan/")[2] == "neu.txt")
                  assert(#shell.complete("cd bauplan/") == 1, "cd zeigt Dateien")
                end)
                check("Tab", function()
                  typed("rebo", keys.tab)
                  local s = read(nil, {}, shell.complete) assert(s == "reboot", s)
                end)
                check("Tab blättert, Tippen bleibt", function()
                  local two = function() return {"eins", "zwei"} end
                  typed("a", keys.tab, keys.tab) local s = read(nil, {}, two) assert(s == "azwei", s)
                  typed("a", keys.tab, keys.tab, keys.tab) s = read(nil, {}, two) assert(s == "aeins", s)
                  typed("a") s = read(nil, {}, two) assert(s == "a", s)
                end)
                check("Verlauf zuerst, Pfeil rechts", function()
                  typed("cat", keys.right)
                  local s = read(nil, {"cat alt.txt", "cat neu.txt"}, shell.complete) assert(s == "cat neu.txt", s)
                  typed("", keys.up, keys.up)
                  s = read(nil, {"erster", "zweiter"}) assert(s == "erster", s)
                end)
                check("Lange Zeile bleibt ganz", function()
                  local w, h = term.getSize()
                  term.setCursorPos(1, h)
                  local long = string.rep("abcdefghi ", 15)
                  typed(long) local s = read() assert(s == long, s)
                  local _, y = term.getCursorPos() assert(y == h, "Cursor in Zeile " .. y)
                end)
                check("Passwort verrät nichts", function()
                  typed("ge", keys.tab) local s = read("*", {"geheim"}) assert(s == "ge", s)
                end)
                """);
        CrazyGameTests.bootLater(h, be);
        TestRig.succeedWhenScriptPassed(h, 9907, be);
    }
}
