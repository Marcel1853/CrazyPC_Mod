package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.blueprint.Graph;
import de.marcel1853.crazypc.blueprint.LuaCompiler;
import de.marcel1853.crazypc.blueprint.Node;
import de.marcel1853.crazypc.blueprint.NodeDef;
import de.marcel1853.crazypc.blueprint.NodeLibrary;

import java.util.ArrayList;
import java.util.List;

/**
 * Probiert Blueprint-Bausteine einzeln aus: Jeder läuft in einem eigenen kleinen Blueprint, seine Ausgänge landen in der Tabelle o.
 * Wahlfelder, für die nichts angegeben ist, laufen mit jeder Möglichkeit einmal; welche gerade dran ist, steht in w.
 */
final class NodeRig {
    private static final NodeLibrary LIB = new NodeLibrary();
    /** Am Anfang jedes Testprogramms, hinter den Hilfen von TestRig. */
    static final String START = """
            local function g(type) return (peripheral.find(type)) end
            local function gleich(a, b) if a ~= b then error(tostring(a) .. " statt " .. tostring(b), 2) end end
            local function lauf(name, werte, code, pruefe, ...)
              local fire = table.pack(...)
              print(name)
              check(name, function()
                _G.o, _G.w = {}, werte
                for type in code:gmatch('peripheral%.find%("([%w_]+)"%)') do
                  assert(g(type) or type == "item_pipe" and w.von == "left" or w.von == "right", type .. " ist nicht angeschlossen")
                end
                code = code:gsub("4711", tostring(nummer or 4711))
                local f = assert(load(code, name))
                if fire.n > 0 then os.queueEvent(table.unpack(fire, 1, fire.n)) end
                local ok, e = pcall(f)
                if not ok and e ~= "ende" then error(e, 0) end
                pruefe()
              end)
            end
            """;

    private NodeRig() {
    }

    /**
     * Ein Fall je Zeile, Teile durch ¦ getrennt: Baustein ¦ werte=…; … ¦ Prüfung in Lua ¦ Ereignis, das ihn auslöst.
     */
    static String cases(String table) {
        StringBuilder out = new StringBuilder();
        for (String row : table.split("\n")) {
            if (row.isBlank()) continue;
            String[] p = row.split("¦", -1);
            NodeDef def = LIB.get(p[0].trim());
            if (def == null) throw new IllegalArgumentException("Baustein gibt es nicht: " + p[0]);
            List<String[]> values = new ArrayList<>();
            if (p.length > 1) for (String v : p[1].split(";")) if (!v.isBlank()) values.add(new String[]{v.substring(0, v.indexOf('=')).trim(), v.substring(v.indexOf('=') + 1).trim()});
            variants(out, def, values, 0, p.length > 2 ? p[2].trim() : "", p.length > 3 ? p[3].trim() : "");
        }
        return out.toString();
    }

    private static void variants(StringBuilder out, NodeDef def, List<String[]> values, int from, String check, String fire) {
        for (int i = from; i < def.params().size(); i++) {
            NodeDef.Param p = def.params().get(i);
            if (p.kind() != NodeDef.ParamKind.CHOICE || values.stream().anyMatch(v -> v[0].equals(p.key()))) continue;
            for (String option : p.options()) {
                List<String[]> more = new ArrayList<>(values);
                more.add(new String[]{p.key(), option});
                variants(out, def, more, i + 1, check, fire);
            }
            return;
        }
        StringBuilder name = new StringBuilder(def.id), w = new StringBuilder();
        for (String[] v : values) {
            name.append(' ').append(v[0]).append('=').append(v[1]);
            w.append("[\"").append(v[0]).append("\"] = ").append(LuaCompiler.Ctx.str(v[1])).append(", ");
        }
        out.append("lauf(").append(LuaCompiler.Ctx.str(name.toString())).append(", {").append(w).append("}, [==[").append(program(def, values)).append("]==], function() ")
                .append(check).append(" end").append(fire.isEmpty() ? "" : ", " + fire).append(")\n");
    }

    private static String program(NodeDef def, List<String[]> values) {
        Graph g = new Graph();
        Node n = node(g, def.id);
        for (String[] v : values) {
            if (def.input(n, v[0]) != null) n.values.put("in." + v[0], v[1]);
            else if (def.params().stream().anyMatch(p -> p.key().equals(v[0]))) n.values.put(v[0], v[1]);
            else throw new IllegalArgumentException(def.id + " hat kein Feld " + v[0]);
        }
        if (def.isPure()) {
            outputs(g, n, node(g, "ev_start"), "then", n);
        } else {
            if (!def.isEvent()) link(g, node(g, "ev_start"), "then", n, "in");
            for (NodeDef.Pin p : def.outputs(n)) {
                if (!p.type().isExec()) continue;
                Node count = code(g, "o._" + p.key() + " = (o._" + p.key() + " or 0) + 1");
                link(g, n, p.key(), count, "in");
                Node last = outputs(g, n, count, "then", n);
                if (def.isEvent()) link(g, last, "then", code(g, "error('ende', 0)"), "in");
            }
        }
        return lua(g);
    }

    /** Hängt für jeden Werteausgang einen Baustein an, der ihn in o ablegt. */
    private static Node outputs(Graph g, Node of, Node after, String pin, Node n) {
        for (NodeDef.Pin p : of.def.outputs(n)) {
            if (p.type().isExec()) continue;
            Node keep = code(g, "o." + p.key() + " = a");
            link(g, of, p.key(), keep, "a");
            link(g, after, pin, keep, "in");
            after = keep;
            pin = "then";
        }
        return after;
    }

    static String lua(Graph g) {
        LuaCompiler.Result r = LuaCompiler.compile(Graph.load(g.save(), LIB), "probe");
        if (!r.warnings().isEmpty()) throw new IllegalStateException("Warnungen: " + r.warnings() + "\n" + r.lua());
        return r.lua();
    }

    static Node node(Graph g, String id, String... values) {
        Node n = g.add(LIB.get(id), 0, 0);
        for (int i = 0; i < values.length; i += 2) n.values.put(values[i], values[i + 1]);
        return n;
    }

    static Node code(Graph g, String code) {
        return node(g, "lua_code", "code", code);
    }

    static void link(Graph g, Node a, String out, Node b, String in) {
        if (!g.connect(a, out, b, in)) throw new IllegalStateException(a.def.id + "." + out + " passt nicht an " + b.def.id + "." + in);
    }

    /** Bausteine, die in keiner Zeile vorkommen. */
    static List<String> missing(String all) {
        return LIB.all().stream().map(d -> d.id).filter(id -> !all.contains(id + " ") && !all.contains("\"" + id + "\"")).toList();
    }
}
