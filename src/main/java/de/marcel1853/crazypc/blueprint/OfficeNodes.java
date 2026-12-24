package de.marcel1853.crazypc.blueprint;

import de.marcel1853.crazypc.blueprint.NodeDef.Category;
import de.marcel1853.crazypc.blueprint.NodeDef.PinType;

import static de.marcel1853.crazypc.blueprint.BlockNodes.device;

/** Bausteine für Drucker, Telefon und Rechen-Beschleuniger. */
final class OfficeNodes {
    private OfficeNodes() {
    }

    private interface Call {
        String lua(LuaCompiler.Ctx c, Node n);
    }

    private static void action(NodeDef d, String type, Call call) {
        d.execOut("then", "").gen((c, n) -> {
            c.line("do local d = " + device(c, n, "geraet", type) + " if d then " + call.lua(c, n) + " end end");
            c.flow(n, "then");
        });
    }

    /** Ereignis, das zwei Werte liefert. */
    private static void event(NodeDef d, String a, String b) {
        d.gen((c, n) -> {
            c.line(c.var(n, a) + ", " + c.var(n, b) + " = args[1], args[2]");
            c.flow(n, "then");
        });
    }

    static void add(NodeLibrary lib) {
        action(lib.def("ac_print_text", "Text drucken", Category.ACTION, "Druckt einen Text, lange Texte auf mehrere Seiten. Gerät leer = erstes gefundenes")
                .execIn().in("geraet", "Drucker", PinType.TEXT, "").in("text", "Text", PinType.VALUE, "Hallo").in("titel", "Titel", PinType.TEXT, "Text"), "printer",
                (c, n) -> "d.printText(tostring(" + c.in(n, "text") + "), " + c.in(n, "titel") + ")");
        action(lib.def("ac_print_image", "Bild drucken", Category.ACTION, "Druckt ein Bild aus der App Malen (.img). Gerät leer = erstes gefundenes")
                .execIn().in("geraet", "Drucker", PinType.TEXT, "").in("datei", "Datei", PinType.TEXT, "bild.img"), "printer",
                (c, n) -> "local b = image.load(" + c.in(n, "datei") + ") if b then d.printImage(b) end");
        action(lib.def("ac_fax", "Text faxen", Category.ACTION, "Schickt einen Text an die Faxnummer eines anderen Druckers. Gerät leer = erstes gefundenes")
                .execIn().in("geraet", "Drucker", PinType.TEXT, "").in("nummer", "Nummer", PinType.NUMBER, "100").in("text", "Text", PinType.VALUE, "Hallo"), "printer",
                (c, n) -> "d.fax(" + c.in(n, "nummer") + ", tostring(" + c.in(n, "text") + "))");
        event(lib.def("ev_fax", "Fax angekommen", Category.EVENT, "Ein angeschlossener Drucker hat ein Fax bekommen")
                .event("fax").execOut("then", "").out("nummer", "Von", PinType.NUMBER).out("titel", "Titel", PinType.TEXT), "nummer", "titel");

        event(lib.def("ev_phone", "Telefon klingelt", Category.EVENT, "Ein angeschlossenes Telefon klingelt")
                .event("phone_ring").execOut("then", "").out("nummer", "Nummer", PinType.NUMBER).out("name", "Name", PinType.TEXT), "nummer", "name");
        event(lib.def("ev_phone_text", "Text am Telefon", Category.EVENT, "Der Anrufer hat etwas geschrieben (nur wenn dein Programm abgenommen hat)")
                .event("phone_message").execOut("then", "").out("text", "Text", PinType.TEXT).out("name", "Name", PinType.TEXT), "text", "name");
        action(lib.def("ac_phone_answer", "Telefon: abnehmen", Category.ACTION, "Nimmt ab und sagt einen Text, z. B. als Anrufbeantworter. Gerät leer = erstes gefundenes")
                .execIn().in("geraet", "Telefon", PinType.TEXT, "").in("text", "Text", PinType.VALUE, "Hallo"), "phone",
                (c, n) -> "d.answer() d.say(tostring(" + c.in(n, "text") + "))");

        lib.def("da_hash", "Prüfsumme", Category.DATA, "SHA-256 eines Textes mit dem Rechen-Beschleuniger. Gerät leer = erstes gefundenes")
                .in("geraet", "Rechen-Beschleuniger", PinType.TEXT, "").in("text", "Text", PinType.VALUE, "").out("summe", "Prüfsumme", PinType.TEXT)
                .expr((c, n, o) -> "(function(d, t) return d and d.hash(tostring(t)) or \"\" end)(" + device(c, n, "geraet", "accelerator") + ", " + c.in(n, "text") + ")");
        lib.def("da_encrypt", "Verschlüsseln", Category.DATA, "Verschlüsselt einen Text mit dem Rechen-Beschleuniger. Gerät leer = erstes gefundenes")
                .in("geraet", "Rechen-Beschleuniger", PinType.TEXT, "").in("text", "Text", PinType.VALUE, "").in("key", "Schlüssel", PinType.TEXT, "geheim").out("daten", "Text", PinType.TEXT)
                .expr((c, n, o) -> "(function(d, t, k) return d and d.encrypt(tostring(t), k) or \"\" end)(" + device(c, n, "geraet", "accelerator") + ", " + c.in(n, "text") + ", " + c.in(n, "key") + ")");
        lib.def("da_decrypt", "Entschlüsseln", Category.DATA, "Macht verschlüsselten Text wieder lesbar; bei falschem Schlüssel leer")
                .in("geraet", "Rechen-Beschleuniger", PinType.TEXT, "").in("text", "Text", PinType.VALUE, "").in("key", "Schlüssel", PinType.TEXT, "geheim").out("klartext", "Text", PinType.TEXT)
                .expr((c, n, o) -> "(function(d, t, k) return d and d.decrypt(tostring(t), k) or \"\" end)(" + device(c, n, "geraet", "accelerator") + ", " + c.in(n, "text") + ", " + c.in(n, "key") + ")");
    }
}
