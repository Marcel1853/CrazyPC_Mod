package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.computer.WebAccess;
import de.marcel1853.crazypc.lua.LuaError;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;

/** Spieltest: Programme aus dem Internet – mit einem nachgemachten Internet, nur {@link #real} geht auf Wunsch wirklich ins Netz. */
final class WebTests {
    private WebTests() {
    }

    private static final String RAW = "https://raw.githubusercontent.com/";

    private static WebAccess.Reply answer(URI u) throws IOException {
        String s = u.toString(), text;
        String to = null;
        int status = 200;
        switch (s) {
            case "https://pastebin.com/raw/AbCd1234" -> text = "print('Grüße aus dem Netz')\nreturn 1\n";
            case RAW + "wer/was/HEAD/ordner/gruss.lua" -> text = "local a = ...\nergebnis_import = 'lief ' .. tostring(a)\n";
            case RAW + "wer/was/main/seite.lua" -> text = "<!DOCTYPE html><html></html>";
            case RAW + "wer/was/main/gross.lua" -> text = "x".repeat(600 * 1024);
            case RAW + "wer/was/main/boese.lua" -> {
                text = "";
                status = 302;
                to = "https://192.168.0.1/admin";
            }
            case RAW + "wer/was/main/umzug.lua" -> {
                text = "";
                status = 301;
                to = "/wer/was/HEAD/ordner/gruss.lua";
            }
            case RAW + "wer/was/main/kreis.lua" -> {
                text = "";
                status = 302;
                to = s;
            }
            default -> {
                text = "404";
                status = 404;
            }
        }
        InputStream body = new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8));
        return new WebAccess.Reply(status, to, body);
    }

    static void internet(GameTestHelper h) {
        WebAccess.transport = WebTests::answer;
        address(h, "AbCd1234", "https://pastebin.com/raw/AbCd1234", "pastebin_AbCd1234.lua");
        address(h, "https://pastebin.com/AbCd1234", "https://pastebin.com/raw/AbCd1234", "pastebin_AbCd1234.lua");
        address(h, "https://github.com/wer/was/blob/main/a/b.lua", RAW + "wer/was/main/a/b.lua", "b.lua");
        address(h, "wer/was/a/b.lua", RAW + "wer/was/HEAD/a/b.lua", "b.lua");
        for (String bad : new String[]{"https://example.com/a.lua", "https://localhost/a", "https://raw.githubusercontent.com:8080/a",
                "https://pastebin.com@192.168.0.1/a", "file:///etc/passwd", "https://raw.githubusercontent.com.evil.de/a"}) {
            boolean blocked = false;
            try {
                WebAccess.check(WebAccess.resolve(bad).uri());
            } catch (LuaError e) {
                blocked = true;
            }
            h.assertTrue(blocked, "nicht gesperrt: " + bad);
        }
        try {
            for (String ip : new String[]{"127.0.0.1", "10.1.2.3", "192.168.178.1", "172.16.0.9", "169.254.1.1", "100.64.0.1", "0.0.0.0", "::1", "fd00::1", "fe80::1"}) {
                h.assertFalse(WebAccess.isPublic(InetAddress.getByName(ip)), "gilt als öffentlich: " + ip);
            }
            h.assertTrue(WebAccess.isPublic(InetAddress.getByName("151.101.0.133")), "öffentliche Adresse gesperrt");
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }

        BlockPos at = new BlockPos(2, 1, 2);
        ComputerBlockEntity be = TestRig.computer(h, at, 9871);
        TestRig.power(h, at);
        for (String f : new String[]{"gruss.lua", "paste.lua", "seite.lua", "bau.lua"}) {
            try {
                java.nio.file.Files.deleteIfExists(TestRig.driveDir(h, 9871).resolve(f));
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        }
        TestRig.script(h, 9871, """
                check("lesen", function()
                  local g = assert(http.get("https://pastebin.com/raw/AbCd1234"))
                  assert(g.getResponseCode() == 200)
                  assert(g.readLine() == "print('Grüße aus dem Netz')")
                  assert(g.readAll() == "return 1\\n") g.close()
                end)
                check("Weiterleitung", function() assert(http.get("https://raw.githubusercontent.com/wer/was/main/umzug.lua")) end)
                local function geht_nicht(name, a)
                  check(name, function() local g, e = http.get(a) assert(g == nil and type(e) == "string", "ging durch") end)
                end
                geht_nicht("ins Heimnetz umgeleitet", "https://raw.githubusercontent.com/wer/was/main/boese.lua")
                geht_nicht("Kreis", "https://raw.githubusercontent.com/wer/was/main/kreis.lua")
                geht_nicht("zu groß", "https://raw.githubusercontent.com/wer/was/main/gross.lua")
                geht_nicht("404", "https://raw.githubusercontent.com/wer/was/main/nix.lua")
                geht_nicht("fremde Seite", "https://example.com/x.lua")
                check("import", function()
                  shell.run("import", "wer/was/ordner/gruss.lua")
                  assert(fs.exists("gruss.lua"), "nicht gespeichert")
                  shell.run("pastebin", "get", "AbCd1234", "paste.lua")
                  assert(fs.exists("paste.lua"), "pastebin speichert nicht")
                end)
                check("starten", function()
                  _G.ergebnis_import = nil
                  shell.run("wget", "run", "wer/was/ordner/gruss.lua", "7")
                end)
                check("Internetseite abgewiesen", function()
                  shell.run("import", "https://github.com/wer/was/blob/main/seite.lua")
                  assert(not fs.exists("seite.lua"))
                end)
                """);
        h.runAfterDelay(5, () -> be.getComputer().turnOn());
        TestRig.succeedWhenScriptPassed(h, 9871, be);
    }

    /** Nur auf Wunsch mit echtem Internet: CRAZYPC_PASTE=<code> CRAZYPC_TESTS=crazypc:internet_echt; startet das Geladene nicht. */
    static void real(GameTestHelper h) {
        String code = System.getenv("CRAZYPC_PASTE");
        if (code == null || !code.matches("[A-Za-z0-9]{8}")) {
            h.succeed();
            return;
        }
        BlockPos at = new BlockPos(2, 1, 2);
        ComputerBlockEntity be = TestRig.computer(h, at, 9872);
        TestRig.power(h, at);
        TestRig.script(h, 9872, "local code = '" + code + "'\n" + """
                for _, f in ipairs({"a.lua", "b.lua", "c.lua", "nix.lua", "pastebin_" .. code .. ".lua"}) do fs.delete(f) end
                local function inhalt(p) local f = assert(fs.open(p, "r"), p .. " fehlt") local t = f.readAll() f.close() return t end
                check("pastebin get mit Namen", function() shell.run("pastebin", "get", code, "a.lua") assert(#inhalt("a.lua") > 0, "leer") end)
                check("pastebin get ohne Namen", function() shell.run("pastebin get " .. code) assert(inhalt("pastebin_" .. code .. ".lua") == inhalt("a.lua")) end)
                check("import mit Adresse", function() shell.run("import", "https://pastebin.com/" .. code, "b.lua") assert(inhalt("b.lua") == inhalt("a.lua")) end)
                check("wget", function() shell.run("wget", "https://pastebin.com/raw/" .. code, "c.lua") assert(inhalt("c.lua") == inhalt("a.lua")) end)
                check("übersetzbar", function() assert(load(inhalt("a.lua"), "a.lua", "t", {})) end)
                check("falscher Code", function()
                  local g, e = http.get("https://pastebin.com/raw/zzzzzzz0")
                  assert(g == nil, "ging durch") print(e)
                  shell.run("pastebin", "get", "zzzzzzz0", "nix.lua") assert(not fs.exists("nix.lua"), "Fehlerseite gespeichert")
                end)
                """);
        h.runAfterDelay(5, () -> be.getComputer().turnOn());
        TestRig.succeedWhenScriptPassed(h, 9872, be);
    }

    private static void address(GameTestHelper h, String in, String url, String name) {
        WebAccess.Source s = WebAccess.resolve(in);
        h.assertTrue(s.uri().toString().equals(url) && s.name().equals(name), in + " → " + s);
    }
}
