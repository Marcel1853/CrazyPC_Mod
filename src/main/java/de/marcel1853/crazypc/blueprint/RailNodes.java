package de.marcel1853.crazypc.blueprint;

import de.marcel1853.crazypc.blueprint.NodeDef.Category;
import de.marcel1853.crazypc.blueprint.NodeDef.PinType;

import static de.marcel1853.crazypc.blueprint.BlockNodes.device;

/** Bausteine für die Eisenbahn: Weiche, Gleismelder, Halteschiene, Signal und Bahnübergang. */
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
        OfficeNodes.action(lib.def("ac_rail_signal", "Signal stellen", Category.ACTION, "Ja = Grün, Nein = Rot. Nur eine Anzeige, anhalten kann die Halteschiene. Gerät leer = erstes gefundenes")
                .execIn().in("geraet", "Signal", PinType.TEXT, "").in("gruen", "Grün", PinType.BOOL, "true"), "rail_signal",
                (c, n) -> "d.setGreen(" + c.in(n, "gruen") + " and true or false)");
        OfficeNodes.action(lib.def("ac_rail_crossing", "Bahnübergang schließen", Category.ACTION, "Ja = Schranke zu, Nein = auf. Liegt ein Redstone-Signal an, bleibt sie zu. Gerät leer = erstes gefundenes")
                .execIn().in("geraet", "Bahnübergang", PinType.TEXT, "").in("zu", "Schließen", PinType.BOOL, "true"), "rail_crossing",
                (c, n) -> "if " + c.in(n, "zu") + " then d.close() else d.open() end");
        lib.def("ev_rail_stopped", "Lore hält", Category.EVENT, "Eine Lore ist auf einer Halteschiene zum Stehen gekommen")
                .event("rail_stopped").execOut("then", "").out("name", "Name", PinType.TEXT).out("geraet", "Halteschiene", PinType.TEXT)
                .gen((c, n) -> {
                    c.line(c.var(n, "name") + " = args[2]");
                    c.line(c.var(n, "geraet") + " = args[3]");
                    c.flow(n, "then");
                });
        OfficeNodes.action(lib.def("ac_rail_stop", "Loren anhalten", Category.ACTION, "Ja = Halteschiene hält Loren an, Nein = Loren fahren durch. Gerät leer = erstes gefundenes")
                .execIn().in("geraet", "Halteschiene", PinType.TEXT, "").in("halt", "Anhalten", PinType.BOOL, "true"), "rail_stop",
                (c, n) -> "if " + c.in(n, "halt") + " then d.stop() else d.open() end");
        OfficeNodes.action(lib.def("ac_rail_send", "Lore losschicken", Category.ACTION, "Schickt die wartende Lore los. Richtung north, east, south oder west; leer = alte Fahrtrichtung")
                .execIn().in("geraet", "Halteschiene", PinType.TEXT, "").in("richtung", "Richtung", PinType.TEXT, ""), "rail_stop",
                (c, n) -> "local r = " + c.in(n, "richtung") + " d.send(r ~= \"\" and r or nil)");
        lib.def("da_rail_free", "Abschnitt frei?", Category.DATA, "Ist hinter dem Signal bis zum nächsten keine Lore? Gerät leer = erstes gefundenes")
                .in("geraet", "Signal", PinType.TEXT, "").out("frei", "Frei", PinType.BOOL)
                .expr((c, n, o) -> "(function(d) return d ~= nil and not d.isOccupied() end)(" + device(c, n, "geraet", "rail_signal") + ")");
    }
}
