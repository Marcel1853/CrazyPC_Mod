package de.marcel1853.crazypc.gametest;

import com.mojang.authlib.GameProfile;
import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.computer.WebAccess;
import de.marcel1853.crazypc.config.WebConfig;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.web.WebCall;
import de.marcel1853.crazypc.web.WebLink;
import de.marcel1853.crazypc.security.PlayerRef;
import de.marcel1853.crazypc.web.WebRules;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.util.FakePlayer;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.http.WebSocket;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/** Spieltest: eigene Internet-Anfragen ({@code web}) mit nachgemachtem Internet: wer darf, wohin, wie viel. */
final class WebRequestTests {
    private WebRequestTests() {
    }

    /** Antwortet mit dem, was ankam, damit das Programm sieht, was wirklich hinausging. */
    static WebCall.Reply answer(WebCall.Ask a) throws InterruptedException {
        String host = a.uri().getHost(), path = a.uri().getPath(), to = null;
        int code = 200;
        byte[] body = (a.method() + "|" + a.uri() + "|" + a.headers().getOrDefault("Geheim", "-") + "|" + new String(a.body(), StandardCharsets.UTF_8)).getBytes(StandardCharsets.UTF_8);
        switch (path) {
            case "/json" -> body = "{\"stadt\":\"Köln\",\"grad\":7}".getBytes(StandardCharsets.UTF_8);
            case "/fehlt" -> code = 404;
            case "/gross" -> body = new byte[600 * 1024];
            case "/daten" -> body = new byte[]{0, (byte) 200, 10};
            case "/langsam" -> Thread.sleep(20_000);
            case "/heim" -> to = "https://192.168.0.1/";
            case "/offen" -> to = "http://a.beispiel.de/";
            case "/kreis" -> to = "/kreis";
            case "/fremd" -> to = "https://b.beispiel.de/da";
            case "/weiter" -> to = "/da";
            default -> {
            }
        }
        if (to != null) code = a.uri().getQuery() != null ? 307 : 302;
        return new WebCall.Reply(code, to == null ? Map.of("X-Test", List.of("a", "b")) : Map.of("Location", List.of(to)), new ByteArrayInputStream(body));
    }

    /** Gegenstelle einer Dauerverbindung: schickt alles zurück, „ende“ legt auf, „riesig“ schickt zu viel. */
    private static final class Echo implements WebSocket {
        private final Listener to;
        private volatile boolean gone;

        Echo(Listener to) {
            this.to = to;
        }

        @Override
        public CompletableFuture<WebSocket> sendText(CharSequence data, boolean last) {
            String s = data.toString();
            if (s.equals("ende")) to.onClose(this, 1000, "Tschüss");
            else if (s.equals("riesig")) for (int i = 0; i < 70; i++) to.onText(this, "x".repeat(1024), false);
            else {   // in zwei Teilen, wie es im Netz vorkommt
                to.onText(this, "zurück: ", false);
                to.onText(this, s, true);
            }
            return CompletableFuture.completedFuture(this);
        }

        @Override
        public CompletableFuture<WebSocket> sendBinary(ByteBuffer data, boolean last) {
            to.onBinary(this, data, true);
            return CompletableFuture.completedFuture(this);
        }

        @Override
        public CompletableFuture<WebSocket> sendPing(ByteBuffer m) {
            return CompletableFuture.completedFuture(this);
        }

        @Override
        public CompletableFuture<WebSocket> sendPong(ByteBuffer m) {
            return CompletableFuture.completedFuture(this);
        }

        @Override
        public CompletableFuture<WebSocket> sendClose(int code, String why) {
            return CompletableFuture.completedFuture(this);
        }

        @Override
        public void request(long n) {
        }

        @Override
        public String getSubprotocol() {
            return "";
        }

        @Override
        public boolean isOutputClosed() {
            return gone;
        }

        @Override
        public boolean isInputClosed() {
            return gone;
        }

        @Override
        public void abort() {
            gone = true;
        }
    }

    private static boolean refused(String address, String scheme) {
        try {
            WebRules.address(address, scheme);
            return false;
        } catch (LuaError e) {
            return true;
        }
    }

    static ServerPlayer player(GameTestHelper h, String name) {
        return new FakePlayer(h.getLevel(), new GameProfile(UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)), name));
    }

    static void rules(GameTestHelper h) {
        for (String bad : new String[]{"http://beispiel.de", "https://localhost/", "https://127.0.0.1/", "https://2130706433/", "https://0x7f.1/", "https://[::1]/", "https://beispiel.de:8080/",
                "https://ich@beispiel.de/", "https://beispiel.de./", "https://server/", "file:///etc/passwd", "ftp://beispiel.de", "https://", "https://beispiel.de/" + "x".repeat(3_000)}) {
            h.assertTrue(refused(bad, "https"), "nicht gesperrt: " + bad);
        }
        h.assertTrue(!refused("beispiel.de/a b?x=1", "https") && !refused("https://www.beispiel.de:443/", "https") && !refused("wss://beispiel.de", "wss") && refused("ws://beispiel.de", "wss"), "gute Adresse");
        try {
            for (String ip : new String[]{"2002:c0a8:1::1", "2001:0:1::1", "64:ff9b::c0a8:1", "::ffff:192.168.0.1", "198.18.0.1", "192.0.0.8", "224.0.0.1", "255.255.255.255"}) {
                h.assertFalse(WebAccess.isPublic(InetAddress.getByName(ip)), "gilt als öffentlich: " + ip);
            }
            h.assertTrue(WebAccess.isPublic(InetAddress.getByName("2606:4700::1")) && WebAccess.isPublic(InetAddress.getByName("192.0.66.1")), "öffentliche Adresse gesperrt");
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        h.succeed();
    }

    /** Erst darf niemand, dann ein Spieler auf der Liste, am Ende drückt ein fremder Spieler eine Taste. */
    static void requests(GameTestHelper h) {
        WebCall.line = WebRequestTests::answer;
        WebLink.dialer = (uri, headers, l) -> CompletableFuture.completedFuture(new Echo(l));
        BlockPos at = new BlockPos(2, 1, 2);
        ComputerBlockEntity be = TestRig.computer(h, at, 9973);
        TestRig.power(h, at);
        ServerPlayer p = player(h, "Webtester");
        WebConfig.setPlayer(p.getScoreboardName(), false);
        h.assertTrue(WebConfig.enabled() && WebConfig.onlyListed(), "Anfangswerte: nur bestimmte Spieler");
        try {
            java.nio.file.Files.deleteIfExists(TestRig.driveDir(h, 9973).resolve("geholt.txt"));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        TestRig.script(h, 9973, """
                local A = "https://a.beispiel.de"
                check("niemand zuständig", function() local a, e = web.get(A) assert(a == nil and type(e) == "string", "ging durch") end)
                check("nicht auf der Liste", function()
                  redstone.setOutput("top", true)
                  repeat sleep(0.1) local _, e = web.allowed() until e:find("darf hier nicht")
                  assert(web.start(A) == nil)
                end)
                redstone.setOutput("back", true)
                repeat sleep(0.1) until web.allowed()
                check("lesen", function()
                  local a = assert(web.get(A .. "/da"))
                  assert(a.ok and a.code == 200 and a.text == "GET|" .. A .. "/da|-|", a.text)
                  assert(a.headers["x-test"] == "a, b")
                end)
                check("JSON", function() local j = web.get(A .. "/json").json() assert(j.stadt == "Köln" and j.grad == 7) end)
                check("senden", function()
                  local a = assert(web.send(A .. "/da", {name = "Müller"}))
                  assert(a.text:find("^POST|") and a.text:find('{"name":"Müller"}', 1, true), a.text)
                end)
                check("Fehlerseite ist eine Antwort", function() local a = web.get(A .. "/fehlt") assert(a.ok == false and a.code == 404) end)
                check("Daten", function()
                  local a = web.get(A .. "/daten", {binary = true})
                  assert(#a.text == 3 and a.text:byte(2) == 200)
                end)
                check("Weiterleitung", function()
                  local h = {headers = {Geheim = "42"}}
                  assert(web.get(A .. "/weiter", h).text:find("|42|", 1, true), "auf derselben Seite bleiben die Kopffelder")
                  local a = web.get(A .. "/fremd", h)
                  assert(a.address == "https://b.beispiel.de/da" and a.text:find("|-|", 1, true), "Kopffelder an fremde Seite: " .. a.text)
                end)
                local function geht_nicht(name, adresse, o)
                  check(name, function() local a, e = web.get(adresse, o) assert(a == nil and type(e) == "string", "ging durch") end)
                end
                geht_nicht("ins Heimnetz umgeleitet", A .. "/heim")
                geht_nicht("unverschlüsselt umgeleitet", A .. "/offen")
                geht_nicht("Daten an fremde Seite", A .. "/fremd?307", {method = "POST", data = "geheim"})
                geht_nicht("Kreis", A .. "/kreis")
                geht_nicht("zu groß", A .. "/gross")
                geht_nicht("Heimnetz", "https://192.168.178.1/")
                geht_nicht("gesperrte Seite", "https://www.gesperrt.de/")
                geht_nicht("Zeilenumbruch im Kopffeld", A, {headers = {Test = "a\\r\\nHost: b"}})
                geht_nicht("reserviertes Kopffeld", A, {headers = {["Transfer-Encoding"] = "chunked"}})
                geht_nicht("zu viel geschickt", A, {data = ("x"):rep(129 * 1024)})
                check("zu langsam", function()
                  local t = os.clock()
                  local a, e = web.get(A .. "/langsam", {timeout = 1})
                  assert(a == nil and e:find("antwortet nicht"), tostring(e))
                end)
                check("falsche Methode", function() assert(not pcall(web.get, A, {method = "HACK"})) end)
                check("gleichzeitig", function()
                  local ids = {}
                  for i = 1, 4 do ids[i] = assert(web.start(A .. "/da?n=" .. i)) end
                  for i = 1, 4 do
                    local a repeat a = web.answer(ids[i]) if a == false then os.pullEvent() end until a ~= false
                    assert(a.text:find("n=" .. i, 1, true))
                  end
                  local a, e = web.answer(ids[1]) assert(a == nil and e)
                end)
                check("Adresse bauen", function()
                  assert(web.link("a.de", {q = "rot & grün", a = 1}) == "a.de?a=1&q=rot%20%26%20gr%C3%BCn", web.link("a.de", {q = "rot & grün", a = 1}))
                end)
                check("speichern", function() assert(web.save(A .. "/json", "geholt.txt")) assert(fs.exists("geholt.txt")) assert(not web.save(A .. "/fehlt", "nix.txt")) end)
                check("Grenze je Minute", function()
                  local n, e = 0
                  for i = 1, 200 do local a a, e = web.get(A) if not a then break end n = n + 1 end
                  assert(n > 0 and n < 200 and e:find("Zu viele Anfragen"), n .. " " .. tostring(e))
                  assert(web.left() == 0)
                end)
                redstone.setOutput("left", true)   -- Zähler zurück
                repeat sleep(0.1) until web.left() > 0
                local c
                check("Dauerverbindung", function()
                  c = assert(web.connect("wss://a.beispiel.de/chat"))
                  assert(c.isOpen() and c.send("Grüße") and c.receive(100) == "zurück: Grüße")
                  c.send("\\0\\200", true)
                  local t, bin = c.receive(100) assert(bin == true and #t == 2 and t:byte(2) == 200)
                  local t2, e = c.receive(0.2) assert(t2 == nil and e)
                end)
                check("höchstens zwei", function()
                  local d = assert(web.connect("wss://a.beispiel.de/chat"))
                  assert(not web.connect("wss://a.beispiel.de/chat"), "dritte ging durch")
                  d.send("ende") local t, e = d.receive(100) assert(t == nil and e == "Tschüss", tostring(e))
                  assert(not d.isOpen())
                end)
                check("zu große Nachricht", function()
                  local d = assert(web.connect("wss://a.beispiel.de/chat"))
                  d.send("riesig") local t, e = d.receive(100) assert(t == nil and not d.isOpen(), "noch offen")
                end)
                check("Nachrichtenflut", function()
                  local ok = true
                  for i = 1, 100 do ok = c.send("x") if not ok then break end end
                  assert(not ok, "keine Grenze")
                end)
                check("Erlaubnis entzogen", function()
                  local id = web.start(A .. "/da")
                  redstone.setOutput("right", true)
                  repeat sleep(0.1) until not web.allowed()
                  assert(not web.allowed() and not web.get(A) and not web.answer(id) and not c.isOpen(), "Erlaubnis blieb")
                end)
                """);
        WebConfig.block("gesperrt.de", true);
        h.runAfterDelay(5, () -> be.getComputer().turnOn());
        boolean[] did = new boolean[4];
        h.onEachTick(() -> {
            var c = be.getComputer();
            if (c.getOutput(1) > 0 && !did[0]) {
                did[0] = true;
                be.setNetOwner(PlayerRef.of(p));
            }
            if (c.getOutput(2) > 0 && !did[1]) {
                did[1] = true;
                WebConfig.setPlayer(p.getScoreboardName(), true);
            }
            if (c.getOutput(4) > 0 && !did[2]) {
                did[2] = true;
                WebRules.forgetAll();
            }
            if (c.getOutput(5) > 0 && !did[3]) {
                did[3] = true;
                WebConfig.setPlayer(p.getScoreboardName(), false);
                WebConfig.block("gesperrt.de", false);
            }
        });
        TestRig.succeedWhenScriptPassed(h, 9973, be);
    }

    /** Nur auf Wunsch mit echtem Internet: CRAZYPC_NETZ=1 CRAZYPC_TESTS=crazypc:web_echt. */
    static void real(GameTestHelper h) {
        if (System.getenv("CRAZYPC_NETZ") == null) {
            h.succeed();
            return;
        }
        BlockPos at = new BlockPos(2, 1, 2);
        ComputerBlockEntity be = TestRig.computer(h, at, 9974);
        TestRig.power(h, at);
        ServerPlayer p = player(h, "Webtester");
        WebConfig.setPlayer(p.getScoreboardName(), true);
        TestRig.script(h, 9974, """
                check("Seite", function() local a = assert(web.get("https://example.com")) print(a.code, #a.text) assert(a.ok and a.text:find("Example Domain")) end)
                check("Heimnetz über Namen", function() local a, e = web.get("https://localtest.me") assert(a == nil) print(e) end)
                check("Dauerverbindung", function()
                  local c = assert(web.connect("wss://echo.websocket.org"))
                  c.send("Hallo Grüße") local t repeat t = assert(c.receive(10000)) print(t) until t == "Hallo Grüße"
                  c.close() assert(not c.isOpen())
                end)
                """);
        h.runAfterDelay(5, () -> {
            be.getComputer().turnOn();
            be.setNetOwner(PlayerRef.of(p));
        });
        TestRig.succeedWhenScriptPassed(h, 9974, be);
    }
}
