import de.marcel1853.crazypc.blueprint.Graph;
import de.marcel1853.crazypc.blueprint.LuaCompiler;
import de.marcel1853.crazypc.blueprint.Node;
import de.marcel1853.crazypc.blueprint.NodeLibrary;

import java.nio.file.Files;
import java.nio.file.Path;

/** Baut den Blueprint für den Leistungstest und übersetzt ihn wie der Blueprint-Editor. Aufruf: java -cp … Blaupause.java ORDNER */
public class Blaupause {
    private static final Graph G = new Graph();
    private static final NodeLibrary LIB = new NodeLibrary();

    private static Node n(String art, String... werte) {
        Node n = G.add(LIB.get(art), G.nodes().size() % 6 * 180, G.nodes().size() / 6 * 120);
        for (int i = 0; i < werte.length; i += 2) n.values.put(werte[i], werte[i + 1]);
        return n;
    }

    private static void v(Node a, String aus, Node b, String ein) {
        if (!G.connect(a, aus, b, ein)) throw new IllegalStateException(a.def.id + "." + aus + " passt nicht zu " + b.def.id + "." + ein);
    }

    public static void main(String[] args) throws Exception {
        Node start = n("ev_start"), null1 = n("ac_setvar", "name", "zaehler"), null2 = n("ac_setvar", "name", "summe");
        v(start, "then", null1, "in"); v(null1, "then", null2, "in");
        // Alle 0,1 Sekunden: zählen, 200-mal rechnen, Ergebnis auf den Monitor, Redstone im Takt
        Node takt = n("ev_timer", "sekunden", "0.1"), liesZ = n("da_getvar", "name", "zaehler"), plus = n("da_math", "op", "+"), setzZ = n("ac_setvar", "name", "zaehler");
        plus.values.put("in.b", "1");
        v(takt, "then", setzZ, "in"); v(liesZ, "wert", plus, "a"); v(plus, "ergebnis", setzZ, "wert");
        Node oft = n("fl_repeat"), liesS = n("da_getvar", "name", "summe"), mal = n("da_math", "op", "*"), dazu = n("da_math", "op", "+"), rest = n("da_math", "op", "%"), setzS = n("ac_setvar", "name", "summe");
        oft.values.put("in.anzahl", "200"); mal.values.put("in.b", "31"); rest.values.put("in.b", "1000003");
        v(setzZ, "then", oft, "in"); v(oft, "schleife", setzS, "in");
        v(liesS, "wert", mal, "a"); v(mal, "ergebnis", dazu, "a"); v(oft, "index", dazu, "b"); v(dazu, "ergebnis", rest, "a"); v(rest, "ergebnis", setzS, "wert");
        Node text = n("da_concat"), liesS2 = n("da_getvar", "name", "summe"), zeile = n("da_math", "op", "%"), zeile1 = n("da_math", "op", "+"), liesZ2 = n("da_getvar", "name", "zaehler"), schreib = n("ac_mon_write");
        text.values.put("in.a", "Blueprint "); zeile.values.put("in.b", "8"); zeile1.values.put("in.b", "1");
        v(oft, "fertig", schreib, "in"); v(liesS2, "wert", text, "b"); v(text, "ergebnis", schreib, "text");
        v(liesZ2, "wert", zeile, "a"); v(zeile, "ergebnis", zeile1, "a"); v(zeile1, "ergebnis", schreib, "zeile");
        Node liesZ3 = n("da_getvar", "name", "zaehler"), halb = n("da_math", "op", "%"), klein = n("da_compare", "op", "<"), rot = n("ac_rs_set", "seite", "left");
        halb.values.put("in.b", "10"); klein.values.put("in.b", "5");
        v(liesZ3, "wert", halb, "a"); v(halb, "ergebnis", klein, "a"); v(klein, "ergebnis", rot, "an"); v(schreib, "then", rot, "in");
        // Jede Sekunde: Uhrzeit ins Terminal
        Node uhr = n("ev_timer", "sekunden", "1"), datum = n("da_date", "format", "%H:%M:%S"), sag = n("ac_print");
        v(uhr, "then", sag, "in"); v(datum, "text", sag, "text");
        LuaCompiler.Result r = LuaCompiler.compile(Graph.load(G.save(), LIB), "plan");
        System.out.println("Warnungen: " + r);
        Files.writeString(Path.of(args[0], "plan.bp"), G.save());
        Files.writeString(Path.of(args[0], "plan.lua"), r.lua());
    }
}
