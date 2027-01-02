package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.config.WebConfig;
import de.marcel1853.crazypc.security.PlayerRef;
import de.marcel1853.crazypc.web.WebCall;
import de.marcel1853.crazypc.web.WebTrust;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;

/** Spieltest: Es gilt die Erlaubnis dessen, der den Computer gesetzt hat; Gäste können nichts unterschieben. Dazu {@code /crazypc web}. */
final class WebUserTests {
    private WebUserTests() {
    }

    private static final BlockPos PC = new BlockPos(2, 1, 2), OTHER = new BlockPos(2, 1, 5);
    /** wer(1) = Besitzer tippt, wer(2) = Gast tippt, wer(3) = anderer Erlaubter tippt; wartet, bis es gilt. */
    private static final String WHO = """
            local function wer(n)
              redstone.setAnalogOutput("top", n)
              repeat sleep(0.1) until redstone.getAnalogOutput("top") == 0
            end
            local A = "https://a.beispiel.de"
            local function schreibe(p, t) local f, e = fs.open(p, "w") if not f then return nil, e end f.write(t) f.close() return true end
            for _, p in ipairs({"gast.lua", "gast2.lua", "kopie.lua", "text.txt", "text.lua", "eigen.lua", "neu.lua", "startup2.lua"}) do fs.delete(p) end
            """;

    static void command(GameTestHelper h) {
        boolean on = WebConfig.enabled(), listed = WebConfig.onlyListed();
        try {
            run(h, "off");
            h.assertFalse(WebConfig.enabled(), "off wirkt nicht");
            run(h, "on");
            run(h, "everyone");
            h.assertTrue(WebConfig.enabled() && !WebConfig.onlyListed(), "on oder everyone wirkt nicht");
            run(h, "listed");
            h.assertTrue(WebConfig.onlyListed(), "listed wirkt nicht");
        } finally {
            WebConfig.setEnabled(on);
            WebConfig.setOnlyListed(listed);
        }
        h.succeed();
    }

    /** Auf dem Computer läuft schon etwas mit Internet: Ein Gast macht nichts kaputt und bekommt nichts. */
    static void guest(GameTestHelper h) {
        ComputerBlockEntity be = start(h, PC, 9975, "Besitzer", WHO + """
                check("Besitzer", function()
                  assert(web.get(A).ok)
                  schreibe("eigen.lua", "return web.allowed()") schreibe("text.txt", "return web")
                end)
                wer(2)
                check("läuft beim Gast weiter", function() assert(web.allowed()) assert(web.get(A).ok) assert(web.guest() == "Gast") end)
                check("Gast startet Programm des Besitzers", function() assert(assert(loadfile("eigen.lua"))() == true) end)
                check("Gast ändert nichts", function()
                  assert(not schreibe("eigen.lua", "x") and not pcall(fs.delete, "eigen.lua") and not pcall(fs.move, "eigen.lua", "weg.lua"), "Programm geändert")
                  assert(not schreibe("startup2.lua", "x"), "Autostart angelegt")
                  assert(loadfile("eigen.lua")() == true)
                end)
                check("Gast hat keinen eigenen Code", function()
                  local f, e = load("return web.get('https://b.beispiel.de')") assert(f == nil and e:find("Besitzer"), tostring(e))
                  assert(schreibe("gast.lua", "return 1"), "eigene Datei") assert(loadfile("gast.lua") == nil)
                end)
                check("Gast benennt Text um", function()
                  fs.move("text.txt", "text.lua") assert(loadfile("text.lua") == nil)
                  fs.copy("eigen.lua", "kopie.lua") assert(loadfile("kopie.lua") == nil)
                end)
                check("Daten lesen geht", function() assert(textutils.unserialize("{a = 1}").a == 1) assert(schreibe("text.txt", "egal")) end)
                wer(1)
                check("Besitzer startet Datei vom Gast", function()
                  local f, e = loadfile("gast.lua") assert(f == nil and e:find("Gast"), tostring(e))
                  fs.copy("gast.lua", "gast2.lua") assert(loadfile("gast2.lua") == nil, "Kopie")
                  assert(loadfile("text.lua") == nil, "umbenannt")
                end)
                check("selbst gespeichert", function() schreibe("gast.lua", "return 2") assert(loadfile("gast.lua")() == 2) end)
                wer(3)
                check("anderer mit Erlaubnis", function()
                  assert(web.guest() == nil) assert(load("return 1")() == 1) assert(schreibe("neu.lua", "return 3")) assert(loadfile("neu.lua")() == 3)
                end)
                check("immer noch erlaubt", function() assert(web.get(A).ok) end)
                """);
        TestRig.succeedWhenScriptPassed(h, 9975, be);
    }

    /** Noch kein Internet genutzt: Der Gast darf programmieren, danach ist es bis zum Neustart gesperrt. */
    static void foreign(GameTestHelper h) {
        ComputerBlockEntity be = start(h, PC, 9976, "Besitzer", WHO + """
                check("erlaubt", function() assert(web.allowed()) end)
                wer(2)
                check("Gast programmiert", function() assert(web.allowed()) assert(load("return 5")() == 5) end)
                check("danach gesperrt", function()
                  local ok, e = web.allowed() assert(not ok and e:find("Gast"), tostring(e))
                  assert(web.get(A) == nil and web.connect("wss://a.beispiel.de") == nil)
                end)
                wer(1)
                check("auch wenn der Besitzer wieder tippt", function()
                  assert(not web.allowed()) schreibe("neu.lua", "return 1")
                end)
                """);
        // Ein Betreiber am Computer eines Spielers ohne Erlaubnis ändert nichts
        ComputerBlockEntity other = start(h, OTHER, 9978, "Gast", "");
        h.runAfterDelay(20, () -> other.getComputer().trust.operated(WebRequestTests.player(h, "Besitzer")));
        // Fernbefehl, noch vor dem Einschalten: Es zählt, wer den anderen Computer bedient
        other.getComputer().trust.operated(WebRequestTests.player(h, "Helfer"));
        WebTrust.pass(other.getComputer(), be.getComputer());
        h.assertTrue(be.getComputer().trust.writer().name().equals("Helfer"), "Fernbefehl vom falschen Spieler");
        h.succeedWhen(() -> {
            String res = TestRig.readFile(h, 9976, "ergebnis.txt"), no = TestRig.readFile(h, 9978, "ergebnis.txt");
            h.assertTrue(res != null && res.contains("FERTIG") && !res.contains("FEHLER") && no != null && no.contains("gesperrt"), res + " | " + no);
        });
    }

    private static ComputerBlockEntity start(GameTestHelper h, BlockPos at, int drive, String owner, String script) {
        for (String name : new String[]{"Besitzer", "Helfer"}) WebConfig.setPlayer(name, true);
        WebCall.line = WebRequestTests::answer;
        ComputerBlockEntity be = TestRig.computer(h, at, drive);
        TestRig.power(h, at);
        ServerPlayer p = WebRequestTests.player(h, owner);
        be.setNetOwner(PlayerRef.of(p));
        if (script.isEmpty()) TestRig.writeFile(h, drive, "startup.lua", "sleep(1) local f = fs.open('ergebnis.txt', 'w') f.write(web.allowed() and 'frei' or 'gesperrt') f.close()");
        else TestRig.script(h, drive, script);
        h.runAfterDelay(5, () -> be.getComputer().turnOn());
        h.onEachTick(() -> {
            Computer c = be.getComputer();
            int n = c.getOutput(1);
            if (n == 0) return;
            c.trust.operated(WebRequestTests.player(h, n == 1 ? "Besitzer" : n == 2 ? "Gast" : "Helfer"));
            c.setOutput(1, 0);
        });
        return be;
    }

    private static void run(GameTestHelper h, String what) {
        var server = h.getLevel().getServer();
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), "crazypc web " + what);
    }
}
