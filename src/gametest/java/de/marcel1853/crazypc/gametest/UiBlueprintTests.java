package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.blueprint.Graph;
import de.marcel1853.crazypc.blueprint.LuaCompiler;
import de.marcel1853.crazypc.blueprint.Node;
import de.marcel1853.crazypc.blueprint.NodeDef;
import de.marcel1853.crazypc.blueprint.NodeLibrary;
import de.marcel1853.crazypc.computer.PartKind;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;

/** Blueprint-Bausteine für Oberflächen: Plan bauen, übersetzen, auf dem Computer laufen lassen und bedienen. */
final class UiBlueprintTests {
    private UiBlueprintTests() {
    }

    static void blueprint(GameTestHelper h) {
        NodeLibrary lib = new NodeLibrary();
        BlockPos pc = new BlockPos(3, 1, 3);
        ComputerBlockEntity be = TestRig.computer(h, pc, 9793);
        be.getParts().setItem(6, TestRig.part(PartKind.GPU_2));
        TestRig.power(h, pc);
        String plan = plan(lib), all = everyNode(lib);
        TestRig.script(h, 9793, "local plan = [==[" + plan + "]==]\nlocal alles = [==[" + all + "]==]\n" + """
                check("jeder Baustein ergibt gültiges Lua", function() assert(load(alles, "alles")) end)
                check("Plan läuft", function()
                  local function maus(name, x, y) os.queueEvent(name, 1, x, y, nil, nil, "Test") end
                  maus("mouse_click", 34, 2) maus("mouse_drag", 38, 4) maus("mouse_up", 38, 4)     -- Drehregler
                  maus("mouse_click", 3, 12) maus("mouse_up", 3, 12)                              -- Liste, 2. Eintrag
                  maus("mouse_click", 45, 13) maus("mouse_up", 45, 13)                            -- Knopf im Fenster
                  maus("mouse_click", 62, 11) maus("mouse_up", 62, 11)                            -- Fenster zu, öffnet das zweite
                  maus("mouse_click", 47, 15) maus("mouse_up", 47, 15)                            -- Knopf im zweiten
                  maus("mouse_click", 3, 3) maus("mouse_up", 3, 3)                                -- Knopf beendet
                  assert(load(plan, "plan"))()
                  assert(type(bass) == "number" and bass > 75, "Regler " .. tostring(bass))
                  assert(eintrag == "Zwei", "Liste " .. tostring(eintrag))
                  assert(imFenster == 1 and geschlossen and zweites == 1, "Fenster " .. tostring(imFenster) .. " " .. tostring(geschlossen) .. " " .. tostring(zweites))
                  assert(gelesen == bass and wer == "Test", "Knopf " .. tostring(gelesen) .. " " .. tostring(wer))
                end)
                """);
        h.runAfterDelay(5, () -> be.getComputer().turnOn());
        TestRig.succeedWhenScriptPassed(h, 9793, be);
    }

    /** Drehregler setzt den Bass und einen Balken, Liste merkt den Eintrag, Knopf liest den Regler und beendet. */
    private static String plan(NodeLibrary lib) {
        Graph g = new Graph();
        Node knob = at(g, lib, "ui_knob", "bass", 30, 2), list = at(g, lib, "ui_list", "liste", 2, 11), button = at(g, lib, "ui_button", "ende", 2, 2);
        at(g, lib, "ui_progress", "balken", 30, 9);
        Node tone = g.add(lib.get("mu_tone"), 0, 0), bar = g.add(lib.get("ui_value"), 0, 0);
        tone.values.put("was", "Bass");
        bar.values.put("name", "balken");
        Node a = code(g, lib, "bass = a"), b = code(g, lib, "eintrag = a"), c = code(g, lib, "gelesen, wer = a, b");
        Node read = g.add(lib.get("ui_get"), 0, 0), quit = g.add(lib.get("ui_quit"), 0, 0);
        read.values.put("name", "bass");
        g.connect(knob, "then", tone, "in");
        g.connect(knob, "wert", tone, "wert");
        g.connect(tone, "then", bar, "in");
        g.connect(knob, "wert", bar, "wert");
        g.connect(bar, "then", a, "in");
        g.connect(knob, "wert", a, "a");
        g.connect(list, "then", b, "in");
        g.connect(list, "text", b, "a");
        g.connect(button, "then", c, "in");
        g.connect(read, "wert", c, "a");
        g.connect(button, "spieler", c, "b");
        g.connect(c, "then", quit, "in");
        // Zwei Fenster: Knopf im ersten; schließen öffnet das zweite, das am Anfang zu ist
        Node inner = at(g, lib, "ui_button", "innen", 2, 1), second = at(g, lib, "ui_button", "innen2", 2, 2);
        Node one = at(g, lib, "ui_window", "f1", 42, 11), two = at(g, lib, "ui_window", "f2", 44, 12);
        for (Node w : new Node[]{one, two}) {
            w.values.put("breite", "22");
            w.values.put("hoehe", "6");
        }
        two.values.put("anfang", "zu");
        inner.values.put("fenster", "f1");
        second.values.put("fenster", "f2");
        Node show = g.add(lib.get("ui_show"), 0, 0);
        show.values.put("name", "f2");
        Node d = code(g, lib, "imFenster = (imFenster or 0) + 1"), e = code(g, lib, "geschlossen = true"), f = code(g, lib, "zweites = (zweites or 0) + 1");
        g.connect(inner, "then", d, "in");
        g.connect(one, "then", e, "in");
        g.connect(e, "then", show, "in");
        g.connect(second, "then", f, "in");
        // 500 Knickpunkte überstehen Speichern und Laden (es gibt keine Obergrenze)
        for (int i = 0; i < 500; i++) g.links.getFirst().bends().add(new int[]{i * 8, -i * 8});
        Graph again = Graph.load(g.save(), lib);
        int[] last = again.links.getFirst().bends().getLast();
        if (again.links.size() != g.links.size() || again.links.getFirst().bends().size() != 500 || last[0] != 3992 || last[1] != -3992
                || !again.links.get(1).bends().isEmpty()) throw new IllegalStateException("Knickpunkte gehen verloren");
        LuaCompiler.Result r = LuaCompiler.compile(Graph.load(g.save(), lib), "plan");
        if (!r.warnings().isEmpty()) throw new IllegalStateException("Warnungen: " + r.warnings());
        return r.lua();
    }

    /** Ein Plan mit allen Bausteinen: Ereignisse mit angeschlossenem Ablauf, Werte an „Ausgeben“. */
    private static String everyNode(NodeLibrary lib) {
        Graph g = new Graph();
        for (NodeDef d : lib.all()) {
            Node n = g.add(d, 0, 0), print = g.add(lib.get("ac_print"), 0, 0);
            if (d.isEvent()) {
                g.connect(n, "then", print, "in");
                continue;
            }
            Node start = g.add(lib.get("ev_start"), 0, 0);
            if (d.isPure()) {
                g.connect(start, "then", print, "in");
                g.connect(n, d.outputs(n).getFirst().key(), print, "text");
            } else g.connect(start, "then", n, "in");
        }
        return LuaCompiler.compile(g, "alles").lua();
    }

    private static Node at(Graph g, NodeLibrary lib, String id, String name, int x, int y) {
        Node n = g.add(lib.get(id), 0, 0);
        n.values.put("name", name);
        n.values.put("x", "" + x);
        n.values.put("y", "" + y);
        if (id.equals("ui_list")) n.values.put("eintraege", "Eins, Zwei, Drei");
        return n;
    }

    private static Node code(Graph g, NodeLibrary lib, String code) {
        Node n = g.add(lib.get("lua_code"), 0, 0);
        n.values.put("code", code);
        return n;
    }
}
