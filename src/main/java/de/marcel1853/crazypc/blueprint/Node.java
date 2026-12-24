package de.marcel1853.crazypc.blueprint;

import java.util.LinkedHashMap;
import java.util.Map;

/** Ein platzierter Baustein im Blueprint. values enthält Parameter und Standardwerte offener Eingänge („in.<pin>“). */
public final class Node {
    public final int id;
    public NodeDef def;
    public int x, y;
    public final Map<String, String> values = new LinkedHashMap<>();

    public Node(int id, NodeDef def, int x, int y) {
        this.id = id;
        this.def = def;
        this.x = x;
        this.y = y;
    }

    /** Wert eines Parameters (oder sein Standardwert). */
    public String param(String key) {
        String v = values.get(key);
        if (v != null) return v;
        for (NodeDef.Param p : def.params()) if (p.key().equals(key)) return p.def();
        return "";
    }

    /** Standardwert eines offenen Werteingangs. */
    public String inputValue(NodeDef.Pin pin) {
        String v = values.get("in." + pin.key());
        return v != null ? v : pin.def();
    }

    /** Titel für die Anzeige: bei manchen Bausteinen mit Namen (z. B. „Funktion: blinken“). */
    public String displayTitle() {
        String name = values.get("name");
        if (def.id.equals("ev_function") || def.id.equals("ac_setvar") || def.id.equals("da_getvar") || def.id.equals("ev_event")
                || def.category == NodeDef.Category.UI && !param("name").isEmpty()) {
            String n = name == null || name.isEmpty() ? param("name") : name;
            return def.title() + ": " + n;
        }
        return def.title();
    }
}
