package de.marcel1853.crazypc.blueprint;

import static de.marcel1853.crazypc.Lang.tr;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Übersetzt einen Blueprint in ein Lua-Programm.
 * Das Ergebnis ist zugleich Programm (Ereignisschleife) und Modul: über require("name")
 * geladen, liefert es nur die Tabelle mit den exportierten Funktionen.
 */
public final class LuaCompiler {
    private LuaCompiler() {
    }

    public record Result(String lua, List<String> warnings) {
    }

    /** Zustand beim Erzeugen; wird an die Code-Erzeuger der Bausteine gereicht. */
    public static final class Ctx {
        final Graph g;
        private final StringBuilder sb = new StringBuilder();
        private int indent;
        private final Set<Integer> onPath = new HashSet<>(), exprPath = new HashSet<>();
        final Set<Integer> reached = new HashSet<>();
        final List<String> warnings = new ArrayList<>();
        boolean sawReturn;
        /** Führen Abläufe oder Werte immer wieder zusammen, verdoppelt sich der Code mit jedem Baustein. */
        private static final int MAX_CODE = 200_000, MAX_VALUES = 20_000;
        private int values;

        Ctx(Graph g) {
            this.g = g;
        }

        /** Eine Zeile mit aktueller Einrückung. */
        public void line(String s) {
            sb.append("  ".repeat(indent)).append(s).append('\n');
        }

        public void indent(Runnable body) {
            indent++;
            body.run();
            indent--;
        }

        /** Variable, in der ein Ablauf-Baustein einen Ausgangswert ablegt. */
        public String var(Node n, String pin) {
            return "V.n" + n.id + "_" + pin;
        }

        /** Lua-Ausdruck für einen Werteingang: verbundener Baustein oder eingetragener Wert. */
        public String in(Node n, String pinKey) {
            NodeDef.Pin pin = n.def.input(n, pinKey);
            if (pin == null) return "nil";
            Graph.Link l = g.linkInto(n, pinKey);
            if (l == null) return literal(pin.type(), n.inputValue(pin));
            Node from = g.node(l.fromNode());
            if (from == null) return "nil";
            if (!from.def.isPure()) return var(from, l.fromPin());
            if (++values > MAX_VALUES || sb.length() > MAX_CODE) return tooBig("nil");
            if (!exprPath.add(from.id)) {
                warn(tr("Werte-Bausteine im Kreis verbunden"));
                return "nil";
            }
            String e = from.def.expr.expr(this, from, l.fromPin());
            exprPath.remove(from.id);
            return e;
        }

        /** Setzt den Ablauf am Ausgang pin fort. */
        public void flow(Node n, String pin) {
            chain(g.next(n, pin));
        }

        void chain(Node n) {
            if (n == null) return;
            if (n.def.isEvent() || n.def.isPure()) return;
            if (sb.length() > MAX_CODE) {
                tooBig("");
                return;
            }
            if (!onPath.add(n.id)) {
                line(tr("-- (Ablauf führt im Kreis zurück – hier abgebrochen)"));
                warn(tr("Ein Ablauf führt im Kreis zurück; nutze „Wiederholen“ für Schleifen"));
                return;
            }
            reached.add(n.id);
            if (n.def.statement == null) {
                line(tr("-- unbekannter Baustein: ") + n.def.id);
                warn(tr("Unbekannter Baustein „") + n.def.title() + "“");
            } else {
                n.def.statement.emit(this, n);
            }
            onPath.remove(n.id);
        }

        private String tooBig(String instead) {
            warn(tr("Der Blueprint wird zu groß und ist unvollständig – lege wiederholte Teile in eigene Funktionen"));
            return instead;
        }

        public void warn(String w) {
            if (!warnings.contains(w)) warnings.add(w);
        }

        public void markReturn() {
            sawReturn = true;
        }

        public String literal(NodeDef.PinType type, String v) {
            String t = v == null ? "" : v.trim();
            switch (type) {
                case NUMBER -> {
                    return num(t);
                }
                case BOOL -> {
                    return switch (t.toLowerCase()) {
                        case "true", "wahr", "ja", "an", "1" -> "true";
                        default -> "false";
                    };
                }
                case TEXT -> {
                    return str(v == null ? "" : v);
                }
                default -> {
                    if (t.isEmpty() || t.equals("nil")) return "nil";
                    if (t.equals("true") || t.equals("false")) return t;
                    if (t.matches("-?\\d+(\\.\\d+)?")) return t;
                    return str(v);
                }
            }
        }

        public String num(String t) {
            String s = t.trim().replace(',', '.');
            if (s.matches("-?\\d+(\\.\\d+)?")) return s;
            if (!s.isEmpty()) warn(tr("„") + t + tr("“ ist keine Zahl – 0 wird benutzt"));
            return "0";
        }

        public static String str(String s) {
            StringBuilder b = new StringBuilder("\"");
            for (char c : s.toCharArray()) {
                switch (c) {
                    case '\\' -> b.append("\\\\");
                    case '"' -> b.append("\\\"");
                    case '\n' -> b.append("\\n");
                    case '\r' -> {
                    }
                    default -> b.append(c);
                }
            }
            return b.append('"').toString();
        }

        private static final Set<String> KEYWORDS = Set.of("and", "break", "do", "else", "elseif", "end", "false", "for", "function", "goto", "if", "in",
                "local", "nil", "not", "or", "repeat", "return", "then", "true", "until", "while");

        /** Macht aus einem beliebigen Namen einen gültigen Lua-Bezeichner. */
        public static String ident(String s) {
            String r = s.trim().replaceAll("[^A-Za-z0-9_]", "_");
            if (r.isEmpty() || Character.isDigit(r.charAt(0))) r = "_" + r;
            return KEYWORDS.contains(r) ? r + "_" : r;
        }
    }

    public static Result compile(Graph g, String name) {
        Ctx c = new Ctx(g);
        c.line(tr("-- Erzeugt von CrazyOS Blueprint aus „") + name + tr(".bp“."));
        c.line(tr("-- Nicht von Hand ändern: Die Datei wird beim Speichern des Blueprints überschrieben."));
        c.line(tr("-- Als Modul nutzbar: local bp = require(\"") + name + "\")");
        c.line("local M = {}");
        c.line(tr("local V = {}      -- Werte zwischen Bausteinen"));
        c.line(tr("local vars = {}   -- Variablen"));
        c.line("local handlers, starts, intervals = {}, {}, {}");
        c.line("local function on(event, fn)");
        c.line("  handlers[event] = handlers[event] or {}");
        c.line("  table.insert(handlers[event], fn)");
        c.line("end");

        boolean ui = g.nodes().stream().anyMatch(n -> n.def.category == NodeDef.Category.UI);
        if (ui) uiHelpers(c);
        boolean anyLoop = false;
        for (Node n : g.nodes()) {
            if (!n.def.isEvent() || n.def.setup != null) continue;
            c.reached.add(n.id);
            // Ereignis ohne angeschlossenen Ablauf: nichts erzeugen (hält das Programm sonst unnötig am Laufen)
            if (!n.def.id.equals("ev_function") && !c.g.hasLinkFrom(n, "then")) {
                c.warn(tr("„") + n.def.title() + tr("“ ist mit nichts verbunden"));
                continue;
            }
            c.line("");
            switch (n.def.id) {
                case "ev_function" -> emitFunction(c, n);
                case "ev_start" -> {
                    c.line("table.insert(starts, function()");
                    c.indent(() -> n.def.statement.emit(c, n));
                    c.line("end)");
                }
                case "ev_timer" -> {
                    anyLoop = true;
                    c.line("table.insert(intervals, {seconds = " + c.num(n.param("sekunden")) + ", fn = function()");
                    c.indent(() -> n.def.statement.emit(c, n));
                    c.line("end})");
                }
                default -> {
                    anyLoop = true;
                    String ev = n.def.event != null ? n.def.event : n.param("name");
                    c.line("on(" + Ctx.str(ev) + ", function(...)");
                    c.indent(() -> {
                        c.line("local args = {...}");
                        n.def.statement.emit(c, n);
                    });
                    c.line("end)");
                }
            }
        }

        c.line("");
        c.line(tr("-- Über require geladen: nur die Funktionen liefern, nichts starten"));
        c.line("if package and package.requiring then return M end");
        c.line("");
        if (ui) uiSetup(c);
        c.line("for _, fn in ipairs(starts) do fn() end");
        if (ui) {
            c.line("app:run()");
        } else if (anyLoop) {
            c.line("local timerFor = {}");
            c.line("local function start(it)");
            c.line("  timerFor[os.startTimer(it.seconds)] = it");
            c.line("  it.due = os.clock() + it.seconds");
            c.line("end");
            c.line("local function run(id)");
            c.line("  local it = timerFor[id]");
            c.line("  timerFor[id] = nil");
            c.line("  start(it)");
            c.line("  it.fn()");
            c.line("end");
            c.line("for _, it in ipairs(intervals) do start(it) end");
            c.line("while true do");
            c.line(tr("  -- Zeitgeber, die abgelaufen sind, während ein anderer Ablauf gewartet hat"));
            c.line("  local late");
            c.line("  for id, it in pairs(timerFor) do");
            c.line("    if it.due < os.clock() and (not late or it.due < timerFor[late].due) then late = id end");
            c.line("  end");
            c.line("  if late then os.queueEvent(\"late\") end");
            c.line("  local ev = table.pack(os.pullEvent())");
            c.line("  if ev[1] == \"timer\" and timerFor[ev[2]] then run(ev[2]) end");
            c.line("  for _, fn in ipairs(handlers[ev[1]] or {}) do fn(table.unpack(ev, 2, ev.n)) end");
            c.line("  if late and timerFor[late] then run(late) end");
            c.line("end");
        }
        c.line("return M");

        int unused = 0;
        for (Node n : g.nodes()) if (!n.def.isPure() && !c.reached.contains(n.id)) unused++;
        if (unused > 0) c.warn(unused + (unused == 1 ? tr(" Baustein wird") : tr(" Bausteine werden")) + tr(" nie erreicht (kein Ereignis davor)"));
        boolean hasEvent = false;
        for (Node n : g.nodes()) if (n.def.isEvent()) hasEvent = true;
        if (!hasEvent && !g.nodes().isEmpty()) c.warn(tr("Kein Ereignis-Baustein – füge z. B. „Beim Start“ hinzu"));
        return new Result(c.sb.toString(), c.warnings);
    }

    /** Hilfen für Bausteine der Oberfläche: W = Bausteine nach Namen. */
    private static void uiHelpers(Ctx c) {
        c.line("local app");
        c.line(tr("local W = {}      -- Bausteine der Oberfläche"));
        c.line("local function put(name, values) if W[name] then W[name]:set(values) end end");
        c.line("local function at(window) return W[window] or app end");
        c.line("local function split(text)");
        c.line("  local list = {}");
        c.line("  for s in tostring(text):gmatch(\"[^,]+\") do list[#list + 1] = (s:gsub(\"^%s+\", \"\"):gsub(\"%s+$\", \"\")) end");
        c.line("  return list");
        c.line("end");
    }

    /** Oberfläche anlegen; Zeitgeber und Ereignisse laufen dann über app:run(). */
    private static void uiSetup(Ctx c) {
        String monitor = "", scale = "1";
        for (Node n : c.g.nodes()) {
            if (!n.def.id.equals("ui_screen")) continue;
            monitor = n.param("monitor").trim();
            scale = c.num(n.param("schrift"));
        }
        if (!monitor.isEmpty()) c.line("peripheral.call(" + Ctx.str(monitor) + ", \"setTextScale\", " + scale + ")");
        c.line("app = require(\"ui\").new(" + (monitor.isEmpty() ? "" : Ctx.str(monitor)) + ")");
        Set<String> names = new HashSet<>();
        // Fenster zuerst, damit die Bausteine darin sie finden
        List<Node> order = new ArrayList<>(c.g.nodes().stream().filter(n -> n.def.setup != null).toList());
        order.sort(java.util.Comparator.comparing(n -> !n.def.id.equals("ui_window")));
        Set<String> windows = new HashSet<>();
        for (Node n : order) {
            c.reached.add(n.id);
            if (!n.def.id.equals("ui_screen") && !names.add(n.param("name"))) {
                c.warn(tr("Der Name „") + n.param("name") + tr("“ ist doppelt – gib jedem Baustein der Oberfläche einen eigenen"));
            }
            if (n.def.id.equals("ui_window")) windows.add(n.param("name"));
            else if (!n.def.id.equals("ui_screen") && !UiNodes.inside(n).isEmpty() && !windows.contains(UiNodes.inside(n))) {
                c.warn(tr("Das Fenster „") + UiNodes.inside(n) + tr("“ gibt es nicht – „") + n.param("name") + tr("“ liegt auf der Hauptfläche"));
            }
            n.def.setup.emit(c, n);
        }
        c.line("for _, it in ipairs(intervals) do app:every(it.seconds, it.fn) end");
        c.line("for event, list in pairs(handlers) do");
        c.line("  for _, fn in ipairs(list) do app:on(event, fn) end");
        c.line("end");
        c.line("app:draw()");
    }

    /** Exportierte Funktion mit --@node-Markierung, damit sie in anderen Blueprints als Baustein erscheint. */
    private static void emitFunction(Ctx c, Node n) {
        String fn = Ctx.ident(n.param("name"));
        List<String> params = NodeLibrary.functionParams(n);
        // Funktionskörper vorab erzeugen, um zu wissen, ob es eine Rückgabe gibt
        Ctx body = new Ctx(c.g);
        body.indent = 1;
        n.def.statement.emit(body, n);
        c.reached.addAll(body.reached);
        c.warnings.addAll(body.warnings.stream().filter(w -> !c.warnings.contains(w)).toList());
        String title = n.param("titel").isBlank() ? fn : n.param("titel");
        c.line("--@node " + title.replace("\n", " "));
        String desc = n.param("beschreibung");
        if (!desc.isBlank()) c.line("--@desc " + desc.replace("\n", " "));
        for (String p : params) c.line("--@param " + p);
        if (body.sawReturn) c.line("--@return ergebnis");
        c.line("function M." + fn + "(" + String.join(", ", params) + ")");
        c.sb.append(body.sb);
        c.line("end");
    }
}
