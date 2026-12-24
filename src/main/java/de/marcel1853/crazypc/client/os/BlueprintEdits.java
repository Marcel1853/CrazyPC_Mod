package de.marcel1853.crazypc.client.os;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.blueprint.Graph;
import de.marcel1853.crazypc.blueprint.Node;
import de.marcel1853.crazypc.blueprint.NodeDef;
import de.marcel1853.crazypc.client.Theme;

import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** Alle Änderungen am Blueprint (mit Rückgängig), dazu Palette und Kontextmenüs. */
final class BlueprintEdits {
    private final BlueprintApp app;

    BlueprintEdits(BlueprintApp app) {
        this.app = app;
    }

    void checkpoint() {
        app.undo.push(app.graph.save());
        while (app.undo.size() > 100) app.undo.removeLast();
        app.redo.clear();
    }

    void changed() {
        app.modified = true;
        app.dirty = true;
    }

    void undo() {
        restore(app.undo, app.redo);
    }

    void redo() {
        restore(app.redo, app.undo);
    }

    private void restore(Deque<String> from, Deque<String> to) {
        if (from.isEmpty()) return;
        to.push(app.graph.save());
        app.graph = Graph.load(from.pop(), app.lib);
        app.canvas.selected = null;
        changed();
    }

    void connect(Node from, String fromPin, Node to, String toPin) {
        checkpoint();
        if (app.graph.connect(from, fromPin, to, toPin)) changed();
        else {
            app.undo.pop();
            app.os().toast(tr("Ablauf (◆) und Werte (●) lassen sich nicht verbinden"), Theme.WARN);
        }
    }

    void disconnect(Node n, NodeView.Slot slot) {
        String key = slot.pin().key();
        checkpoint();
        int before = app.graph.links.size();
        app.graph.links.removeIf(l -> slot.input() ? l.toNode() == n.id && l.toPin().equals(key) : l.fromNode() == n.id && l.fromPin().equals(key));
        if (app.graph.links.size() != before) changed();
        else app.undo.pop();
    }

    void delete(Node n) {
        checkpoint();
        app.graph.remove(n);
        if (app.canvas.selected == n) app.canvas.selected = null;
        changed();
    }

    void duplicate(Node n) {
        checkpoint();
        Node c = app.graph.add(n.def, n.x + 16, n.y + 16);
        c.values.putAll(n.values);
        app.canvas.selected = c;
        changed();
    }

    /** Neuer Baustein an einer Weltposition (am Raster eingerastet). */
    Node add(NodeDef d, int wx, int wy) {
        checkpoint();
        // nicht unter der Übersichtskarte ablegen: dann links daneben schieben
        int[] map = app.canvas.minimap.area();
        if (map != null) {
            BlueprintCanvas c = app.canvas;
            float z = c.zoom();
            double sx = c.x + c.offX + wx * z, sy = c.y + c.offY + wy * z;
            double nw = 130 * z, nh = 60 * z;
            if (sx + nw > map[0] - 4 && sy + nh > map[1] - 4) wx = (int) c.wx(map[0] - nw - 10);
        }
        Node n = app.graph.add(d, Math.round(wx / 8f) * 8, Math.round(wy / 8f) * 8);
        translateDefaults(n);
        app.canvas.selected = n;
        changed();
        return n;
    }

    /** Vorgegebene Namen und Texte („knopf“, „Hallo“) in der Sprache des Spielers; Auswahlwerte bleiben, wie sie sind. */
    static void translateDefaults(Node n) {
        for (NodeDef.Param p : n.def.params()) {
            if (p.kind() == NodeDef.ParamKind.TEXT || p.kind() == NodeDef.ParamKind.NAME) keep(n, p.key(), p.def());
        }
        for (NodeDef.Pin p : n.def.inputs(n)) if (!p.type().isExec()) keep(n, "in." + p.key(), p.def());
    }

    private static void keep(Node n, String key, String def) {
        if (!tr(def).equals(def)) n.values.put(key, tr(def));
    }

    void addVariableGetter(String name) {
        Node n = add(app.lib.get("da_getvar"), app.canvas.centerX() - 50, app.canvas.centerY() - 20);
        n.values.put("name", name);
    }

    private void setValue(Node n, String key, String value) {
        checkpoint();
        n.values.put(key, value);
        app.graph.cleanLinks();
        changed();
    }

    /** Klick auf ein Wertfeld eines Bausteins. */
    void editChip(Node n, NodeView.Chip chip, double mx, double my) {
        DesktopScreen os = app.os();
        if (!chip.param()) {
            NodeDef.Pin pin = n.def.input(n, chip.key());
            if (pin == null) return;
            String key = "in." + chip.key(), cur = n.inputValue(pin);
            if (pin.type() == NodeDef.PinType.BOOL) setValue(n, key, cur.equals("true") ? "false" : "true");
            else os.promptText(pin.label() + " (" + n.def.title() + ")", cur, v -> setValue(n, key, v));
            return;
        }
        for (NodeDef.Param p : n.def.params()) {
            if (!p.key().equals(chip.key())) continue;
            String cur = n.param(p.key());
            switch (p.kind()) {
                case CHOICE -> {
                    List<PopupList.Item> items = new ArrayList<>();
                    for (String o : p.options()) items.add(PopupList.Item.of(tr(o), o.equals(cur) ? Theme.ACCENT : Theme.MUTED, () -> setValue(n, p.key(), o)));
                    app.popup = new PopupList(p.label(), items, false).place(app.font(), (int) mx, (int) my, app.areaX(), app.areaY(), app.areaW(), app.areaH());
                }
                case CODE -> os.promptText(tr("Lua-Code (a, b → ergebnis)"), cur.replace("\n", " "), v -> setValue(n, p.key(), v));
                default -> os.promptText(p.label() + " (" + n.def.title() + ")", cur, v -> setValue(n, p.key(), v));
            }
        }
    }

    void nodeMenu(Node n, double mx, double my) {
        List<PopupList.Item> items = new ArrayList<>();
        items.add(PopupList.Item.of(tr("Duplizieren   Strg+D"), Theme.ACCENT, () -> duplicate(n)));
        items.add(PopupList.Item.of(tr("Verbindungen lösen"), Theme.WARN, () -> {
            checkpoint();
            app.graph.links.removeIf(l -> l.fromNode() == n.id || l.toNode() == n.id);
            changed();
        }));
        items.add(PopupList.Item.of(tr("Löschen   Entf"), Theme.BAD, () -> delete(n)));
        app.popup = new PopupList(n.def.title(), items, false).place(app.font(), (int) mx, (int) my, app.areaX(), app.areaY(), app.areaW(), app.areaH());
    }

    /** Bausteinpalette; mit from/fromSlot wird der neue Baustein gleich angeschlossen. */
    void openPalette(double mx, double my, int wx, int wy, Node from, NodeView.Slot fromSlot) {
        List<PopupList.Item> items = new ArrayList<>();
        NodeDef.Category last = null;
        for (NodeDef d : app.lib.all()) {
            String pin = fromSlot == null ? "" : matchingPin(d, fromSlot);
            if (pin == null) continue;
            if (d.category != last) {
                last = d.category;
                items.add(PopupList.Item.header(last.label(), last.color));
            }
            items.add(PopupList.Item.of(d.title(), d.description(), d.category.color, () -> {
                Node n = add(d, wx, wy);
                if (from != null && !pin.isEmpty()) {
                    if (fromSlot.input()) app.graph.connect(n, pin, from, fromSlot.pin().key());
                    else app.graph.connect(from, fromSlot.pin().key(), n, pin);
                }
            }));
        }
        BlueprintCanvas c = app.canvas;
        app.popup = new PopupList(null, items, true).place(app.font(), (int) mx, (int) my, c.x, c.y, c.w, c.h);
    }

    /** Passender Anschluss eines neuen Bausteins für eine gezogene Verbindung (oder null). */
    private static String matchingPin(NodeDef d, NodeView.Slot from) {
        Node probe = new Node(0, d, 0, 0);
        List<NodeDef.Pin> pins = from.input() ? d.outputs(probe) : d.inputs(probe);
        boolean exec = from.pin().type().isExec();
        String loose = null;
        for (NodeDef.Pin p : pins) {
            if (p.type().isExec() != exec) continue;
            if (p.type() == from.pin().type()) return p.key();
            if (loose == null) loose = p.key();
        }
        return loose;
    }
}
