package de.marcel1853.crazypc.blueprint;

import de.marcel1853.crazypc.blueprint.NodeDef.Category;
import de.marcel1853.crazypc.blueprint.NodeDef.ParamKind;
import de.marcel1853.crazypc.blueprint.NodeDef.PinType;

import static de.marcel1853.crazypc.blueprint.LuaCompiler.Ctx.str;

/** Bausteine für Programme in der Technik-Rüstung. */
final class SuitNodes {
    private SuitNodes() {
    }

    /** Aufruf nach „suit.“. */
    private interface Call {
        String lua(LuaCompiler.Ctx c, Node n);
    }

    private static void action(NodeDef d, Call call) {
        d.execOut("then", "").gen((c, n) -> {
            c.line("suit." + call.lua(c, n));
            c.flow(n, "then");
        });
    }

    static void add(NodeLibrary lib) {
        lib.def("ev_suit_key", "Rüstung: Taste", Category.EVENT, "Eine der sechs Rüstungstasten wurde gedrückt. Belegen kann man sie in den Minecraft-Einstellungen")
                .event("suit_key").execOut("then", "").out("taste", "Taste", PinType.NUMBER).gen((c, n) -> {
                    c.line(c.var(n, "taste") + " = args[1]");
                    c.flow(n, "then");
                });
        lib.def("ev_suit_hurt", "Rüstung: Treffer", Category.EVENT, "Der Träger hat Schaden genommen")
                .event("suit_hurt").execOut("then", "").out("schaden", "Schaden", PinType.NUMBER).gen((c, n) -> {
                    c.line(c.var(n, "schaden") + " = args[1]");
                    c.flow(n, "then");
                });
        action(lib.def("ac_suit_line", "Rüstung: Zeile zeigen", Category.ACTION, "Schreibt eine Zeile ins Visier. Zeile 1 bis 10")
                .execIn().in("zeile", "Zeile", PinType.NUMBER, "1").in("text", "Text", PinType.VALUE, "Hallo"),
                (c, n) -> "setLine(" + c.in(n, "zeile") + ", tostring(" + c.in(n, "text") + "))");
        action(lib.def("ac_suit_bar", "Rüstung: Balken zeigen", Category.ACTION, "Zeile mit Balken im Visier. Der Anteil geht von 0 bis 100 Prozent")
                .execIn().in("zeile", "Zeile", PinType.NUMBER, "1").in("text", "Text", PinType.VALUE, "").in("prozent", "Prozent", PinType.NUMBER, "50"),
                (c, n) -> "setBar(" + c.in(n, "zeile") + ", tostring(" + c.in(n, "text") + "), " + c.in(n, "prozent") + " / 100)");
        action(lib.def("ac_suit_face", "Rüstung: Gesicht", Category.ACTION, "Gesicht auf dem Bildschirmhelm. auto = er entscheidet selbst")
                .param("gesicht", "Gesicht", ParamKind.CHOICE, "auto", "auto", "normal", "happy", "heart", "angry", "scared", "tired", "error", "off").execIn(),
                (c, n) -> "setFace(" + str(n.param("gesicht")) + ")");
        action(lib.def("ac_suit_module", "Rüstung: Modul schalten", Category.ACTION, "Schaltet ein eingestecktes Modul an oder ab")
                .param("modul", "Modul", ParamKind.CHOICE, "night", "night", "warner", "scanner", "magnet", "shield", "speed", "jump", "glider", "locker")
                .execIn().in("an", "An", PinType.BOOL, "true"), (c, n) -> "setModule(" + str(n.param("modul")) + ", " + c.in(n, "an") + ")");
        action(lib.def("ac_suit_display", "Rüstung: Minecraft-Anzeige", Category.ACTION, "Blendet Herzen, Hunger oder andere Anzeigen von Minecraft aus und wieder ein")
                .param("was", "Was", ParamKind.CHOICE, "hide", "hide", "show")
                .param("anzeige", "Anzeige", ParamKind.CHOICE, "health", "health", "food", "armor", "air", "experience", "hotbar", "battery").execIn(),
                (c, n) -> n.param("was") + "(" + str(n.param("anzeige")) + ")");
        action(lib.def("ac_suit_scan", "Rüstung: Erze suchen", Category.ACTION, "Wie die Taste des Erz-Sensors. Braucht GPS-Empfang").execIn(), (c, n) -> "scan()");
        lib.def("da_suit_status", "Rüstung: Zustand", Category.DATA, "Strom und Leben in Prozent, Hunger von 20 und Schildpunkte")
                .out("strom", "Strom %", PinType.NUMBER).out("leben", "Leben %", PinType.NUMBER).out("hunger", "Hunger", PinType.NUMBER).out("schild", "Schild", PinType.NUMBER)
                .expr((c, n, o) -> switch (o) {
                    case "strom" -> "math.floor(suit.getEnergy() / suit.getMaxEnergy() * 100)";
                    case "leben" -> "(function(a, b) return math.ceil(a / b * 100) end)(suit.getHealth())";
                    case "hunger" -> "suit.getFood()";
                    default -> "suit.getShield()";
                });
    }
}
