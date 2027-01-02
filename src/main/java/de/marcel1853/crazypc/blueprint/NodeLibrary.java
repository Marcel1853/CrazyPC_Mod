package de.marcel1853.crazypc.blueprint;

import de.marcel1853.crazypc.blueprint.NodeDef.Category;
import de.marcel1853.crazypc.blueprint.NodeDef.ParamKind;
import de.marcel1853.crazypc.blueprint.NodeDef.Pin;
import de.marcel1853.crazypc.blueprint.NodeDef.PinType;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static de.marcel1853.crazypc.blueprint.LuaCompiler.Ctx.str;

/** Alle verfügbaren Bausteine: eingebaute plus eigene aus Lua-Dateien (--@node). */
public final class NodeLibrary {
    private static final String[] SIDES = {"back", "front", "left", "right", "top", "bottom"};
    private static final String[] INSTRUMENTS = {"harp", "bell", "chime", "flute", "guitar", "pling", "bit", "bass", "xylophone"};

    private final Map<String, NodeDef> defs = new LinkedHashMap<>();
    private final Map<String, NodeDef> custom = new LinkedHashMap<>();

    public NodeLibrary() {
        events();
        flow();
        actions();
        UiNodes.add(this);
        data();
        BlockNodes.add(this);
        WebNodes.add(this);
        StationNodes.add(this);
        CreateNodes.add(this);
        OfficeNodes.add(this);
        RailNodes.add(this);
        TrainNodes.add(this);
        RobotNodes.add(this);
        SuitNodes.add(this);
        lua();
    }

    public Collection<NodeDef> all() {
        List<NodeDef> l = new ArrayList<>(defs.values());
        if (!de.marcel1853.crazypc.train.TrainSwitch.on()) l.removeIf(d -> d.id.matches("(ev|ac|da)_train.*"));
        l.addAll(custom.values());
        return l;
    }

    public NodeDef get(String id) {
        NodeDef d = defs.get(id);
        return d != null ? d : custom.get(id);
    }

    /** Baustein oder ein Platzhalter, wenn er (noch) unbekannt ist – z. B. eigene Bausteine vor dem Scan. */
    public NodeDef getOrMissing(String id) {
        NodeDef d = get(id);
        if (d != null) return d;
        NodeDef m = new NodeDef(id, "Unbekannt: " + id.replaceFirst("^custom:", ""), Category.CUSTOM, "Baustein nicht gefunden");
        m.execIn().execOut("then", "");
        m.missing = true;
        return m;
    }

    /** Ersetzt Platzhalter, sobald die eigenen Bausteine geladen sind. */
    public void resolve(Graph g) {
        for (Node n : g.nodes()) if (n.def.missing && get(n.def.id) != null) n.def = get(n.def.id);
    }

    /**
     * Eigene Bausteine aus dem Scan des Computers (eine Zeile je Funktion:
     * modul, funktion, titel, eingänge, ausgänge, beschreibung – durch Tab getrennt).
     */
    public void setCustom(List<String> lines, String skipModule) {
        custom.clear();
        for (String line : lines) {
            String[] p = line.split("\t", -1);
            if (p.length < 6 || p[0].equals(skipModule)) continue;
            String module = p[0], fn = p[1];
            List<String> ins = split(p[3]), outs = split(p[4]);
            NodeDef d = new NodeDef("custom:" + module + "." + fn, p[2], Category.CUSTOM,
                    (p[5].isBlank() ? "" : p[5] + " ") + "(" + module + ".lua)");
            d.execIn();
            for (String in : ins) d.in(in, in, PinType.VALUE, "");
            d.execOut("then", "");
            for (String out : outs) d.out(out, out, PinType.VALUE);
            d.gen((c, n) -> {
                List<String> args = new ArrayList<>();
                for (String in : ins) args.add(c.in(n, in));
                String call = "require(" + str(module) + ")." + fn + "(" + String.join(", ", args) + ")";
                if (outs.isEmpty()) c.line(call);
                else c.line(String.join(", ", outs.stream().map(o -> c.var(n, o)).toList()) + " = " + call);
                c.flow(n, "then");
            });
            custom.put(d.id, d);
        }
    }

    private static List<String> split(String s) {
        List<String> l = new ArrayList<>();
        for (String x : s.split(",")) if (!x.isBlank()) l.add(x.trim());
        return l;
    }

    NodeDef def(String id, String title, Category cat, String desc) {
        NodeDef d = new NodeDef(id, title, cat, desc);
        defs.put(id, d);
        return d;
    }

    /** Parameternamen einer Funktion („a, b“ → [a, b]). */
    static List<String> functionParams(Node n) {
        List<String> l = new ArrayList<>();
        for (String s : n.param("parameter").split(",")) if (!s.isBlank()) l.add(LuaCompiler.Ctx.ident(s));
        return l;
    }

    // ==================================================================

    private void events() {
        def("ev_start", "Beim Start", Category.EVENT, "Läuft einmal, wenn das Programm startet")
                .execOut("then", "").gen((c, n) -> c.flow(n, "then"));
        def("ev_timer", "Alle … Sekunden", Category.EVENT, "Läuft immer wieder nach der eingestellten Zeit")
                .param("sekunden", "Sekunden", ParamKind.NUMBER, "1").execOut("then", "").gen((c, n) -> c.flow(n, "then"));
        def("ev_redstone", "Redstone ändert sich", Category.EVENT, "Ein Redstone-Signal am Computer hat sich geändert")
                .event("redstone").execOut("then", "").gen((c, n) -> c.flow(n, "then"));
        def("ev_key", "Taste gedrückt", Category.EVENT, "Eine Taste wurde im Terminal gedrückt")
                .event("key").execOut("then", "").out("taste", "Taste", PinType.TEXT).out("code", "Code", PinType.NUMBER)
                .gen((c, n) -> {
                    c.line(c.var(n, "code") + " = args[1]");
                    c.line(c.var(n, "taste") + " = keys.getName(args[1]) or \"\"");
                    c.flow(n, "then");
                });
        def("ev_char", "Zeichen getippt", Category.EVENT, "Ein Zeichen wurde im Terminal getippt")
                .event("char").execOut("then", "").out("zeichen", "Zeichen", PinType.TEXT)
                .gen((c, n) -> {
                    c.line(c.var(n, "zeichen") + " = args[1]");
                    c.flow(n, "then");
                });
        def("ev_touch", "Monitor berührt", Category.EVENT, "Jemand hat einen erweiterten Monitor angeklickt")
                .event("monitor_touch").execOut("then", "").out("x", "X", PinType.NUMBER).out("y", "Y", PinType.NUMBER).out("spieler", "Spieler", PinType.TEXT)
                .gen((c, n) -> {
                    c.line(c.var(n, "x") + ", " + c.var(n, "y") + ", " + c.var(n, "spieler") + " = args[2], args[3], args[6]");
                    c.flow(n, "then");
                });
        def("ev_event", "Ereignis", Category.EVENT, "Ein beliebiges Ereignis (z. B. von „Ereignis senden“)")
                .param("name", "Name", ParamKind.NAME, "mein_ereignis").execOut("then", "").out("wert", "Wert", PinType.VALUE)
                .gen((c, n) -> {
                    c.line(c.var(n, "wert") + " = args[1]");
                    c.flow(n, "then");
                });
        def("ev_function", "Funktion", Category.EVENT,
                "Eigene Funktion – in Lua per require nutzbar und in anderen Blueprints als Baustein")
                .param("name", "Name", ParamKind.NAME, "meineFunktion")
                .param("parameter", "Parameter", ParamKind.TEXT, "")
                .param("titel", "Titel", ParamKind.TEXT, "")
                .param("beschreibung", "Beschreibung", ParamKind.TEXT, "")
                .execOut("then", "")
                .dynamicOutputs(n -> functionParams(n).stream().map(p -> new Pin("p_" + p, p, PinType.VALUE, "")).toList())
                .gen((c, n) -> {
                    for (String p : functionParams(n)) c.line(c.var(n, "p_" + p) + " = " + p);
                    c.flow(n, "then");
                });
    }

    private void flow() {
        def("fl_if", "Wenn", Category.FLOW, "Verzweigt je nach Bedingung")
                .execIn().in("bedingung", "Bedingung", PinType.BOOL, "true").execOut("dann", "Dann").execOut("sonst", "Sonst")
                .gen((c, n) -> {
                    c.line("if " + c.in(n, "bedingung") + " then");
                    c.indent(() -> c.flow(n, "dann"));
                    if (c.g.hasLinkFrom(n, "sonst")) {
                        c.line("else");
                        c.indent(() -> c.flow(n, "sonst"));
                    }
                    c.line("end");
                });
        def("fl_repeat", "Wiederholen", Category.FLOW, "Führt „Schleife“ mehrmals aus, danach „Fertig“")
                .execIn().in("anzahl", "Anzahl", PinType.NUMBER, "3")
                .execOut("schleife", "Schleife").out("index", "Index", PinType.NUMBER).execOut("fertig", "Fertig")
                .gen((c, n) -> {
                    c.line("for i = 1, " + c.in(n, "anzahl") + " do");
                    c.indent(() -> {
                        c.line(c.var(n, "index") + " = i");
                        c.flow(n, "schleife");
                    });
                    c.line("end");
                    c.flow(n, "fertig");
                });
        def("fl_while", "Solange", Category.FLOW, "Wiederholt, solange die Bedingung stimmt")
                .execIn().in("bedingung", "Bedingung", PinType.BOOL, "true").execOut("schleife", "Schleife").execOut("fertig", "Fertig")
                .gen((c, n) -> {
                    c.line("while " + c.in(n, "bedingung") + " do");
                    c.indent(() -> {
                        c.flow(n, "schleife");
                        c.line("sleep(0)");
                    });
                    c.line("end");
                    c.flow(n, "fertig");
                });
        def("fl_wait", "Warten", Category.FLOW, "Pausiert für einige Sekunden")
                .execIn().in("sekunden", "Sekunden", PinType.NUMBER, "1").execOut("then", "")
                .gen((c, n) -> {
                    c.line("sleep(" + c.in(n, "sekunden") + ")");
                    c.flow(n, "then");
                });
        def("fl_return", "Rückgabe", Category.FLOW, "Beendet eine Funktion und gibt einen Wert zurück")
                .execIn().in("wert", "Wert", PinType.VALUE, "")
                .gen((c, n) -> {
                    c.markReturn();
                    c.line("do return " + c.in(n, "wert") + " end");
                });
    }

    private void actions() {
        def("ac_print", "Ausgeben", Category.ACTION, "Schreibt eine Zeile ins Terminal")
                .execIn().in("text", "Text", PinType.VALUE, "Hallo Welt").execOut("then", "")
                .gen((c, n) -> {
                    c.line("print(" + c.in(n, "text") + ")");
                    c.flow(n, "then");
                });
        def("ac_rs_set", "Redstone setzen", Category.ACTION, "Schaltet das Redstone-Signal an einer Seite")
                .param("seite", "Seite", ParamKind.CHOICE, "back", SIDES)
                .execIn().in("an", "An", PinType.BOOL, "true").execOut("then", "")
                .gen((c, n) -> {
                    c.line("redstone.setOutput(" + str(n.param("seite")) + ", " + c.in(n, "an") + ")");
                    c.flow(n, "then");
                });
        def("ac_mon_write", "Monitor: Zeile schreiben", Category.ACTION, "Schreibt Text in eine Zeile des angeschlossenen Monitors")
                .execIn().in("text", "Text", PinType.VALUE, "Hallo").in("zeile", "Zeile", PinType.NUMBER, "1").execOut("then", "")
                .gen((c, n) -> {
                    c.line("do local m = peripheral.find(\"monitor\") if m then m.setCursorPos(1, " + c.in(n, "zeile")
                            + ") m.clearLine() m.write(tostring(" + c.in(n, "text") + ")) end end");
                    c.flow(n, "then");
                });
        def("ac_mon_clear", "Monitor: leeren", Category.ACTION, "Löscht den angeschlossenen Monitor")
                .execIn().execOut("then", "")
                .gen((c, n) -> {
                    c.line("do local m = peripheral.find(\"monitor\") if m then m.clear() end end");
                    c.flow(n, "then");
                });
        def("ac_sound", "Ton spielen", Category.ACTION, "Spielt eine Note auf dem angeschlossenen Lautsprecher (0–24)")
                .param("instrument", "Instrument", ParamKind.CHOICE, "harp", INSTRUMENTS)
                .execIn().in("ton", "Tonhöhe", PinType.NUMBER, "12").execOut("then", "")
                .gen((c, n) -> {
                    c.line("do local s = peripheral.find(\"speaker\") if s then s.playNote(" + str(n.param("instrument"))
                            + ", 1, " + c.in(n, "ton") + ") end end");
                    c.flow(n, "then");
                });
        def("ac_setvar", "Variable setzen", Category.ACTION, "Merkt sich einen Wert unter einem Namen")
                .param("name", "Name", ParamKind.NAME, "zaehler")
                .execIn().in("wert", "Wert", PinType.VALUE, "0").execOut("then", "")
                .gen((c, n) -> {
                    c.line("vars[" + str(n.param("name")) + "] = " + c.in(n, "wert"));
                    c.flow(n, "then");
                });
        def("ac_send", "Ereignis senden", Category.ACTION, "Löst ein eigenes Ereignis aus (für „Ereignis“-Bausteine)")
                .param("name", "Name", ParamKind.NAME, "mein_ereignis")
                .execIn().in("wert", "Wert", PinType.VALUE, "").execOut("then", "")
                .gen((c, n) -> {
                    c.line("os.queueEvent(" + str(n.param("name")) + ", " + c.in(n, "wert") + ")");
                    c.flow(n, "then");
                });
    }

    private void data() {
        def("da_number", "Zahl", Category.DATA, "Eine feste Zahl").param("wert", "Wert", ParamKind.NUMBER, "1")
                .out("wert", "", PinType.NUMBER).expr((c, n, o) -> c.num(n.param("wert")));
        def("da_text", "Text", Category.DATA, "Ein fester Text").param("wert", "Wert", ParamKind.TEXT, "Hallo")
                .out("wert", "", PinType.TEXT).expr((c, n, o) -> str(n.param("wert")));
        def("da_bool", "Wahr / Falsch", Category.DATA, "Ein Wahrheitswert").param("wert", "Wert", ParamKind.CHOICE, "true", "true", "false")
                .out("wert", "", PinType.BOOL).expr((c, n, o) -> n.param("wert").equals("true") ? "true" : "false");
        def("da_math", "Rechnen", Category.DATA, "Rechnet mit zwei Zahlen")
                .param("op", "Rechenart", ParamKind.CHOICE, "+", "+", "-", "*", "/", "%", "^")
                .in("a", "A", PinType.NUMBER, "0").in("b", "B", PinType.NUMBER, "0").out("ergebnis", "Ergebnis", PinType.NUMBER)
                .expr((c, n, o) -> "((" + c.in(n, "a") + ") " + n.param("op") + " (" + c.in(n, "b") + "))");   // Klammern: -2 ^ 2 wäre sonst -4
        def("da_compare", "Vergleichen", Category.DATA, "Vergleicht zwei Werte")
                .param("op", "Vergleich", ParamKind.CHOICE, "==", "==", "~=", "<", ">", "<=", ">=")
                .in("a", "A", PinType.VALUE, "0").in("b", "B", PinType.VALUE, "0").out("ergebnis", "Ergebnis", PinType.BOOL)
                .expr((c, n, o) -> "(" + c.in(n, "a") + " " + n.param("op") + " " + c.in(n, "b") + ")");
        def("da_logic", "Und / Oder", Category.DATA, "Verknüpft zwei Bedingungen")
                .param("op", "Verknüpfung", ParamKind.CHOICE, "and", "and", "or")
                .in("a", "A", PinType.BOOL, "true").in("b", "B", PinType.BOOL, "true").out("ergebnis", "Ergebnis", PinType.BOOL)
                .expr((c, n, o) -> "(" + c.in(n, "a") + " " + n.param("op") + " " + c.in(n, "b") + ")");
        def("da_not", "Nicht", Category.DATA, "Kehrt eine Bedingung um")
                .in("a", "Wert", PinType.BOOL, "true").out("ergebnis", "Ergebnis", PinType.BOOL)
                .expr((c, n, o) -> "(not " + c.in(n, "a") + ")");
        def("da_concat", "Text verbinden", Category.DATA, "Hängt zwei Texte aneinander")
                .in("a", "A", PinType.VALUE, "").in("b", "B", PinType.VALUE, "").out("ergebnis", "Ergebnis", PinType.TEXT)
                .expr((c, n, o) -> "(tostring(" + c.in(n, "a") + ") .. tostring(" + c.in(n, "b") + "))");
        def("da_getvar", "Variable lesen", Category.DATA, "Liest einen gemerkten Wert")
                .param("name", "Name", ParamKind.NAME, "zaehler").out("wert", "Wert", PinType.VALUE)
                .expr((c, n, o) -> "vars[" + str(n.param("name")) + "]");
        def("da_rs_get", "Redstone lesen", Category.DATA, "Ist an der Seite ein Redstone-Signal?")
                .param("seite", "Seite", ParamKind.CHOICE, "back", SIDES).out("an", "An", PinType.BOOL)
                .expr((c, n, o) -> "redstone.getInput(" + str(n.param("seite")) + ")");
        def("da_random", "Zufallszahl", Category.DATA, "Ganze Zufallszahl zwischen Min und Max")
                .in("min", "Min", PinType.NUMBER, "1").in("max", "Max", PinType.NUMBER, "6").out("zahl", "Zahl", PinType.NUMBER)
                .expr((c, n, o) -> "math.random(" + c.in(n, "min") + ", " + c.in(n, "max") + ")");
        def("da_time", "Uhrzeit", Category.DATA, "Minecraft-Uhrzeit (0–24)").out("zeit", "Zeit", PinType.NUMBER)
                .expr((c, n, o) -> "os.time()");
        def("da_date", "Echtes Datum", Category.DATA, "Echtes Datum und Uhrzeit als Text: %d Tag, %m Monat, %Y Jahr, %H Stunde, %M Minute, %S Sekunde")
                .param("format", "Format", ParamKind.TEXT, "%d.%m.%Y %H:%M").out("text", "Text", PinType.TEXT)
                .expr((c, n, o) -> "os.date(" + str(n.param("format")) + ")");
        def("da_temp", "Temperatur", Category.DATA, "Temperatur des Computers in °C").out("grad", "°C", PinType.NUMBER)
                .expr((c, n, o) -> "hw.getTemperature()");
    }

    private void lua() {
        def("lua_code", "Lua-Code", Category.LUA, "Eigener Lua-Code; a und b sind die Eingänge, setze „ergebnis“ für den Ausgang")
                .param("code", "Code", ParamKind.CODE, "ergebnis = a")
                .execIn().in("a", "a", PinType.VALUE, "").in("b", "b", PinType.VALUE, "")
                .execOut("then", "").out("ergebnis", "ergebnis", PinType.VALUE)
                .gen((c, n) -> {
                    c.line("do");
                    c.indent(() -> {
                        c.line("local a, b = " + c.in(n, "a") + ", " + c.in(n, "b"));
                        c.line("local ergebnis");
                        for (String l : n.param("code").split("\n")) c.line(l);
                        c.line(c.var(n, "ergebnis") + " = ergebnis");
                    });
                    c.line("end");
                    c.flow(n, "then");
                });
        def("lua_call", "Lua-Funktion aufrufen", Category.LUA, "Ruft modul.funktion(a, b, c) aus einer Lua-Datei auf (require)")
                .param("modul", "Modul", ParamKind.NAME, "meinmodul").param("funktion", "Funktion", ParamKind.NAME, "start")
                .execIn().in("a", "a", PinType.VALUE, "").in("b", "b", PinType.VALUE, "").in("c", "c", PinType.VALUE, "")
                .execOut("then", "").out("ergebnis", "Ergebnis", PinType.VALUE)
                .gen((c, n) -> {
                    c.line(c.var(n, "ergebnis") + " = require(" + str(n.param("modul")) + ")[" + str(n.param("funktion")) + "]("
                            + c.in(n, "a") + ", " + c.in(n, "b") + ", " + c.in(n, "c") + ")");
                    c.flow(n, "then");
                });
    }
}
