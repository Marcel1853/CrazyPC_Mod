package de.marcel1853.crazypc.blueprint;

import de.marcel1853.crazypc.blueprint.NodeDef.Category;
import de.marcel1853.crazypc.blueprint.NodeDef.PinType;

import static de.marcel1853.crazypc.blueprint.BlockNodes.device;

/** Bausteine für elektrische Züge an der Zugleitstelle. */
final class TrainNodes {
    private TrainNodes() {
    }

    private static String train(LuaCompiler.Ctx c, Node n) {
        String z = c.in(n, "zug");
        return "(" + z + " ~= \"\" and " + z + " or nil)";
    }

    static void add(NodeLibrary lib) {
        for (String[] e : new String[][]{{"train_arrived", "Zug kommt an", "Eine Lok hat ihren Zielbahnhof erreicht"}, {"train_departed", "Zug fährt ab", "Nach dem Fahrplan geht es weiter"},
                {"train_stuck", "Zug findet nicht hin", "Das Gleis ist zu Ende, der Zielbahnhof war nicht dabei"}}) {
            lib.def("ev_" + e[0], e[1], Category.EVENT, e[2]).event(e[0]).execOut("then", "").out("zug", "Zug", PinType.TEXT).out("bahnhof", "Bahnhof", PinType.TEXT)
                    .gen((c, n) -> {
                        c.line(c.var(n, "zug") + " = args[1]");
                        c.line(c.var(n, "bahnhof") + " = args[2]");
                        c.flow(n, "then");
                    });
        }
        OfficeNodes.action(lib.def("ac_train_send", "Zug zum Bahnhof schicken", Category.ACTION, "Die Lok fährt bis zu diesem Bahnhof. Zug leer = die einzige Lok. Gerät leer = erste gefundene Zugleitstelle")
                .execIn().in("geraet", "Zugleitstelle", PinType.TEXT, "").in("zug", "Zug", PinType.TEXT, "").in("bahnhof", "Bahnhof", PinType.TEXT, ""), "train_control",
                (c, n) -> "d.sendTo(" + train(c, n) + ", " + c.in(n, "bahnhof") + ")");
        OfficeNodes.action(lib.def("ac_train_stop", "Zug anhalten", Category.ACTION, "Hält die Lok an und löscht ihren Fahrplan. Zug leer = die einzige Lok")
                .execIn().in("geraet", "Zugleitstelle", PinType.TEXT, "").in("zug", "Zug", PinType.TEXT, ""), "train_control", (c, n) -> "d.stop(" + train(c, n) + ")");
        lib.def("da_train", "Zug abfragen", Category.DATA, "Tempo in Blöcken je Sekunde, Strom in FE und der Bahnhof, in dem der Zug steht. Zug leer = die einzige Lok")
                .in("geraet", "Zugleitstelle", PinType.TEXT, "").in("zug", "Zug", PinType.TEXT, "")
                .out("speed", "Tempo", PinType.NUMBER).out("energy", "Strom", PinType.NUMBER).out("station", "Bahnhof", PinType.TEXT).out("state", "Zustand", PinType.TEXT)
                .expr((c, n, o) -> "(function(d) local ok, t = pcall(function() return d.getTrain(" + train(c, n) + ") end) return ok and t." + o + " or "
                        + (o.equals("speed") || o.equals("energy") ? "0" : "\"\"") + " end)(" + device(c, n, "geraet", "train_control") + ")");
    }
}
