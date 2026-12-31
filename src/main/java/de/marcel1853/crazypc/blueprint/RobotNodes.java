package de.marcel1853.crazypc.blueprint;

import de.marcel1853.crazypc.blueprint.NodeDef.Category;
import de.marcel1853.crazypc.blueprint.NodeDef.ParamKind;
import de.marcel1853.crazypc.blueprint.NodeDef.PinType;

import static de.marcel1853.crazypc.blueprint.LuaCompiler.Ctx.str;

/** Bausteine für den Roboter und für Nachrichten über Funk. */
final class RobotNodes {
    private static final String[] SIDES = {"front", "back", "up", "down"};

    private RobotNodes() {
    }

    /** Aufruf nach „robot.“; er liefert false und den Grund, wenn es nicht geht. */
    private interface Call {
        String lua(LuaCompiler.Ctx c, Node n);
    }

    /** Ausgänge „Geschafft“ und „Geht nicht“ mit Grund. */
    private static void action(NodeDef d, Call call) {
        d.execOut("then", "Geschafft").execOut("sonst", "Geht nicht").out("grund", "Grund", PinType.TEXT).gen((c, n) -> {
            c.line("do local ok, grund = robot." + call.lua(c, n));
            c.line(c.var(n, "ok") + ", " + c.var(n, "grund") + " = ok, grund or \"\" end");
            c.line("if " + c.var(n, "ok") + " then");
            c.indent(() -> c.flow(n, "then"));
            if (c.g.hasLinkFrom(n, "sonst")) {
                c.line("else");
                c.indent(() -> c.flow(n, "sonst"));
            }
            c.line("end");
        });
    }

    static void add(NodeLibrary lib) {
        action(lib.def("ac_robot_move", "Roboter: Fahren", Category.ACTION, "Einen Block weit fahren oder auf der Stelle drehen. Nur auf dem Roboter")
                .param("wohin", "Wohin", ParamKind.CHOICE, "forward", "forward", "back", "up", "down", "turnLeft", "turnRight").execIn(), (c, n) -> n.param("wohin") + "()");
        action(lib.def("ac_robot_work", "Roboter: Arbeiten", Category.ACTION, "dig = abbauen, place = aus dem gewählten Fach setzen, attack = zuschlagen, collect = aufheben")
                .param("was", "Was", ParamKind.CHOICE, "dig", "dig", "place", "attack", "collect")
                .param("seite", "Seite", ParamKind.CHOICE, "front", SIDES).execIn(),
                (c, n) -> n.param("was") + "(" + (n.param("was").equals("collect") ? "" : str(n.param("seite"))) + ")");
        action(lib.def("ac_robot_items", "Roboter: Kiste", Category.ACTION, "put = gewähltes Fach in die Kiste, take = aus der Kiste nehmen, drop = fallen lassen")
                .param("was", "Was", ParamKind.CHOICE, "put", "put", "take", "drop")
                .param("seite", "Seite", ParamKind.CHOICE, "front", SIDES).execIn().in("anzahl", "Anzahl", PinType.NUMBER, "64"),
                (c, n) -> n.param("was") + "(" + str(n.param("seite")) + ", " + c.in(n, "anzahl") + ")");
        action(lib.def("ac_robot_build", "Roboter: Nach Bauplan setzen", Category.ACTION, "Setzt den Block, der laut eingestecktem Bauplan an diese Stelle gehört. Material nimmt er aus allen Fächern")
                .param("seite", "Seite", ParamKind.CHOICE, "down", SIDES)
                .param("weit", "Blöcke weit", ParamKind.CHOICE, "1", "1", "2").execIn(),
                (c, n) -> "build(" + str(n.param("seite")) + ", " + n.param("weit") + ")");
        lib.def("ac_robot_build_all", "Roboter: Ganzen Bauplan bauen", Category.ACTION, "Startet das einfache Bauprogramm: Kiste vor dem Roboter, Bauplan eingesteckt")
                .execIn().execOut("then", "Fertig")
                .gen((c, n) -> {
                    c.line("dofile(\"/rom/roboter/bau.lua\")");
                    c.flow(n, "then");
                });
        lib.def("da_robot_plan", "Roboter: Bauplan", Category.DATA, "Maße des Bauplans und wo der Roboter darin steht. Gezählt wird ab 1, 0 = kein Bauplan")
                .out("x", "X", PinType.NUMBER).out("y", "Y", PinType.NUMBER).out("z", "Z", PinType.NUMBER)
                .out("width", "Breite", PinType.NUMBER).out("height", "Höhe", PinType.NUMBER).out("length", "Länge", PinType.NUMBER)
                .expr((c, n, o) -> "((robot.getPlan() or {})." + o + " or 0)");
        lib.def("da_robot_layer", "Roboter: Offene Blöcke", Category.DATA, "Was in dieser Schicht des Bauplans noch fehlt. In der Liste stehen Tabellen mit x, y, z und items")
                .in("schicht", "Schicht", PinType.NUMBER, "1").out("liste", "Liste", PinType.VALUE).out("anzahl", "Anzahl", PinType.NUMBER)
                .expr((c, n, o) -> (o.equals("anzahl") ? "#" : "") + "(robot.getPlanLayer(" + c.in(n, "schicht") + ") or {})");
        lib.def("ac_robot_select", "Roboter: Fach wählen", Category.ACTION, "Fach 1 bis 16, für Setzen und Kisten")
                .execIn().in("fach", "Fach", PinType.NUMBER, "1").execOut("then", "")
                .gen((c, n) -> {
                    c.line("robot.select(" + c.in(n, "fach") + ")");
                    c.flow(n, "then");
                });
        lib.def("ac_robot_face", "Roboter: Gesicht", Category.ACTION, "auto = er entscheidet selbst")
                .param("gesicht", "Gesicht", ParamKind.CHOICE, "auto", "auto", "normal", "work", "tired", "error", "off").execIn().execOut("then", "")
                .gen((c, n) -> {
                    c.line("robot.face(" + str(n.param("gesicht")) + ")");
                    c.flow(n, "then");
                });
        lib.def("da_robot_look", "Roboter: Was ist da?", Category.DATA, "Name des Blocks an einer Seite, leer = Luft")
                .param("seite", "Seite", ParamKind.CHOICE, "front", SIDES).out("name", "Name", PinType.TEXT).out("frei", "Frei", PinType.BOOL)
                .expr((c, n, o) -> o.equals("frei") ? "robot.isFree(" + str(n.param("seite")) + ")" : "((robot.inspect(" + str(n.param("seite")) + ") or {}).name or \"\")");
        lib.def("da_robot_status", "Roboter: Zustand", Category.DATA, "Strom in Prozent, belegte Fächer von 16 und Blickrichtung. „Alles“ ist eine Tabelle zum Funken, mit GPS auch der Standort")
                .out("strom", "Strom %", PinType.NUMBER).out("faecher", "Volle Fächer", PinType.NUMBER).out("richtung", "Richtung", PinType.TEXT).out("alles", "Alles", PinType.VALUE)
                .expr((c, n, o) -> switch (o) {
                    case "strom" -> "math.floor(robot.getEnergy() / robot.getMaxEnergy() * 100)";
                    case "faecher" -> "robot.getStatus().usedSlots";
                    case "richtung" -> "robot.getFacing()";
                    default -> "robot.getStatus()";
                });
        lib.def("ac_radio_open", "Funk: Einschalten", Category.ACTION, "Einmal am Anfang, damit Nachrichten ankommen. Schlüssel leer = unverschlüsselt")
                .execIn().in("schluessel", "Schlüssel", PinType.TEXT, "").execOut("then", "")
                .gen((c, n) -> {
                    c.line("do local s = " + c.in(n, "schluessel") + " enet.setKey(s ~= \"\" and s or nil) enet.open() end");
                    c.flow(n, "then");
                });
        lib.def("ac_radio_send", "Funk: Senden", Category.ACTION, "Schickt einen Wert an einen Computer oder Roboter. Nummer 0 = an alle")
                .execIn().in("an", "Nummer", PinType.NUMBER, "0").in("wert", "Wert", PinType.VALUE, "Hallo").execOut("then", "")
                .gen((c, n) -> {
                    c.line("do local an = " + c.in(n, "an") + " if an > 0 then enet.send(an, " + c.in(n, "wert") + ") else enet.broadcast(" + c.in(n, "wert") + ") end end");
                    c.flow(n, "then");
                });
        lib.def("ev_radio", "Funk: Nachricht", Category.EVENT, "Eine Nachricht ist angekommen. Vorher „Funk: Einschalten“")
                .event("enet_message").execOut("then", "").out("von", "Von", PinType.NUMBER).out("wert", "Wert", PinType.VALUE)
                .gen((c, n) -> {
                    c.line(c.var(n, "von") + ", " + c.var(n, "wert") + " = args[1], args[2]");
                    c.flow(n, "then");
                });
    }
}
