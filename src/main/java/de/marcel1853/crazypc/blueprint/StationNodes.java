package de.marcel1853.crazypc.blueprint;

import de.marcel1853.crazypc.blueprint.NodeDef.Category;
import de.marcel1853.crazypc.blueprint.NodeDef.PinType;

import static de.marcel1853.crazypc.blueprint.BlockNodes.device;

import java.util.List;

/** Bausteine für Chat-Gerät, Sensor-Station, Stromzähler, Spieler-Lager, Mini-PC in der Item-Pipe und Kraftwerke. */
final class StationNodes {
    private StationNodes() {
    }

    /** Aktion an einem Gerät: {@code call} ist der Aufruf nach „d.“. */
    private interface Call {
        String lua(LuaCompiler.Ctx c, Node n);
    }

    private static void action(NodeDef d, String type, Call call) {
        d.execOut("then", "").gen((c, n) -> {
            c.line("do local d = " + device(c, n, "geraet", type) + " if d then d." + call.lua(c, n) + " end end");
            c.flow(n, "then");
        });
    }

    private static String spot(LuaCompiler.Ctx c, Node n) {
        return c.in(n, "x") + ", " + c.in(n, "y") + ", " + c.in(n, "z");
    }

    /** Aktion, die eine Zahl zurückgibt (bewegte Items). */
    private static void counting(NodeDef d, String type, Call call) {
        d.execOut("then", "").out("bewegt", "Bewegt", PinType.NUMBER).gen((c, n) -> {
            c.line("do local d = " + device(c, n, "geraet", type) + " " + c.var(n, "bewegt") + " = d and d." + call.lua(c, n) + " or 0 end");
            c.flow(n, "then");
        });
    }

    private static void playerEvent(NodeLibrary lib, String id, String title, String help, String event) {
        lib.def(id, title, Category.EVENT, help).event(event).execOut("then", "").out("spieler", "Spieler", PinType.TEXT).gen((c, n) -> {
            c.line(c.var(n, "spieler") + " = args[1]");
            c.flow(n, "then");
        });
    }

    static void add(NodeLibrary lib) {
        lib.def("ev_chat", "Chat-Nachricht", Category.EVENT, "Ein Spieler in der Nähe des Chat-Geräts hat etwas geschrieben")
                .event("chat").execOut("then", "").out("spieler", "Spieler", PinType.TEXT).out("text", "Text", PinType.TEXT).out("geheim", "Geheim", PinType.BOOL)
                .gen((c, n) -> {
                    c.line(c.var(n, "spieler") + ", " + c.var(n, "text") + ", " + c.var(n, "geheim") + " = args[1], args[2], args[3]");
                    c.flow(n, "then");
                });
        playerEvent(lib, "ev_player_enter", "Spieler kommt", "Ein Spieler ist in den Umkreis der Sensor-Station gekommen", "player_enter");
        playerEvent(lib, "ev_player_leave", "Spieler geht", "Ein Spieler hat den Umkreis der Sensor-Station verlassen", "player_leave");

        action(lib.def("ac_chat_say", "In den Chat schreiben", Category.ACTION, "Schreibt allen Spielern in der Nähe des Chat-Geräts. Gerät leer = erstes gefundenes")
                .execIn().in("geraet", "Chat-Gerät", PinType.TEXT, "").in("text", "Text", PinType.VALUE, "Hallo"), "chat_station",
                (c, n) -> "say(tostring(" + c.in(n, "text") + "))");
        action(lib.def("ac_chat_toast", "Hinweis einblenden", Category.ACTION, "Zeigt einem Spieler oben rechts einen Hinweis. Gerät leer = erstes gefundenes")
                .execIn().in("geraet", "Chat-Gerät", PinType.TEXT, "").in("spieler", "Spieler", PinType.TEXT, "").in("titel", "Titel", PinType.TEXT, "Achtung")
                .in("text", "Text", PinType.VALUE, ""), "chat_station",
                (c, n) -> "toast(" + c.in(n, "spieler") + ", " + c.in(n, "titel") + ", tostring(" + c.in(n, "text") + "))");

        lib.def("da_weather", "Wetter lesen", Category.DATA, "Wetter an der Sensor-Station: clear, rain oder thunder. Gerät leer = erstes gefundenes")
                .in("geraet", "Sensor-Station", PinType.TEXT, "").out("wetter", "Wetter", PinType.TEXT)
                .expr((c, n, o) -> "(function(d) return d and d.getWeather() or \"clear\" end)(" + device(c, n, "geraet", "sensor_station") + ")");
        lib.def("da_players", "Spieler in der Nähe", Category.DATA, "So viele Spieler sieht die Sensor-Station im Umkreis. Gerät leer = erstes gefundenes")
                .in("geraet", "Sensor-Station", PinType.TEXT, "").in("umkreis", "Umkreis", PinType.NUMBER, "16").out("zahl", "Anzahl", PinType.NUMBER)
                .expr((c, n, o) -> "(function(d, r) return d and #d.getPlayers(r) or 0 end)(" + device(c, n, "geraet", "sensor_station") + ", " + c.in(n, "umkreis") + ")");
        lib.def("da_scan", "Blöcke suchen", Category.DATA, "Zählt Blöcke rund um die Sensor-Station (Umkreis bis 10), z. B. #c:ores für Erze")
                .in("geraet", "Sensor-Station", PinType.TEXT, "").in("umkreis", "Umkreis", PinType.NUMBER, "8").in("block", "Block", PinType.TEXT, "#c:ores")
                .out("zahl", "Anzahl", PinType.NUMBER)
                .expr((c, n, o) -> "(function(d, r, b) if not d then return 0 end while d.isScanning() do sleep(0.2) end local t, z = d.scan(r, b) return z or 0 end)("
                        + device(c, n, "geraet", "sensor_station") + ", " + c.in(n, "umkreis") + ", " + c.in(n, "block") + ")");

        lib.def("da_gps", "Position (GPS)", Category.DATA, "Wo steht dieser Computer? Braucht eine laufende GPS-Station. Genauigkeit: so viele Blöcke kann die Position danebenliegen")
                .out("empfang", "Signal da", PinType.BOOL).out("x", "X", PinType.NUMBER).out("y", "Y", PinType.NUMBER).out("z", "Z", PinType.NUMBER).out("genau", "Genauigkeit", PinType.NUMBER)
                .expr((c, n, o) -> o.equals("empfang") ? "(gps.locate() ~= nil)"
                        : "(function(i) local p = {gps.locate()} return p[1] and p[i] or 0 end)(" + (List.of("x", "y", "z", "genau").indexOf(o) + 1) + ")");

        lib.def("da_flow", "Stromfluss lesen", Category.DATA, "So viel Strom läuft durch den Stromzähler, in FE pro Tick. Gerät leer = erstes gefundenes")
                .in("geraet", "Stromzähler", PinType.TEXT, "").out("fluss", "FE/t", PinType.NUMBER)
                .expr((c, n, o) -> "(function(d) return d and d.getFlow() or 0 end)(" + device(c, n, "geraet", "power_meter") + ")");
        action(lib.def("ac_meter_limit", "Strom begrenzen", Category.ACTION, "So viel Strom lässt der Stromzähler höchstens durch. Gerät leer = erstes gefundenes")
                .execIn().in("geraet", "Stromzähler", PinType.TEXT, "").in("grenze", "FE/t", PinType.NUMBER, "100"), "power_meter",
                (c, n) -> "setLimit(math.max(0, math.floor(" + c.in(n, "grenze") + ")))");
        action(lib.def("ac_meter_on", "Strom schalten", Category.ACTION, "Lässt den Strom am Stromzähler durch oder sperrt ihn. Gerät leer = erstes gefundenes")
                .execIn().in("geraet", "Stromzähler", PinType.TEXT, "").in("an", "An", PinType.BOOL, "true"), "power_meter",
                (c, n) -> "setEnabled(" + c.in(n, "an") + ")");

        action(lib.def("ac_holo_text", "Hologramm: Text", Category.ACTION, "Schreibt Text in ein Hologramm. X und Z von -8 bis 8, Y von 0 (unten) bis 16. Gerät leer = erstes gefundenes")
                .execIn().in("geraet", "Hologramm", PinType.TEXT, "").in("text", "Text", PinType.VALUE, "Hallo").in("x", "X", PinType.NUMBER, "0").in("y", "Y", PinType.NUMBER, "8")
                .in("z", "Z", PinType.NUMBER, "0").in("groesse", "Größe", PinType.NUMBER, "2"), "hologram",
                (c, n) -> "text(" + spot(c, n) + ", tostring(" + c.in(n, "text") + "), nil, " + c.in(n, "groesse") + ")");
        action(lib.def("ac_holo_box", "Hologramm: Würfel", Category.ACTION, "Setzt einen Würfel in ein Hologramm, angegeben ist seine Mitte. Gerät leer = erstes gefundenes")
                .execIn().in("geraet", "Hologramm", PinType.TEXT, "").in("x", "X", PinType.NUMBER, "0").in("y", "Y", PinType.NUMBER, "8").in("z", "Z", PinType.NUMBER, "0")
                .in("groesse", "Größe", PinType.NUMBER, "6").in("voll", "Gefüllt", PinType.BOOL, "true"), "hologram",
                (c, n) -> "box(" + spot(c, n) + ", " + (c.in(n, "groesse") + ", ").repeat(3) + "nil, " + c.in(n, "voll") + ")");
        action(lib.def("ac_holo_ball", "Hologramm: Kugel", Category.ACTION, "Setzt eine Kugel in ein Hologramm. Gerät leer = erstes gefundenes")
                .execIn().in("geraet", "Hologramm", PinType.TEXT, "").in("x", "X", PinType.NUMBER, "0").in("y", "Y", PinType.NUMBER, "8").in("z", "Z", PinType.NUMBER, "0")
                .in("radius", "Radius", PinType.NUMBER, "5").in("voll", "Gefüllt", PinType.BOOL, "true"), "hologram",
                (c, n) -> "ball(" + spot(c, n) + ", " + c.in(n, "radius") + ", nil, " + c.in(n, "voll") + ")");
        action(lib.def("ac_holo_block", "Hologramm: Block", Category.ACTION, "Zeigt einen Minecraft-Block klein im Hologramm. Gerät leer = erstes gefundenes")
                .execIn().in("geraet", "Hologramm", PinType.TEXT, "").in("block", "Block", PinType.TEXT, "minecraft:grass_block").in("x", "X", PinType.NUMBER, "0").in("y", "Y", PinType.NUMBER, "8")
                .in("z", "Z", PinType.NUMBER, "0").in("groesse", "Größe", PinType.NUMBER, "6"), "hologram",
                (c, n) -> "block(" + spot(c, n) + ", " + c.in(n, "block") + ", " + c.in(n, "groesse") + ")");
        action(lib.def("ac_holo_clear", "Hologramm leeren", Category.ACTION, "Entfernt alles aus dem Hologramm. Gerät leer = erstes gefundenes")
                .execIn().in("geraet", "Hologramm", PinType.TEXT, ""), "hologram", (c, n) -> "clear()");
        action(lib.def("ac_holo_spin", "Hologramm drehen", Category.ACTION, "Grad je Sekunde, 0 = steht still. Gerät leer = erstes gefundenes")
                .execIn().in("geraet", "Hologramm", PinType.TEXT, "").in("grad", "Grad/s", PinType.NUMBER, "20"), "hologram", (c, n) -> "setSpin(" + c.in(n, "grad") + ")");

        counting(lib.def("ac_locker_give", "Items ins Inventar legen", Category.ACTION, "Aus dem Spieler-Lager in das Inventar des Besitzers. Er muss es freigegeben haben")
                .execIn().in("geraet", "Spieler-Lager", PinType.TEXT, "").in("item", "Gegenstand", PinType.TEXT, "minecraft:torch").in("anzahl", "Höchstens", PinType.NUMBER, "64"),
                "player_locker", (c, n) -> "isAvailable() and d.give(" + c.in(n, "item") + ", " + c.in(n, "anzahl") + ")");
        counting(lib.def("ac_locker_take", "Items aus dem Inventar holen", Category.ACTION, "Aus dem Inventar des Besitzers ins Spieler-Lager, die Schnellleiste bleibt verschont")
                .execIn().in("geraet", "Spieler-Lager", PinType.TEXT, "").in("item", "Gegenstand", PinType.TEXT, "minecraft:cobblestone").in("anzahl", "Höchstens", PinType.NUMBER, "64"),
                "player_locker", (c, n) -> "isAvailable() and d.take(" + c.in(n, "item") + ", " + c.in(n, "anzahl") + ")");

        counting(lib.def("ac_pipe_move", "Item-Pipe: verschicken", Category.ACTION, "Schickt Items durch die Pipe mit Mini-PC. * = irgendwoher oder dorthin, wo das Item schon liegt")
                .execIn().in("geraet", "Item-Pipe", PinType.TEXT, "").in("von", "Von", PinType.TEXT, "chest_1").in("nach", "Nach", PinType.TEXT, "*")
                .in("item", "Gegenstand", PinType.TEXT, "*").in("anzahl", "Höchstens", PinType.NUMBER, "64"), "item_pipe",
                (c, n) -> "move(" + c.in(n, "von") + ", " + c.in(n, "nach") + ", " + c.in(n, "item") + ", " + c.in(n, "anzahl") + ")");
        lib.def("da_pipe_count", "Item-Pipe: zählen", Category.DATA, "Zählt ein Item in allen Behältern an der Pipe mit Mini-PC. * = alles")
                .in("geraet", "Item-Pipe", PinType.TEXT, "").in("item", "Gegenstand", PinType.TEXT, "*").out("zahl", "Anzahl", PinType.NUMBER)
                .expr((c, n, o) -> "(function(d, i) return d and d.count(i) or 0 end)(" + device(c, n, "geraet", "item_pipe") + ", " + c.in(n, "item") + ")");

        lib.def("ac_rsline_set", "Redstoneleitung: schalten", Category.ACTION, "Schaltet einen Anschluss mit Mini-PC, die anderen bleiben, wie sie sind. * = alle")
                .execIn().in("geraet", "Redstoneleitung", PinType.TEXT, "").in("name", "Anschluss", PinType.TEXT, "crafter_1").in("an", "An", PinType.BOOL, "true").execOut("then", "")
                .gen((c, n) -> {
                    c.line("do local d = " + device(c, n, "geraet", "redstone_conduit") + " if d then d.setOutput(" + c.in(n, "name") + ", " + c.in(n, "an") + ") end end");
                    c.flow(n, "then");
                });
        lib.def("ac_rsline_pulse", "Redstoneleitung: Impuls", Category.ACTION, "Kurzes Signal an einem Anschluss mit Mini-PC, zum Beispiel für einen Crafter. * = alle")
                .execIn().in("geraet", "Redstoneleitung", PinType.TEXT, "").in("name", "Anschluss", PinType.TEXT, "crafter_1").in("sekunden", "Sekunden", PinType.NUMBER, "0.1").execOut("then", "")
                .gen((c, n) -> {
                    c.line("do local d = " + device(c, n, "geraet", "redstone_conduit") + " if d then d.pulse(" + c.in(n, "name") + ", " + c.in(n, "sekunden") + ") end end");
                    c.flow(n, "then");
                });
        lib.def("da_rsline_get", "Redstoneleitung: lesen", Category.DATA, "Liegt an diesem Anschluss mit Mini-PC ein Signal an?")
                .in("geraet", "Redstoneleitung", PinType.TEXT, "").in("name", "Anschluss", PinType.TEXT, "lever_1").out("an", "An", PinType.BOOL)
                .expr((c, n, o) -> "(function(d, a) return d ~= nil and d.getInput(a) end)(" + device(c, n, "geraet", "redstone_conduit") + ", " + c.in(n, "name") + ")");

        lib.def("da_plant", "Kraftwerk lesen", Category.DATA, "Wert eines Kraftwerks der Mod Powah, z. B. generation, temperature, fuel oder running")
                .in("geraet", "Kraftwerk", PinType.TEXT, "").in("wert", "Wert", PinType.TEXT, "generation").out("ergebnis", "Wert", PinType.VALUE)
                .expr((c, n, o) -> "(function(d, w) return d and d.getStatus()[w] end)(" + device(c, n, "geraet", "power_plant") + ", " + c.in(n, "wert") + ")");
        action(lib.def("ac_plant_on", "Kraftwerk schalten", Category.ACTION, "Schaltet ein Kraftwerk der Mod Powah ein oder aus. Gerät leer = erstes gefundenes")
                .execIn().in("geraet", "Kraftwerk", PinType.TEXT, "").in("an", "An", PinType.BOOL, "true"), "power_plant",
                (c, n) -> "setActive(" + c.in(n, "an") + ")");

        lib.def("ev_keycard", "Keycard gelesen", Category.EVENT, "Jemand hat eine Karte an einen gekoppelten Kartenleser gehalten")
                .event("keycard").execOut("then", "").out("nummer", "Nummer", PinType.NUMBER).out("spieler", "Spieler", PinType.TEXT).out("bekannt", "Bekannt", PinType.BOOL).out("gebunden", "Gebunden an", PinType.TEXT)
                .gen((c, n) -> {
                    c.line(c.var(n, "nummer") + ", " + c.var(n, "spieler") + ", " + c.var(n, "bekannt") + ", " + c.var(n, "gebunden") + " = args[1], args[3], args[4], args[6]");
                    c.flow(n, "then");
                });
        lib.def("ev_keypad", "Code eingegeben", Category.EVENT, "Jemand hat an einem gekoppelten Nummernpad einen Code eingegeben")
                .event("keypad").execOut("then", "").out("code", "Code", PinType.TEXT).out("spieler", "Spieler", PinType.TEXT).out("richtig", "Richtig", PinType.BOOL)
                .gen((c, n) -> {
                    c.line(c.var(n, "code") + ", " + c.var(n, "spieler") + ", " + c.var(n, "richtig") + " = args[1], args[2], args[3]");
                    c.flow(n, "then");
                });
        lib.def("ac_door_open", "Tür öffnen", Category.ACTION, "Öffnet die Tür am Kartenleser oder Nummernpad. Gerät leer = erstes gefundenes")
                .execIn().in("geraet", "Türschloss", PinType.TEXT, "").in("sekunden", "Sekunden", PinType.NUMBER, "3").execOut("then", "").gen((c, n) -> {
                    c.line("do local d = " + device(c, n, "geraet", "card_reader") + " or " + device(c, n, "geraet", "keypad") + " if d then d.open(" + c.in(n, "sekunden") + ") end end");
                    c.flow(n, "then");
                });
        lib.def("ac_door_deny", "Tür ablehnen", Category.ACTION, "Lässt Kartenleser oder Nummernpad rot leuchten und brummen. Gerät leer = erstes gefundenes")
                .execIn().in("geraet", "Türschloss", PinType.TEXT, "").execOut("then", "").gen((c, n) -> {
                    c.line("do local d = " + device(c, n, "geraet", "card_reader") + " or " + device(c, n, "geraet", "keypad") + " if d then d.deny() end end");
                    c.flow(n, "then");
                });
    }
}
