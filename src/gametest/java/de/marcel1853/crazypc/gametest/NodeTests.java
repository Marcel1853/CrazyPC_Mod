package de.marcel1853.crazypc.gametest;

import static de.marcel1853.crazypc.gametest.NodeRig.code;
import static de.marcel1853.crazypc.gametest.NodeRig.link;
import static de.marcel1853.crazypc.gametest.NodeRig.node;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.blueprint.Graph;
import de.marcel1853.crazypc.blueprint.Node;
import de.marcel1853.crazypc.computer.PartKind;
import de.marcel1853.crazypc.core.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;

import java.util.List;

/** Jeder Blueprint-Baustein einmal wirklich ausgeführt: Grundbausteine, Werte, Musik, Funk, Internet und Oberfläche. Geräte: {@link NodeDeviceTests}. */
final class NodeTests {
    private NodeTests() {
    }

    private static final BlockPos PC = new BlockPos(3, 1, 3);

    static final String BASIC = """
            ev_start ¦¦ gleich(o._then, 1)
            ev_timer ¦ sekunden=0.2 ¦ gleich(o._then, 1)
            ev_redstone ¦¦ gleich(o._then, 1) ¦ "redstone"
            ev_key ¦¦ gleich(o.taste, "a") gleich(o.code, keys.a) ¦ "key", keys.a
            ev_touch ¦¦ gleich(o.x, 4) gleich(o.y, 2) gleich(o.spieler, "Alex") ¦ "monitor_touch", "top", 4, 2, 21, 15, "Alex", 0
            ev_char ¦¦ gleich(o.zeichen, "ä") ¦ "char", "ä"
            ev_event ¦ name=klingel ¦ gleich(o.wert, 5) ¦ "klingel", 5
            fl_if ¦ bedingung=true ¦ gleich(o._dann, 1) gleich(o._sonst, nil)
            fl_if ¦ bedingung=false ¦ gleich(o._dann, nil) gleich(o._sonst, 1)
            fl_repeat ¦ anzahl=4 ¦ gleich(o._schleife, 4) gleich(o._fertig, 1) gleich(o.index, 4)
            fl_while ¦ bedingung=false ¦ gleich(o._schleife, nil) gleich(o._fertig, 1)
            fl_wait ¦ sekunden=0.2 ¦ gleich(o._then, 1)
            ac_print ¦ text=Grüße ¦ gleich(o._then, 1)
            ac_rs_set ¦ an=true ¦ gleich(redstone.getOutput(w.seite), true)
            ac_rs_set ¦ an=false ¦ gleich(redstone.getOutput(w.seite), false)
            ac_mon_write ¦ text=Hallo;zeile=2 ¦ assert(g("monitor").getLine(2):find("^Hallo"), g("monitor").getLine(2))
            ac_mon_clear ¦¦ assert(not g("monitor").getLine(2):find("Hallo"), "nicht leer")
            ac_sound ¦ ton=12 ¦ gleich(o._then, 1)
            ac_send ¦ name=klingel;wert=7 ¦ gleich(select(2, os.pullEvent("klingel")), 7)
            da_number ¦ wert=2,5 ¦ gleich(o.wert, 2.5)
            da_text ¦ wert=a "b" \\ c ¦ gleich(o.wert, 'a "b" \\\\ c')
            da_bool ¦¦ gleich(o.wert, w.wert == "true")
            da_math ¦ a=-7;b=2 ¦ gleich(o.ergebnis, ({["+"] = -5, ["-"] = -9, ["*"] = -14, ["/"] = -3.5, ["%"] = 1, ["^"] = 49})[w.op])
            da_math ¦ a=2;b=-1 ¦ gleich(o.ergebnis, ({["+"] = 1, ["-"] = 3, ["*"] = -2, ["/"] = -2, ["%"] = 0, ["^"] = 0.5})[w.op])
            da_compare ¦ a=1;b=2 ¦ gleich(o.ergebnis, ({["=="] = false, ["~="] = true, ["<"] = true, [">"] = false, ["<="] = true, [">="] = false})[w.op])
            da_logic ¦ a=true;b=false ¦ gleich(o.ergebnis, w.op == "or")
            da_not ¦ a=false ¦ gleich(o.ergebnis, true)
            da_concat ¦ a=1;b=x ¦ gleich(o.ergebnis, "1x")
            da_rs_get ¦¦ gleich(type(o.an), "boolean")
            da_random ¦ min=3;max=5 ¦ assert(o.zahl >= 3 and o.zahl <= 5 and o.zahl % 1 == 0, o.zahl)
            da_time ¦¦ assert(o.zeit >= 0 and o.zeit < 24, o.zeit)
            da_date ¦¦ assert(o.text:find("^%d%d%.%d%d%.%d%d%d%d %d%d:%d%d$"), o.text)
            da_temp ¦¦ gleich(o.grad > -50 and o.grad < 200, true)
            da_net_energy ¦¦ gleich(type(o.verbrauch), "number")
            lua_code ¦ code=ergebnis = a * b;a=3;b=4 ¦ gleich(o.ergebnis, 12)
            lua_call ¦ modul=plus;funktion=drei;a=1;b=2;c=3 ¦ gleich(o.ergebnis, 6)
            mu_play ¦ datei=/gibtsnicht.mp3 ¦ gleich(o._then, 1) assert(not o.ok, "spielt nichts")
            mu_play ¦ datei=/ton.mp3 ¦ gleich(o._then, 1)
            mu_control ¦¦ gleich(o._then, 1)
            mu_tone ¦ wert=30 ¦ sleep(0.1) gleich(music["get" .. ({["Lautstärke"] = "Volume", Bass = "Bass", ["Höhen"] = "Treble"})[w.was]](), 30)
            mu_send ¦ an=true;frequenz=7 ¦ gleich(o._then, 1)
            mu_send ¦ an=false;frequenz=7 ¦ gleich(o._then, 1)
            da_music ¦¦ assert(w.was ~= "Läuft" or o.wert == false, tostring(o.wert))
            ev_music_end ¦¦ gleich(o.datei, "/lied.mp3") ¦ "music_end", "/lied.mp3"
            ac_radio_open ¦ schluessel= ¦ gleich(o._then, 1)
            ac_radio_open ¦ schluessel=geheim ¦ gleich(o._then, 1)
            ac_radio_send ¦ an=0;wert=Hallo ¦ gleich(o._then, 1)
            ac_radio_send ¦ an=5;wert=Hallo ¦ gleich(o._then, 1)
            ev_radio ¦¦ gleich(o.von, 5) gleich(o.wert, "Hallo") ¦ "enet_message", 5, "Hallo"
            """;

    /** Ohne echtes Internet und ohne GPS-Station: Hier antwortet das Testprogramm selbst. */
    static final String FAKED = """
            da_web_text ¦ adresse=a/b/c.txt ¦ gleich(o.text, "von a/b/c.txt")
            da_web_text ¦ adresse=weg ¦ gleich(o.text, "")
            ac_web_save ¦ adresse=a/b/c.lua;datei=neu.lua ¦ local f = fs.open("neu.lua", "r") gleich(f.readAll(), "von a/b/c.lua") f.close()
            ac_web_save ¦ adresse=weg;datei=nichts.lua ¦ gleich(fs.exists("nichts.lua"), false) gleich(o._then, 1)
            da_web_ask ¦ adresse=https://x.de ¦ gleich(o.text, "Seite https://x.de")
            da_web_ask ¦ adresse=weg ¦ gleich(o.text, "")
            ac_web_send ¦ adresse=https://x.de;daten=42 ¦ gleich(gesendet, "https://x.de 42") gleich(o._then, 1)
            ac_web_send ¦ adresse=weg;daten=42 ¦ gleich(o._then, 1)
            da_gps ¦¦ gleich(o.empfang, true) gleich(o.x, 10) gleich(o.y, 20) gleich(o.z, 30) gleich(o.genau, 2)
            """;

    private static ComputerBlockEntity computer(GameTestHelper h, int drive) {
        ComputerBlockEntity be = TestRig.computer(h, PC, drive);
        be.getParts().setItem(ComputerBlockEntity.SLOT_CPU, TestRig.part(PartKind.CREATIVE_CPU));
        be.getParts().setItem(ComputerBlockEntity.SLOT_RAM1, TestRig.part(PartKind.CREATIVE_RAM));
        be.getParts().setItem(ComputerBlockEntity.SLOT_GPU, TestRig.part(PartKind.GPU_3));
        be.getParts().setItem(7, TestRig.part(PartKind.SOUND_CARD_3));
        TestRig.power(h, PC);
        return be;
    }

    static void grund(GameTestHelper h) {
        ComputerBlockEntity be = computer(h, 9985);
        h.setBlock(PC.above(), ModBlocks.ADVANCED_MONITOR.get());
        h.setBlock(PC.west(), ModBlocks.SPEAKER.get());
        h.setBlock(PC.east().below(), ModBlocks.CREATIVE_ENERGY.get());
        h.setBlock(PC.east(), ModBlocks.RADIO_MODEM.get());
        TestRig.writeFile(h, 9985, "plus.lua", "return {drei = function(a, b, c) return a + b + c end}");
        TestRig.writeFile(h, 9985, "ton.mp3", "kein Ton");
        TestRig.script(h, 9985, NodeRig.START + NodeRig.cases(BASIC) + """
                local gps0, http0, web0 = gps.locate, http.get, web.get
                local send0 = web.send
                gps.locate = function() return 10, 20, 30, 2 end
                http.get = function(a) if a == "weg" then return nil, "weg" end return {readAll = function() return "von " .. a end} end
                web.get = function(a) if a == "weg" then return nil, "weg" end return {text = "Seite " .. a} end
                web.send = function(a, d) if a == "weg" then return nil, "weg" end gesendet = a .. " " .. tostring(d) return {text = ""} end
                """ + NodeRig.cases(FAKED) + "gps.locate, http.get, web.get, web.send = gps0, http0, web0, send0\n"
                + "check('Zusammenspiel', function() _G.o = {} local m = (function() return load([==[" + together() + "]==], 'zusammen')() end)() "
                + "gleich(o.summe, 10) gleich(o.runden, 3) gleich(m.plus(2, 3), 5) end)\n");
        CrazyGameTests.bootLater(h, be);
        TestRig.succeedWhenScriptPassed(h, 9985, be);
    }

    /** Variablen, Solange-Schleife und eigene Funktion mit Rückgabe in einem Plan. */
    private static String together() {
        Graph g = new Graph();
        Node start = node(g, "ev_start"), zero = node(g, "ac_setvar", "name", "n", "in.wert", "0"), loop = node(g, "fl_while"), less = node(g, "da_compare", "op", "<", "in.b", "3");
        Node read = node(g, "da_getvar", "name", "n"), plus = node(g, "da_math", "in.b", "1"), set = node(g, "ac_setvar", "name", "n"), done = code(g, "o.runden = a o.summe = 10");
        link(g, start, "then", zero, "in");
        link(g, zero, "then", loop, "in");
        link(g, read, "wert", less, "a");
        link(g, less, "ergebnis", loop, "bedingung");
        link(g, read, "wert", plus, "a");
        link(g, plus, "ergebnis", set, "wert");
        link(g, loop, "schleife", set, "in");
        link(g, read, "wert", done, "a");
        link(g, loop, "fertig", done, "in");
        Node f = node(g, "ev_function", "name", "plus", "parameter", "a, b"), sum = node(g, "da_math"), back = node(g, "fl_return");
        link(g, f, "then", back, "in");
        link(g, f, "p_a", sum, "a");
        link(g, f, "p_b", sum, "b");
        link(g, sum, "ergebnis", back, "wert");
        return NodeRig.lua(g);
    }

    /** Oberfläche auf dem eigenen Bildschirm und auf einem Monitor: alles anlegen, per Baustein ändern, lesen und wieder beenden. */
    static void oberflaeche(GameTestHelper h) {
        ComputerBlockEntity be = computer(h, 9986);
        h.setBlock(PC.above(), ModBlocks.ADVANCED_MONITOR.get());
        String run = """
                check("NAME", function()
                  _G.o = {}
                  os.queueEvent("char", "j") os.queueEvent("char", "a")
                  assert(load([==[CODE]==], "NAME"))()
                  gleich(o.label, "Neu") gleich(o.regler, 70) gleich(o.schieber, 30) gleich(o.schalter, true) gleich(o.balken, 40) gleich(o.versteckt, 1)
                  gleich(o.feld, "Text")
                end)
                """;
        TestRig.script(h, 9986, NodeRig.START + run.replace("NAME", "Bildschirm").replace("CODE", surface("")) + run.replace("NAME", "Monitor").replace("CODE", surface("top")));
        CrazyGameTests.bootLater(h, be);
        TestRig.succeedWhenScriptPassed(h, 9986, be);
    }

    private static String surface(String monitor) {
        Graph g = new Graph();
        node(g, "ui_screen", "monitor", monitor, "schrift", "0.5");
        node(g, "ui_window", "name", "f");
        for (String id : List.of("ui_label", "ui_button", "ui_knob", "ui_slider", "ui_switch", "ui_progress", "ui_list", "ui_input")) node(g, id, "name", id, "fenster", id.equals("ui_button") ? "f" : "");
        Node at = node(g, "ev_timer", "sekunden", "0.2");
        for (String[] s : new String[][]{{"ui_text", "ui_label", "in.text", "Neu"}, {"ui_text", "ui_input", "in.text", "Text"}, {"ui_value", "ui_knob", "in.wert", "70"}, {"ui_value", "ui_slider", "in.wert", "30"},
                {"ui_value", "ui_switch", "in.wert", "true"}, {"ui_value", "ui_progress", "in.wert", "40"}, {"ui_items", "ui_list", "in.eintraege", "Rot, Blau"}, {"ui_show", "ui_button", "in.an", "false"}}) {
            Node n = node(g, s[0], "name", s[1], s[2], s[3]);
            link(g, at, "then", n, "in");
            at = n;
        }
        for (String[] s : new String[][]{{"label", "ui_label", "Text"}, {"feld", "ui_input", "Text"}, {"regler", "ui_knob", "Wert"}, {"schieber", "ui_slider", "Wert"}, {"schalter", "ui_switch", "Wert"}, {"balken", "ui_progress", "Wert"}}) {
            Node read = node(g, "ui_get", "name", s[1], "was", s[2]), keep = code(g, "o." + s[0] + " = a");
            link(g, read, "wert", keep, "a");
            link(g, at, "then", keep, "in");
            at = keep;
        }
        Node hidden = code(g, "o.versteckt = W.ui_button.hidden and 1 or 0 gleich = gleich"), quit = node(g, "ui_quit");
        link(g, at, "then", hidden, "in");
        link(g, hidden, "then", quit, "in");
        return NodeRig.lua(g);
    }

    /** Kommt ein neuer Baustein dazu, muss er auch hier ausprobiert werden. */
    static void alle(GameTestHelper h) {
        List<String> missing = NodeRig.missing(BASIC + FAKED + NodeDeviceTests.ALL + NodeRobotTests.ALL + NodeCreateTests.ALL
                + "\"ac_setvar\" \"da_getvar\" \"ev_function\" \"fl_return\" \"ui_screen\" \"ui_window\" \"ui_label\" \"ui_button\" \"ui_knob\" \"ui_slider\" \"ui_switch\" \"ui_progress\" \"ui_list\" \"ui_input\" "
                + "\"ui_text\" \"ui_value\" \"ui_items\" \"ui_show\" \"ui_get\" \"ui_quit\"");
        if (!missing.isEmpty()) throw new net.minecraft.gametest.framework.GameTestAssertException("nicht ausprobiert: " + missing);
        h.succeed();
    }
}
