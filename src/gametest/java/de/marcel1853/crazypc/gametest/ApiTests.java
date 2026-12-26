package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.api.CrazyPcApi;
import de.marcel1853.crazypc.api.LuaCallable;
import de.marcel1853.crazypc.api.ProgramContext;
import de.marcel1853.crazypc.api.ProgramLanguage;
import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.integration.ScriptAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Blocks;

import java.util.List;
import java.util.Map;

/** Spieltests für die Mod-API: eigene Sprachen (Beispiel-Mod BASIC und eine nach Lua übersetzte) und Befehle für fremde Blöcke. */
final class ApiTests {
    private static final BlockPos PC = new BlockPos(3, 1, 3);

    static {
        // Übersetzte Sprache: jede Zeile „rufe x“ wird zu x()
        CrazyPcApi.registerLanguage("tst", new ProgramLanguage() {
            @Override
            public String name() {
                return "Test";
            }

            @Override
            public Object run(ProgramContext p) {
                if (p.source().startsWith("java")) {
                    LuaCallable twice = a -> new Object[]{(Double) a[0] * 2};
                    return Map.of("doppelt", twice, "liste", List.of(1, 2, 3), "args", p.args().size());
                }
                Object[] r = p.runLua(p.source().replaceAll("rufe (\\w+)", "$1()"));
                return r.length == 0 ? null : r[0];
            }
        });
    }

    private ApiTests() {
    }

    static void sprachen(GameTestHelper h) {
        ComputerBlockEntity be = TestRig.computer(h, PC, 9959);
        TestRig.power(h, PC);
        TestRig.writeFile(h, 9959, "zaehl.bas", """
                10 REM zählt von 1 bis 4 und schreibt die Summe in eine Datei
                LET s = 0
                FOR i = 1 TO 4
                LET s = s + i * 2
                NEXT
                IF s = 20 THEN GOSUB 100
                IF s <> 20 THEN PRINT "falsch"
                CALL "ergebnis", s, LUA("os.getComputerID")
                PRINT "Summe ", s
                END
                100 LET t = "gut"
                PRINT t + "!"
                RETURN
                """);
        TestRig.writeFile(h, 9959, "kaputt.bas", "PRINT 1\nFOO 2\n");
        TestRig.writeFile(h, 9959, "ewig.bas", "10 LET a = a + 1\nSLEEP 0.05\nGOTO 10\n");
        TestRig.writeFile(h, 9959, "start.tst", "gestartet = (gestartet or 0) + 1\nrufe hilfe\nreturn {wert = 7}");
        TestRig.writeFile(h, 9959, "modul.tst", "java");
        TestRig.script(h, 9959, """
                check("BASIC", function()
                  local summe, nummer
                  _G.ergebnis = function(s, n) summe, nummer = s, n end
                  assert(shell.run("zaehl"), "lief nicht")
                  assert(summe == 20 and nummer == os.getComputerID(), tostring(summe) .. " " .. tostring(nummer))
                  assert(os.languages().bas == "BASIC" and shell.resolveProgram("zaehl") == "zaehl.bas")
                  assert(basic.version() == "1.0")
                end)
                check("Fehler mit Zeile", function()
                  local ok, e = pcall(loadfile("kaputt.bas"))
                  assert(not ok and tostring(e):find("^kaputt.bas:2: unknown command FOO"), tostring(e))
                end)
                check("Abbrechen", function()
                  local n = 0
                  parallel.waitForAny(function() shell.run("ewig") end, function() sleep(0.2) n = 1 end)
                  assert(n == 1)
                end)
                check("Übersetzt nach Lua", function()
                  local geholfen
                  _G.hilfe = function() geholfen = true end
                  local m = require("start")
                  assert(m.wert == 7 and geholfen, tostring(m.wert))
                end)
                check("Werte aus Java", function()
                  local m = dofile("modul.tst")
                  assert(m.doppelt(21) == 42 and m.liste[3] == 3 and m.args == 0)
                end)
                """);
        h.runAfterDelay(5, () -> be.getComputer().turnOn());
        TestRig.succeedWhenScriptPassed(h, 9959, be);
    }

    static void fremdeBloecke(GameTestHelper h) {
        ComputerBlockEntity be = TestRig.computer(h, PC, 9960);
        TestRig.power(h, PC);
        h.setBlock(PC.above(), Blocks.BEEHIVE.defaultBlockState().setValue(BeehiveBlock.HONEY_LEVEL, 3));
        TestRig.script(h, 9960, """
                check("Bienenstock", function()
                  assert(peripheral.getType("top") == "minecraft:beehive" and peripheral.hasType("top", "beehive"))
                  local b = peripheral.find("beehive")
                  assert(b.getHoney() == 3 and b.getStatus().honey == 3 and b.getStatus().bees == 0)
                  assert(b.getBlock().name == "minecraft:beehive", "eigene Befehle fehlen")
                  assert(shell.run("bees"))
                end)
                """);
        h.runAfterDelay(5, () -> be.getComputer().turnOn());
        TestRig.succeedWhenScriptPassed(h, 9960, be);
    }

    /** Zugang für KubeJS, hier ohne KubeJS aufgerufen; zweimal anmelden wie nach /reload, das Neue gilt. */
    static void skripte(GameTestHelper h) {
        ScriptAccess js = ScriptAccess.INSTANCE;
        for (int i = 1; i <= 2; i++) {
            int n = i;
            js.library("skript", l -> l.add("hallo", (computer, args) -> args.getString(0) + n));
            js.block("#minecraft:beehives", "skript_stock", l -> l.add("ort", (block, args) -> Map.of("y", block.pos().getY(), "n", n)));
            js.program("skriptprogramm", "skript_lief = " + n);
            js.language("sk", "Skriptsprache", (source, path) -> source.replace("sage", "return " + n + ","));
        }
        ComputerBlockEntity be = TestRig.computer(h, PC, 9961);
        TestRig.power(h, PC);
        h.setBlock(PC.above(), Blocks.BEE_NEST);
        TestRig.writeFile(h, 9961, "a.sk", "sage 5");
        TestRig.script(h, 9961, """
                check("Skripte", function()
                  assert(skript.hallo("x") == "x2")
                  assert(peripheral.find("skript_stock").ort().n == 2)
                  local env = {} os.run(env, "rom/programs/skriptprogramm.lua") assert(env.skript_lief == 2)
                  assert(dofile("a.sk") == 2 and os.languages().sk == "Skriptsprache")
                  assert(not pcall(skript.hallo))
                end)
                """);
        h.runAfterDelay(5, () -> be.getComputer().turnOn());
        TestRig.succeedWhenScriptPassed(h, 9961, be);
    }

    /** Mit echtem KubeJS: prüft docs/beispiel-kubejs. Dafür KubeJS und Rhino nach run-gametest/mods und das Skript nach run-gametest/kubejs legen. */
    static void kubejs(GameTestHelper h) {
        if (!net.neoforged.fml.ModList.get().isLoaded("kubejs")) {
            h.succeed();
            return;
        }
        ComputerBlockEntity be = TestRig.computer(h, PC, 9962);
        TestRig.power(h, PC);
        h.setBlock(PC.above(), Blocks.COMPOSTER.defaultBlockState().setValue(net.minecraft.world.level.block.ComposterBlock.LEVEL, 8));
        TestRig.writeFile(h, 9962, "hallo.say", "Guten Tag\nZeile 2");
        TestRig.script(h, 9962, """
                check("KubeJS", function()
                  assert(pack.greet("Alex") == "Hello Alex from computer " .. os.getComputerID(), pack.greet("Alex"))
                  assert(pack.greet():find("^Hello you") and type(pack.players()) == "table")
                  local s = peripheral.find("composter").getStatus()
                  assert(s.level == 8 and s.full == true, tostring(s.level) .. " " .. tostring(s.full))
                  local gedruckt, alt = {}, print
                  _G.print = function(t) gedruckt[#gedruckt + 1] = t end
                  local ok1, ok2 = shell.run("hallo"), shell.run("welcome", "Bo")
                  _G.print = alt
                  assert(ok1 and ok2 and gedruckt[1] == "Guten Tag" and gedruckt[2] == "Zeile 2" and gedruckt[3]:find("^Hello Bo"), table.concat(gedruckt, "/"))
                end)
                """);
        h.runAfterDelay(5, () -> be.getComputer().turnOn());
        TestRig.succeedWhenScriptPassed(h, 9962, be);
    }
}
