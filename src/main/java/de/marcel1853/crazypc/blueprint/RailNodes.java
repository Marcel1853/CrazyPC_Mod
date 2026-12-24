package de.marcel1853.crazypc.blueprint;

import de.marcel1853.crazypc.blueprint.NodeDef.Category;
import de.marcel1853.crazypc.blueprint.NodeDef.PinType;

import static de.marcel1853.crazypc.blueprint.BlockNodes.device;

/** Bausteine für die Eisenbahn: Weiche, Gleismelder und Signal. */
final class RailNodes {
    private RailNodes() {
    }

    static void add(NodeLibrary lib) {
        lib.def("ev_rail_cart", "Lore kommt", Category.EVENT, "Eine Lore fährt über einen angeschlossenen Gleismelder")
                .event("rail_cart").execOut("then", "").out("name", "Name", PinType.TEXT).out("art", "Art", PinType.TEXT)
                .out("richtung", "Richtung", PinType.TEXT).out("tempo", "Tempo", PinType.NUMBER).out("geraet", "Gleismelder", PinType.TEXT)
                .gen((c, n) -> {
                    int i = 2;
                    for (String k : new String[]{"name", "art", "richtung", "tempo", "geraet"}) c.line(c.var(n, k) + " = args[" + i++ + "]");
                    c.flow(n, "then");
                });
        OfficeNodes.action(lib.def("ac_rail_switch", "Weiche stellen", Category.ACTION, "Ja = Abzweig, Nein = geradeaus. Steht eine Lore darauf, stellt sie sich danach um. Gerät leer = erstes gefundenes")
                .execIn().in("geraet", "Weiche", PinType.TEXT, "").in("abzweig", "Abzweig", PinType.BOOL, "true"), "rail_switch",
                (c, n) -> "d.setBranch(" + c.in(n, "abzweig") + " and true or false)");
        OfficeNodes.action(lib.def("ac_rail_signal", "Signal stellen", Category.ACTION, "auto, red (rot) oder green (grün). Gerät leer = erstes gefundenes")
                .execIn().in("geraet", "Signal", PinType.TEXT, "").in("modus", "Modus", PinType.TEXT, "red"), "rail_signal",
                (c, n) -> "d.setMode(" + c.in(n, "modus") + ")");
        lib.def("da_rail_free", "Abschnitt frei?", Category.DATA, "Ist hinter dem Signal bis zum nächsten keine Lore? Gerät leer = erstes gefundenes")
                .in("geraet", "Signal", PinType.TEXT, "").out("frei", "Frei", PinType.BOOL)
                .expr((c, n, o) -> "(function(d) return d ~= nil and not d.isOccupied() end)(" + device(c, n, "geraet", "rail_signal") + ")");
    }
}
