package de.marcel1853.crazypc.blueprint;

import de.marcel1853.crazypc.blueprint.NodeDef.Category;
import de.marcel1853.crazypc.blueprint.NodeDef.PinType;

import static de.marcel1853.crazypc.blueprint.BlockNodes.device;
import static de.marcel1853.crazypc.blueprint.StationNodes.action;

/** Bausteine für die Mod Create, nur in der Fassung für Minecraft 1.21.1. Ohne Create finden sie einfach kein Gerät. */
final class CreateNodes {
    private CreateNodes() {
    }

    static void add(NodeLibrary lib) {
        lib.def("da_create", "Create: Wert lesen", Category.DATA, "Wert einer Maschine der Mod Create, z. B. speed, stress, overstressed, train oder boilerLevel. Gerät leer = erstes gefundenes")
                .in("geraet", "Maschine", PinType.TEXT, "").in("wert", "Wert", PinType.TEXT, "speed").out("ergebnis", "Wert", PinType.VALUE)
                .expr((c, n, o) -> "(function(d, w) return d and d.getStatus()[w] end)(" + device(c, n, "geraet", "create") + ", " + c.in(n, "wert") + ")");
        action(lib.def("ac_create_speed", "Create: Drehzahl stellen", Category.ACTION, "Stellt einen Rotationsgeschwindigkeitsregler oder Kreativen Motor der Mod Create, −256 bis 256. Gerät leer = erstes gefundenes")
                .execIn().in("geraet", "Regler", PinType.TEXT, "").in("drehzahl", "Drehzahl", PinType.NUMBER, "64"), "create_motor",
                (c, n) -> "setSpeed(" + c.in(n, "drehzahl") + ")");
        action(lib.def("ac_create_filter", "Create: Filter setzen", Category.ACTION, "Setzt den Filter von Schleuse, Säge, Einsatzgerät und anderen Maschinen der Mod Create. Gegenstand leer = Filter leeren")
                .execIn().in("geraet", "Maschine", PinType.TEXT, "").in("item", "Gegenstand", PinType.TEXT, "minecraft:iron_ingot"), "create_filter",
                (c, n) -> "setFilter((function(i) return i ~= \"\" and i or nil end)(" + c.in(n, "item") + "))");
        action(lib.def("ac_create_value", "Create: Einstellung setzen", Category.ACTION, "Stellt das Einstellfeld einer Maschine der Mod Create, als Zahl oder Name der Auswahl. Gerät leer = erstes gefundenes")
                .execIn().in("geraet", "Maschine", PinType.TEXT, "").in("wert", "Wert", PinType.VALUE, "1"), "create_setting",
                (c, n) -> "setValue((function(v) return tonumber(v) or v end)(" + c.in(n, "wert") + "))");
        action(lib.def("ac_create_nixie", "Create: Nixie-Text", Category.ACTION, "Schreibt auf eine Reihe Nixie-Röhren der Mod Create. Gerät leer = erstes gefundenes")
                .execIn().in("geraet", "Nixie-Röhre", PinType.TEXT, "").in("text", "Text", PinType.VALUE, "Hallo"), "create_nixie",
                (c, n) -> "setText(" + c.in(n, "text") + ")");
        action(lib.def("ac_create_send", "Create: Zug losschicken", Category.ACTION, "Schickt den Zug im Bahnhof der Mod Create zu einem anderen Bahnhof. Er braucht einen Lokführer. Gerät leer = erstes gefundenes")
                .execIn().in("geraet", "Bahnhof", PinType.TEXT, "").in("ziel", "Ziel", PinType.TEXT, ""), "create_station",
                (c, n) -> "sendTrain(" + c.in(n, "ziel") + ")");
    }
}
