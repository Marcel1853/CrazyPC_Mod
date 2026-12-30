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
        tickets(lib);
    }

    /** Ticketautomat und Ticketschranke. */
    private static void tickets(NodeLibrary lib) {
        lib.def("ev_ticket_sold", "Fahrschein verkauft", Category.EVENT, "Ein Ticketautomat hat einen Fahrschein verkauft")
                .event("ticket_sold").execOut("then", "").out("spieler", "Spieler", PinType.TEXT).out("name", "Name", PinType.TEXT).out("bereiche", "Bereiche", PinType.TEXT)
                .gen((c, n) -> {
                    int i = 1;
                    for (String k : new String[]{"spieler", "name", "bereiche"}) c.line(c.var(n, k) + " = args[" + i++ + "]");
                    c.flow(n, "then");
                });
        lib.def("ev_ticket_gate", "Jemand an der Ticketschranke", Category.EVENT, "Jemand geht durch eine Ticketschranke oder wird abgewiesen")
                .event("ticket_gate").execOut("then", "").out("ok", "Durchgelassen", PinType.BOOL).out("spieler", "Spieler", PinType.TEXT).out("name", "Name", PinType.TEXT)
                .out("bereiche", "Bereiche", PinType.TEXT).out("grund", "Grund", PinType.TEXT)
                .gen((c, n) -> {
                    int i = 1;
                    for (String k : new String[]{"ok", "spieler", "name", "bereiche", "grund"}) c.line(c.var(n, k) + " = args[" + i++ + "]");
                    c.flow(n, "then");
                });
        OfficeNodes.action(lib.def("ac_ticket_set", "Fahrschein anlegen", Category.ACTION, "Neue Sorte im Ticketautomaten; gibt es den Namen schon, wird sie geändert. Mehrere Bereiche mit Komma trennen, Item leer = kostenlos")
                .execIn().in("geraet", "Ticketautomat", PinType.TEXT, "").in("name", "Name", PinType.TEXT, "Zone 1").in("bereiche", "Bereiche", PinType.TEXT, "Zone 1")
                .in("item", "Item", PinType.TEXT, "minecraft:iron_ingot").in("anzahl", "Anzahl", PinType.NUMBER, "1").in("tag", "Tageskarte?", PinType.BOOL, "false"), "ticket_machine",
                (c, n) -> "d.setTicket(" + c.in(n, "name") + ", " + c.in(n, "bereiche") + ", " + c.in(n, "item") + ", " + c.in(n, "anzahl") + ", " + c.in(n, "tag") + " and true or false)");
        OfficeNodes.action(lib.def("ac_ticket_areas", "Bereiche der Schranke", Category.ACTION, "Welche Fahrscheine die Schranke annimmt, mehrere Bereiche mit Komma trennen. Leer = alle")
                .execIn().in("geraet", "Ticketschranke", PinType.TEXT, "").in("bereiche", "Bereiche", PinType.TEXT, "Zone 1"), "ticket_gate",
                (c, n) -> "d.setAreas(" + c.in(n, "bereiche") + ")");
        OfficeNodes.action(lib.def("ac_ticket_lock", "Ticketschranke sperren", Category.ACTION, "Ja = niemand kommt mehr hinein, Nein = wieder normal. Hinaus geht es immer")
                .execIn().in("geraet", "Ticketschranke", PinType.TEXT, "").in("zu", "Sperren", PinType.BOOL, "true"), "ticket_gate",
                (c, n) -> "d.setLocked(" + c.in(n, "zu") + " and true or false)");
    }
}
