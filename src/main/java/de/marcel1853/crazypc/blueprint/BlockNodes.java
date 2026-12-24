package de.marcel1853.crazypc.blueprint;

import de.marcel1853.crazypc.blueprint.NodeDef.Category;
import de.marcel1853.crazypc.blueprint.NodeDef.ParamKind;
import de.marcel1853.crazypc.blueprint.NodeDef.PinType;

import static de.marcel1853.crazypc.blueprint.LuaCompiler.Ctx.str;

/** Bausteine zum Auslesen und Steuern von Blöcken: Kisten, Tanks, Strom, Schilder, Adapter-Redstone und Chunk-Anker. */
final class BlockNodes {
    private BlockNodes() {
    }

    /** Lua-Ausdruck für ein Gerät: der angegebene Name, sonst das erste passende. */
    static String device(LuaCompiler.Ctx c, Node n, String pin, String type) {
        return "(function(n) if n and n ~= \"\" then return peripheral.wrap(n) end return (peripheral.find(" + str(type) + ")) end)(" + c.in(n, pin) + ")";
    }

    static void add(NodeLibrary lib) {
        lib.def("da_inv_count", "Gegenstände zählen", Category.DATA, "Zählt Gegenstände in einer Kiste. Kiste leer = erste gefundene, Gegenstand leer = alle")
                .in("kiste", "Kiste", PinType.TEXT, "").in("item", "Gegenstand", PinType.TEXT, "").out("zahl", "Anzahl", PinType.NUMBER)
                .expr((c, n, o) -> "(function(k, item) local s = 0 if k then for _, e in pairs(k.list()) do if item == \"\" or e.name == item "
                        + "or e.name == \"minecraft:\" .. item then s = s + e.count end end end return s end)("
                        + device(c, n, "kiste", "inventory") + ", " + c.in(n, "item") + ")");
        lib.def("ac_inv_move", "Gegenstände bewegen", Category.ACTION, "Bewegt Gegenstände durch die Item-Pipe mit Mini-PC (z. B. von chest_1 nach chest_2) oder zwischen Kisten direkt am Computer (left, right)")
                .execIn().in("von", "Von", PinType.TEXT, "left").in("nach", "Nach", PinType.TEXT, "right")
                .in("item", "Gegenstand", PinType.TEXT, "").in("anzahl", "Höchstens", PinType.NUMBER, "64")
                .execOut("then", "").out("bewegt", "Bewegt", PinType.NUMBER)
                .gen((c, n) -> {
                    c.line(c.var(n, "bewegt") + " = (function(von, nach, item, max) if not peripheral.isPresent(von) or not ({left=1,right=1,top=1,bottom=1,front=1,back=1})[von] then "
                            + "local p = peripheral.find(\"item_pipe\") return p and p.move(von, nach, item == \"\" and \"*\" or item, max) or 0 end "
                            + "local s, k = 0, peripheral.wrap(von) if not k or not k.list then return 0 end "
                            + "for i, e in pairs(k.list()) do if s >= max then break end if item == \"\" or e.name == item or e.name == \"minecraft:\" .. item then "
                            + "s = s + k.pushItems(nach, i, max - s) end end return s end)(" + c.in(n, "von") + ", " + c.in(n, "nach") + ", "
                            + c.in(n, "item") + ", " + c.in(n, "anzahl") + ")");
                    c.flow(n, "then");
                });
        lib.def("da_energy", "Strom lesen", Category.DATA, "Füllstand eines Stromspeichers in Prozent. Gerät leer = erster gefundener")
                .in("geraet", "Gerät", PinType.TEXT, "").out("prozent", "%", PinType.NUMBER)
                .expr((c, n, o) -> "(function(g) if not g then return 0 end return math.floor(100 * g.getEnergy() / math.max(1, g.getEnergyCapacity())) end)("
                        + device(c, n, "geraet", "energy_storage") + ")");
        lib.def("da_net_energy", "Netz-Verbrauch lesen", Category.DATA, "So viel Strom verbrauchen alle Geräte im Netzwerk zusammen, in FE pro Tick")
                .out("verbrauch", "FE/t", PinType.NUMBER).expr((c, n, o) -> "network.getEnergyUsage()");
        lib.def("da_fluid", "Tank lesen", Category.DATA, "Flüssigkeit in einem Tank in mB (1 Eimer = 1000). Gerät leer = erster gefundener")
                .in("geraet", "Tank", PinType.TEXT, "").out("menge", "mB", PinType.NUMBER)
                .expr((c, n, o) -> "(function(g) local s = 0 if g then for _, t in pairs(g.tanks()) do s = s + t.amount end end return s end)("
                        + device(c, n, "geraet", "fluid_storage") + ")");
        lib.def("da_block", "Block-Zustand lesen", Category.DATA, "Zustand eines Blocks am Adapter, z. B. lit (Ofen brennt) oder age (Pflanze gewachsen)")
                .in("geraet", "Gerät", PinType.TEXT, "").in("wert", "Zustand", PinType.TEXT, "lit").out("ergebnis", "Wert", PinType.VALUE)
                .expr((c, n, o) -> "(function(g, w) return g and g.getBlock().state[w] end)(" + device(c, n, "geraet", "block") + ", " + c.in(n, "wert") + ")");
        lib.def("ac_sign", "Schild beschriften", Category.ACTION, "Schreibt zwei Zeilen auf ein Schild. Gerät leer = erstes gefundenes")
                .execIn().in("geraet", "Schild", PinType.TEXT, "").in("a", "Zeile 1", PinType.VALUE, "Hallo").in("b", "Zeile 2", PinType.VALUE, "").execOut("then", "")
                .gen((c, n) -> {
                    c.line("do local s = " + device(c, n, "geraet", "sign") + " if s then s.setSignText(tostring(" + c.in(n, "a") + "), tostring(" + c.in(n, "b") + ")) end end");
                    c.flow(n, "then");
                });
        lib.def("ac_adapter_set", "Adapter: Redstone setzen", Category.ACTION, "Schaltet Redstone an allen Seiten eines Adapters. Adapter leer = erster gefundener")
                .execIn().in("geraet", "Adapter", PinType.TEXT, "").in("an", "An", PinType.BOOL, "true").execOut("then", "")
                .gen((c, n) -> {
                    c.line("do local a = " + device(c, n, "geraet", "adapter") + " if a then a.setOutput(" + c.in(n, "an") + ") end end");
                    c.flow(n, "then");
                });
        lib.def("da_adapter_get", "Adapter: Redstone lesen", Category.DATA, "Liegt irgendwo am Adapter ein Signal an? Adapter leer = erster gefundener")
                .in("geraet", "Adapter", PinType.TEXT, "").out("an", "An", PinType.BOOL)
                .expr((c, n, o) -> "(function(a) return a ~= nil and a.getInput() end)(" + device(c, n, "geraet", "adapter") + ")");
        lib.def("ac_anchor_size", "Chunk-Anker: Größe", Category.ACTION, "Lädt ein Quadrat um den Anker: Radius 0 = 1 Chunk, 1 = 9, 2 = 25, 3 = 49. Anker leer = erster gefundener")
                .execIn().in("geraet", "Chunk-Anker", PinType.TEXT, "").in("radius", "Radius", PinType.NUMBER, "1").execOut("then", "")
                .gen((c, n) -> {
                    c.line("do local a = " + device(c, n, "geraet", "chunk_anchor") + " if a then a.setRadius(math.max(0, math.min(3, math.floor(" + c.in(n, "radius") + ")))) end end");
                    c.flow(n, "then");
                });
        lib.def("ac_anchor_on", "Chunk-Anker schalten", Category.ACTION, "Schaltet einen Chunk-Anker an oder aus. Anker leer = erster gefundener")
                .execIn().in("geraet", "Chunk-Anker", PinType.TEXT, "").in("an", "An", PinType.BOOL, "true").execOut("then", "")
                .gen((c, n) -> {
                    c.line("do local a = " + device(c, n, "geraet", "chunk_anchor") + " if a then a.setEnabled(" + c.in(n, "an") + ") end end");
                    c.flow(n, "then");
                });
        lib.def("da_anchor", "Chunk-Anker lesen", Category.DATA, "Läuft der Chunk-Anker? Anker leer = erster gefundener")
                .in("geraet", "Chunk-Anker", PinType.TEXT, "").out("laeuft", "Läuft", PinType.BOOL)
                .expr((c, n, o) -> "(function(a) return a ~= nil and a.isActive() end)(" + device(c, n, "geraet", "chunk_anchor") + ")");
        lib.def("da_security", "Spieler darf ins Netz?", Category.DATA, "Lässt der Sicherheitsblock diesen Spieler ins Netz? Sicherheitsblock leer = erster gefundener")
                .in("geraet", "Sicherheitsblock", PinType.TEXT, "").in("spieler", "Spieler", PinType.TEXT, "").out("darf", "Darf", PinType.BOOL)
                .expr((c, n, o) -> "(function(a, p) return a ~= nil and a.isAllowed(p) end)(" + device(c, n, "geraet", "security_block") + ", " + c.in(n, "spieler") + ")");
    }
}
