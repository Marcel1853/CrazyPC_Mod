package de.marcel1853.crazypc.blueprint;

import de.marcel1853.crazypc.blueprint.NodeDef.Category;
import de.marcel1853.crazypc.blueprint.NodeDef.ParamKind;
import de.marcel1853.crazypc.blueprint.NodeDef.PinType;

import java.util.List;

import static de.marcel1853.crazypc.blueprint.LuaCompiler.Ctx.str;

/** Bausteine für Oberflächen (Lua-Sammlung ui) und Musik. Im erzeugten Code: app = Oberfläche, W[name] = Baustein. */
final class UiNodes {
    private UiNodes() {
    }

    static void add(NodeLibrary lib) {
        lib.def("ui_screen", "Oberfläche: Bildschirm", Category.UI, "Wo die Oberfläche erscheint: leer = eigener Bildschirm, sonst Seite oder Name eines erweiterten Monitors")
                .param("monitor", "Monitor", ParamKind.TEXT, "").param("schrift", "Schriftgröße", ParamKind.NUMBER, "1")
                .setup((c, n) -> { });
        text(place(lib.def("ui_window", "Fenster", Category.UI, "Fenster zum Verschieben; Bausteine kommen hinein, wenn bei ihnen unter „Im Fenster“ sein Name steht. "
                        + "Öffnen und schließen mit „Zeigen / Verstecken“, Titel ändern mit „Text ändern“"), "fenster", "26", "8"), "Einstellungen")
                .param("anfang", "Am Anfang", ParamKind.CHOICE, "offen", "offen", "zu").execOut("then", "Geschlossen")
                .setup((c, n) -> make(c, n, "window", "onClose", "", "title = " + str(n.param("text")), "hidden = " + n.param("anfang").equals("zu")));

        text(widget(lib, "ui_button", "Knopf", "Läuft weiter, wenn jemand auf den Knopf klickt", "knopf", "0", "3"), "Los")
                .execOut("then", "Geklickt").out("spieler", "Spieler", PinType.TEXT)
                .setup((c, n) -> make(c, n, "button", "onClick", "spieler", "text = " + str(n.param("text"))));
        text(widget(lib, "ui_switch", "Schalter", "An oder aus; läuft beim Umschalten weiter", "schalter", "0", "1"), "Licht")
                .param("an", "Am Anfang", ParamKind.CHOICE, "aus", "aus", "an")
                .execOut("then", "Geändert").out("wert", "An", PinType.BOOL)
                .setup((c, n) -> make(c, n, "switch", "onChange", "wert", "text = " + str(n.param("text")), "value = " + n.param("an").equals("an")));
        range(text(widget(lib, "ui_knob", "Drehregler", "Drehen mit der Maus oder dem Mausrad", "regler", "9", "5"), "Bass"))
                .setup((c, n) -> make(c, n, "knob", "onChange", "wert", "text = " + str(n.param("text")), values(c, n)));
        range(widget(lib, "ui_slider", "Schieber", "Waagerecht oder senkrecht ziehen", "schieber", "20", "1")
                .param("richtung", "Richtung", ParamKind.CHOICE, "waagerecht", "waagerecht", "senkrecht"))
                .setup((c, n) -> make(c, n, "slider", "onChange", "wert", "vertical = " + n.param("richtung").equals("senkrecht"), values(c, n)));
        widget(lib, "ui_list", "Liste", "Einträge mit Komma trennen; läuft beim Auswählen weiter", "liste", "20", "6")
                .param("eintraege", "Einträge", ParamKind.TEXT, "Eins, Zwei, Drei")
                .execOut("then", "Ausgewählt").out("nummer", "Nummer", PinType.NUMBER).out("text", "Text", PinType.TEXT)
                .setup((c, n) -> make(c, n, "list", "onSelect", "nummer, text", "items = split(" + str(n.param("eintraege")) + ")"));
        widget(lib, "ui_input", "Eingabefeld", "Läuft weiter, wenn Enter gedrückt wird", "eingabe", "20", "1")
                .param("hinweis", "Hinweis", ParamKind.TEXT, "Text eingeben")
                .execOut("then", "Enter").out("text", "Text", PinType.TEXT)
                .setup((c, n) -> make(c, n, "input", "onEnter", "text", "hint = " + str(n.param("hinweis"))));
        text(widget(lib, "ui_label", "Beschriftung", "Text auf der Oberfläche; ändern mit „Text ändern“", "text1", "20", "1"), "Hallo")
                .setup((c, n) -> make(c, n, "label", null, "", "text = " + str(n.param("text"))));
        widget(lib, "ui_progress", "Fortschrittsbalken", "Balken von 0 bis 100; ändern mit „Wert setzen“", "balken", "20", "1")
                .setup((c, n) -> make(c, n, "progress", null, "", "max = 100"));

        named(lib, "ui_text", "Text ändern", "Ändert den Text einer Beschriftung, eines Knopfs oder Eingabefelds", "text1")
                .in("text", "Text", PinType.VALUE, "Hallo").gen((c, n) -> put(c, n, "text = tostring(" + c.in(n, "text") + ")"));
        named(lib, "ui_value", "Wert setzen", "Stellt Schalter, Regler, Schieber oder Balken", "balken")
                .in("wert", "Wert", PinType.VALUE, "50").gen((c, n) -> put(c, n, "value = " + c.in(n, "wert")));
        named(lib, "ui_items", "Liste füllen", "Neue Einträge für eine Liste, mit Komma getrennt", "liste")
                .in("eintraege", "Einträge", PinType.VALUE, "Eins, Zwei").gen((c, n) -> put(c, n, "items = split(" + c.in(n, "eintraege") + "), first = 1"));
        named(lib, "ui_show", "Zeigen / Verstecken", "Blendet einen Baustein ein oder aus", "knopf")
                .in("an", "Sichtbar", PinType.BOOL, "true").gen((c, n) -> put(c, n, "hidden = not " + c.in(n, "an")));
        lib.def("ui_quit", "Oberfläche beenden", Category.UI, "Räumt den Bildschirm auf und beendet das Programm")
                .execIn().gen((c, n) -> c.line("app:stop()"));
        lib.def("ui_get", "Baustein lesen", Category.UI, "Wert, Text oder ausgewählte Nummer eines Bausteins")
                .param("name", "Name", ParamKind.NAME, "regler").param("was", "Was", ParamKind.CHOICE, "Wert", "Wert", "Text", "Auswahl")
                .out("wert", "Wert", PinType.VALUE)
                .expr((c, n, o) -> "(W[" + str(n.param("name")) + "] or {})." + switch (n.param("was")) {
                    case "Text" -> "text";
                    case "Auswahl" -> "selected";
                    default -> "value";
                });
        music(lib);
    }

    private static void music(NodeLibrary lib) {
        lib.def("ev_music_end", "Lied zu Ende", Category.EVENT, "Ein Lied ist fertig gespielt").event("music_end")
                .execOut("then", "").out("datei", "Datei", PinType.TEXT)
                .gen((c, n) -> {
                    c.line(c.var(n, "datei") + " = args[1]");
                    c.flow(n, "then");
                });
        lib.def("mu_play", "Musik abspielen", Category.ACTION, "Spielt eine Musikdatei (braucht eine Soundkarte)")
                .execIn().in("datei", "Datei", PinType.TEXT, "/musik/lied.mp3").execOut("then", "").out("ok", "Klappt", PinType.BOOL)
                .gen((c, n) -> {
                    c.line(c.var(n, "ok") + " = music.play(" + c.in(n, "datei") + ")");
                    c.flow(n, "then");
                });
        lib.def("mu_control", "Musik steuern", Category.ACTION, "Pause, weiter oder Stopp")
                .param("was", "Was", ParamKind.CHOICE, "Pause", "Pause", "Weiter", "Stopp").execIn().execOut("then", "")
                .gen((c, n) -> {
                    c.line("music." + switch (n.param("was")) {
                        case "Weiter" -> "resume";
                        case "Stopp" -> "stop";
                        default -> "pause";
                    } + "()");
                    c.flow(n, "then");
                });
        lib.def("mu_tone", "Musik: Klang", Category.ACTION, "Lautstärke, Bass oder Höhen von 0 bis 100 (Bass und Höhen: 50 = neutral)")
                .param("was", "Was", ParamKind.CHOICE, "Lautstärke", "Lautstärke", "Bass", "Höhen")
                .execIn().in("wert", "Wert", PinType.NUMBER, "50").execOut("then", "")
                .gen((c, n) -> {
                    c.line("music.set" + switch (n.param("was")) {
                        case "Bass" -> "Bass";
                        case "Höhen" -> "Treble";
                        default -> "Volume";
                    } + "(" + c.in(n, "wert") + ")");
                    c.flow(n, "then");
                });
        lib.def("mu_send", "Musik senden", Category.ACTION, "Sendet die Musik auf einer Frequenz (1–99, braucht ein Funkgerät)")
                .execIn().in("an", "An", PinType.BOOL, "true").in("frequenz", "Frequenz", PinType.NUMBER, "42").execOut("then", "")
                .gen((c, n) -> {
                    c.line("music.broadcast(" + c.in(n, "an") + " and " + c.in(n, "frequenz") + " or nil)");
                    c.flow(n, "then");
                });
        lib.def("da_music", "Musik lesen", Category.DATA, "Was gerade läuft; Zeiten in Sekunden")
                .param("was", "Was", ParamKind.CHOICE, "Titel", "Titel", "Läuft", "Position", "Länge").out("wert", "Wert", PinType.VALUE)
                .expr((c, n, o) -> "music.getState()." + switch (n.param("was")) {
                    case "Läuft" -> "playing";
                    case "Position" -> "position";
                    case "Länge" -> "length";
                    default -> "title";
                });
    }

    // ---------------- Bauhilfen ----------------

    private static NodeDef widget(NodeLibrary lib, String id, String title, String desc, String name, String w, String h) {
        return place(lib.def(id, title, Category.UI, desc), name, w, h).param("fenster", "Im Fenster (leer = keins)", ParamKind.TEXT, "");
    }

    private static NodeDef place(NodeDef d, String name, String w, String h) {
        return d.param("name", "Name", ParamKind.NAME, name)
                .param("x", "Spalte", ParamKind.NUMBER, "2").param("y", "Zeile", ParamKind.NUMBER, "2")
                .param("breite", "Breite (0 = passend)", ParamKind.NUMBER, w).param("hoehe", "Höhe", ParamKind.NUMBER, h);
    }

    private static NodeDef text(NodeDef d, String text) {
        return d.param("text", "Text", ParamKind.TEXT, text);
    }

    private static NodeDef range(NodeDef d) {
        return d.param("min", "Kleinster", ParamKind.NUMBER, "0").param("max", "Größter", ParamKind.NUMBER, "100")
                .param("wert", "Am Anfang", ParamKind.NUMBER, "50").execOut("then", "Geändert").out("wert", "Wert", PinType.NUMBER);
    }

    private static String values(LuaCompiler.Ctx c, Node n) {
        return "min = " + c.num(n.param("min")) + ", max = " + c.num(n.param("max")) + ", value = " + c.num(n.param("wert"));
    }

    private static NodeDef named(NodeLibrary lib, String id, String title, String desc, String name) {
        return lib.def(id, title, Category.UI, desc).param("name", "Name", ParamKind.NAME, name).execIn().execOut("then", "");
    }

    private static void put(LuaCompiler.Ctx c, Node n, String values) {
        c.line("put(" + str(n.param("name")) + ", {" + values + "})");
        c.flow(n, "then");
    }

    /** Name des Fensters, in dem ein Baustein liegt; leer = Hauptfläche. */
    static String inside(Node n) {
        return n.def.id.equals("ui_window") ? "" : n.param("fenster").trim();
    }

    /** Baustein anlegen; outs = Ausgänge in der Reihenfolge, in der ui sie an callback übergibt. */
    private static void make(LuaCompiler.Ctx c, Node n, String kind, String callback, String outs, String... fields) {
        String w = c.num(n.param("breite"));
        String head = "W[" + str(n.param("name")) + "] = " + (kind.equals("window") || inside(n).isEmpty() ? "app" : "at(" + str(inside(n)) + ")") + ":" + kind + "{x = " + c.num(n.param("x")) + ", y = " + c.num(n.param("y"))
                + (w.equals("0") ? "" : ", w = " + w) + ", h = " + c.num(n.param("hoehe")) + ", " + String.join(", ", fields);
        if (callback == null || !c.g.hasLinkFrom(n, "then")) {
            c.line(head + "}");
            return;
        }
        List<String> names = outs.isEmpty() ? List.of() : List.of(outs.split(", "));
        c.line(head + ", " + callback + " = function(_" + (outs.isEmpty() ? "" : ", " + outs) + ")");
        c.indent(() -> {
            for (String o : names) c.line(c.var(n, o) + " = " + o);
            c.flow(n, "then");
        });
        c.line("end}");
    }
}
