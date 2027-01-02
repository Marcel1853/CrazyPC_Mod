package de.marcel1853.crazypc.blueprint;

import de.marcel1853.crazypc.blueprint.NodeDef.Category;
import de.marcel1853.crazypc.blueprint.NodeDef.PinType;

/** Bausteine für Text und Programme aus dem Internet (Pastebin, GitHub). */
final class WebNodes {
    private WebNodes() {
    }

    static void add(NodeLibrary lib) {
        lib.def("da_web_text", "Text aus dem Internet", Category.DATA, "Lädt Text von Pastebin oder GitHub. Klappt es nicht, ist der Text leer")
                .in("adresse", "Adresse", PinType.TEXT, "nutzer/projekt/datei.txt").out("text", "Text", PinType.TEXT)
                .expr((c, n, o) -> "(function(a) local h = http.get(a) return h and h.readAll() or \"\" end)(" + c.in(n, "adresse") + ")");
        lib.def("ac_web_save", "Datei aus dem Internet", Category.ACTION, "Lädt eine Datei von Pastebin oder GitHub und speichert sie (überschreibt)")
                .execIn().in("adresse", "Adresse", PinType.TEXT, "nutzer/projekt/datei.lua").in("datei", "Datei", PinType.TEXT, "datei.lua").execOut("then", "")
                .gen((c, n) -> {
                    c.line("do local h, e = http.get(" + c.in(n, "adresse") + ") if h then local f, e2 = fs.open(" + c.in(n, "datei")
                            + ", \"w\") if f then f.write(h.readAll() or \"\") f.close() else printError(e2) end else printError(e) end end");
                    c.flow(n, "then");
                });
        lib.def("da_web_ask", "Internetseite fragen", Category.DATA, "Ruft eine beliebige Internetseite ab, wenn du das auf diesem Server darfst. Klappt es nicht, ist der Text leer")
                .in("adresse", "Adresse", PinType.TEXT, "https://").out("text", "Text", PinType.TEXT)
                .expr((c, n, o) -> "(function(a) local r = web.get(a) return r and r.text or \"\" end)(" + c.in(n, "adresse") + ")");
        lib.def("ac_web_send", "Ins Internet senden", Category.ACTION, "Schickt Daten an eine Internetseite und wartet auf die Antwort. Tabellen werden zu JSON")
                .execIn().in("adresse", "Adresse", PinType.TEXT, "https://").in("daten", "Daten", PinType.VALUE, "").execOut("then", "")
                .gen((c, n) -> {
                    c.line("do local r, e = web.send(" + c.in(n, "adresse") + ", " + c.in(n, "daten") + ") if not r then printError(e) end end");
                    c.flow(n, "then");
                });
    }
}
