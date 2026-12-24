package de.marcel1853.crazypc.client.os;

import static de.marcel1853.crazypc.Lang.tr;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Sucht passende Vorschläge zur Cursorposition und die Funktion, in deren Klammern der Cursor steht. Nur Logik, kein Zeichnen. */
public final class LuaCompletion {
    private LuaCompletion() {
    }

    public enum Kind {FUNCTION, VALUE, MODULE, VARIABLE, KEYWORD, SNIPPET, TEXT}

    /** insert: einzusetzender Text, „¦“ ist die Stelle für den Cursor. rank: kleiner passt besser, ab 2 nur ungefähr. */
    public record Item(String label, String detail, String help, String insert, Kind kind, int rank) {
    }

    /** from: ab dieser Spalte wird ersetzt. */
    public record Result(int from, String word, List<Item> items) {
        static final Result NONE = new Result(0, "", List.of());
    }

    /** Offener Funktionsaufruf um den Cursor; arg zählt ab 0. */
    public record Call(LuaLibrary.Entry entry, int arg) {
    }

    private static final List<String> SIDES = List.of("top", "bottom", "left", "right", "front", "back");
    private static final List<String> KEYWORDS = List.of("and", "break", "do", "else", "elseif", "end", "false", "for", "function", "if", "in", "local",
            "nil", "not", "or", "repeat", "return", "then", "true", "until", "while");
    private static final String[][] SNIPPETS = {
            {"for", "for i = 1, 10 do", "Schleife mit Zähler", "for i = 1, ¦10 do\n  \nend"},
            {"for", "for … in ipairs() do", "Liste durchgehen", "for i, wert in ipairs(¦) do\n  \nend"},
            {"for", "for … in pairs() do", "Tabelle durchgehen", "for name, wert in pairs(¦) do\n  \nend"},
            {"while", "while … do", "Schleife, solange etwas stimmt", "while ¦true do\n  \nend"},
            {"repeat", "repeat … until", "Schleife, bis etwas stimmt", "repeat\n  ¦\nuntil "},
            {"if", "if … then", "Wenn, dann", "if ¦ then\n  \nend"},
            {"if", "if … then … else", "Wenn, dann, sonst", "if ¦ then\n  \nelse\n  \nend"},
            {"function", "function name()", "Eigene Funktion", "function ¦name()\n  \nend"},
            {"local", "local function name()", "Eigene Funktion, nur in dieser Datei", "local function ¦name()\n  \nend"}};
    private static final Pattern CALL = Pattern.compile("([A-Za-z_][\\w.:]*)\\s*\\(?\\s*$"), BASE = Pattern.compile("([A-Za-z_]\\w*)\\s*[.:]$"),
            WORD = Pattern.compile("[A-Za-z_]\\w*"), DECLARED = Pattern.compile("(?:local|for|function)\\s+$|(?:local|for)\\s+\\w+(?:\\s*,\\s*\\w+)*\\s*,\\s*$");

    // ------------------------------------------------------------------ Vorschläge

    /** explicit: mit Strg+Leertaste verlangt, dann auch ohne angefangenes Wort und mit ungefähren Treffern. */
    public static Result complete(List<String> lines, int line, int col, boolean explicit) {
        String l = lines.get(line), before = l.substring(0, col);
        int quote = quote(before);
        if (quote == -2) return Result.NONE;   // Kommentar
        if (quote >= 0) return strings(before, quote, explicit);
        int from = col;
        while (from > 0 && EditorBuffer.isWord(l.charAt(from - 1))) from--;
        String word = before.substring(from), head = before.substring(0, from);
        if (!word.isEmpty() && Character.isDigit(word.charAt(0))) return Result.NONE;
        boolean open = col < l.length() && l.charAt(col) == '(';   // Klammer steht schon da
        List<Item> out = new ArrayList<>();
        Matcher m = BASE.matcher(head);
        if (head.endsWith(".") || head.endsWith(":")) {
            if (head.endsWith("..") || !m.find()) return Result.NONE;
            members(lines, line, m.group(1), word, explicit, open, out);
            return result(from, word, out);
        }
        if (word.isEmpty() && !explicit) return Result.NONE;
        if (DECLARED.matcher(head).find()) {   // hier denkt man sich einen neuen Namen aus
            if (head.matches(".*\\blocal\\s+$")) keyword("function", word, explicit, out);
            return result(from, word, out);
        }
        for (String[] s : SNIPPETS) {
            int r = rank(s[0], word, false);
            if (r >= 0 && !word.isEmpty()) out.add(new Item(s[1], "", tr(s[2]), s[3], Kind.SNIPPET, r));
        }
        Set<String> known = new HashSet<>(KEYWORDS);
        for (String k : KEYWORDS) keyword(k, word, explicit, out);
        for (LuaLibrary.Entry e : LuaLibrary.table("global")) {
            known.add(e.name());
            add(e, e.name(), word, explicit, open, 0, out);
        }
        for (String t : LuaLibrary.modules()) {
            known.add(t);
            int r = rank(t, word, explicit);
            if (r >= 0 && !t.equals("colours")) out.add(new Item(t, "", tr("Bibliothek"), t, Kind.MODULE, r));
        }
        for (String w : words(lines, line, from).keySet()) {
            int r = known.contains(w) ? -1 : rank(w, word, explicit);
            if (r >= 0) out.add(new Item(w, "", tr("aus diesem Programm"), w, Kind.VARIABLE, r));
        }
        // Vergessener Bibliotheksname: getMethods → peripheral.getMethods
        if (word.length() >= 3) for (String t : LuaLibrary.modules()) {
            if (!t.equals("rs") && !t.equals("colours")) for (LuaLibrary.Entry e : LuaLibrary.table(t)) if (rank(e.name(), word, false) <= 1) add(e, e.full(), word, false, open, 1, out);
        }
        return result(from, word, out);
    }

    /** Funktionen hinter „name.“: aus einer Bibliothek oder von einem Gerät, das vorher einer Variable zugewiesen wurde. */
    private static void members(List<String> lines, int line, String base, String word, boolean explicit, boolean open, List<Item> out) {
        Set<String> seen = new HashSet<>();
        for (String t : tablesOf(lines, line, base)) for (LuaLibrary.Entry e : LuaLibrary.table(t)) if (seen.add(e.name())) add(e, e.name(), word, explicit, open, 0, out);
        Pattern own = Pattern.compile("\\b" + base + "[.:]([A-Za-z_]\\w*)");
        for (int i = 0; i < lines.size(); i++) {
            Matcher m = own.matcher(lines.get(i));
            while (m.find()) {
                if (i == line && m.group(1).equals(word) || !seen.add(m.group(1))) continue;
                int r = rank(m.group(1), word, explicit);
                if (r >= 0) out.add(new Item(m.group(1), "", tr("aus diesem Programm"), m.group(1), Kind.VARIABLE, r));
            }
        }
    }

    /** Tabellen, die zu diesem Namen gehören; bei peripheral.wrap kann es jedes Gerät sein. */
    private static List<String> tablesOf(List<String> lines, int line, String base) {
        Pattern set = Pattern.compile("\\b" + base + "\\s*=\\s*([\\w.]+)\\s*\\(?\\s*(?:[\"']([^\"']*)[\"'])?");
        for (int i = Math.min(line, lines.size() - 1); i >= 0; i--) {
            Matcher m = set.matcher(lines.get(i));
            if (!m.find()) continue;
            String arg = m.group(2) == null ? "" : m.group(2);
            switch (m.group(1)) {
                case "fs.open" -> {
                    return List.of("file");
                }
                case "term.current", "term.native" -> {
                    return List.of("@monitor");
                }
                case "peripheral.find", "peripheral.wrap" -> {
                    if (LuaLibrary.tables().containsKey("@" + arg)) return List.of("@" + arg);
                    String type = arg.replaceAll("_\\d+$", "");   // Name im Netzwerk, z. B. monitor_0
                    if (LuaLibrary.tables().containsKey("@" + type)) return List.of("@" + type);
                    return LuaLibrary.tables().keySet().stream().filter(t -> t.startsWith("@")).toList();
                }
                default -> {
                }
            }
        }
        return LuaLibrary.modules().contains(base) ? List.of(base) : List.of();
    }

    /** In Anführungszeichen: Seiten, Gerätearten und Ereignisse, je nachdem, welche Funktion davor steht. */
    private static Result strings(String before, int quote, boolean explicit) {
        String word = before.substring(quote + 1), head = before.substring(0, quote);
        Matcher m = CALL.matcher(head);
        if (!m.find()) return Result.NONE;
        String fn = m.group(1);
        List<Item> out = new ArrayList<>();
        if (fn.equals("os.pullEvent") || fn.equals("os.pullEventRaw")) {
            for (LuaLibrary.Entry e : LuaLibrary.table("event")) text(e.name(), e.text(), word, explicit, out);
        } else if (fn.equals("peripheral.find")) {
            for (String t : LuaLibrary.tables().keySet()) if (t.startsWith("@")) text(t.substring(1), tr("Gerät"), word, explicit, out);
        } else if (fn.startsWith("redstone.") || fn.startsWith("rs.") || fn.startsWith("peripheral.")) {
            for (String s : SIDES) text(s, tr("Seite"), word, explicit, out);
        }
        return result(quote + 1, word, out);
    }

    private static void text(String s, String help, String word, boolean explicit, List<Item> out) {
        int r = rank(s, word, explicit);
        if (r >= 0) out.add(new Item(s, "", help, s, Kind.TEXT, r));
    }

    private static void keyword(String k, String word, boolean explicit, List<Item> out) {
        int r = rank(k, word, explicit);
        if (r >= 0) out.add(new Item(k, "", "", k, Kind.KEYWORD, r));
    }

    private static void add(LuaLibrary.Entry e, String label, String word, boolean explicit, boolean open, int extra, List<Item> out) {
        int r = rank(e.name(), word, explicit);
        if (r < 0) return;
        String insert = !e.function() || open ? label : e.args().isEmpty() ? label + "()¦" : label + "(¦)";
        out.add(new Item(label, e.function() ? "(" + e.args() + ")" : "", e.text(), insert, e.function() ? Kind.FUNCTION : Kind.VALUE, r + extra));
    }

    /** 0 = beginnt genau so, 1 = beginnt so (groß/klein egal), 2 = kommt vor, 3 = Buchstaben in dieser Reihenfolge, −1 = passt nicht. */
    static int rank(String name, String word, boolean loose) {
        if (name.startsWith(word)) return 0;
        String n = name.toLowerCase(Locale.ROOT), w = word.toLowerCase(Locale.ROOT);
        if (n.startsWith(w)) return 1;
        if (w.length() >= 3 && n.contains(w)) return 2;
        if (!loose) return -1;
        int i = 0;
        for (int k = 0; k < n.length() && i < w.length(); k++) if (n.charAt(k) == w.charAt(i)) i++;
        return i == w.length() ? 3 : -1;
    }

    private static Result result(int from, String word, List<Item> items) {
        // Schon fertig getippt: ein Schlüsselwort oder eine Variable braucht keinen Vorschlag mehr
        for (Item i : items) {
            if (!i.insert().equals(word) || i.kind() == Kind.MODULE || i.kind() == Kind.FUNCTION) continue;
            // Nur die fertigen Bausteine bleiben stehen (nicht bei repeat, dort folgt meist gleich Enter)
            return new Result(from, word, word.equals("repeat") ? List.of() : items.stream().filter(k -> k.kind() == Kind.SNIPPET && k.rank() == 0).toList());
        }
        items.sort(Comparator.comparingInt(Item::rank).thenComparingInt(i -> i.kind() == Kind.SNIPPET ? 1 : 0).thenComparingInt(i -> word.isEmpty() ? 0 : i.label().length()));   // ohne Anfang: Reihenfolge des Nachschlagewerks
        return new Result(from, word, items);
    }

    /** Namen aus dem Programm (ohne Kommentare und Texte), das Wort am Cursor zählt nicht mit. */
    private static Map<String, Boolean> words(List<String> lines, int line, int from) {
        Map<String, Boolean> out = new LinkedHashMap<>();
        for (int i = 0; i < lines.size() && out.size() < 2000; i++) {
            String l = lines.get(i);
            Matcher m = WORD.matcher(l);
            while (m.find()) {
                if (i == line && m.start() == from || m.end() - m.start() < 2) continue;
                if (m.start() > 0 && (l.charAt(m.start() - 1) == '.' && !l.startsWith("..", m.start() - 2) || l.charAt(m.start() - 1) == ':')) continue;
                if (quote(l.substring(0, m.start())) == -1) out.put(m.group(), true);
            }
        }
        return out;
    }

    /** Stelle des offenen Anführungszeichens, −1 = normaler Code, −2 = Kommentar. */
    private static int quote(String before) {
        int open = -1;
        for (int i = 0; i < before.length(); i++) {
            char c = before.charAt(i);
            if (open >= 0) {
                if (c == '\\') i++;
                else if (c == before.charAt(open)) open = -1;
            } else if (c == '"' || c == '\'') open = i;
            else if (c == '-' && before.startsWith("--", i)) return -2;
        }
        return open;
    }

    // ------------------------------------------------------------------ Klammerhilfe

    /** Funktion, in deren Klammern der Cursor steht, oder null. */
    public static Call call(List<String> lines, int line, int col) {
        String s = lines.get(line).substring(0, col);
        if (quote(s) == -2) return null;
        List<int[]> stack = new ArrayList<>();   // {Stelle der Klammer, Kommas}
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '"' || c == '\'') {
                int end = i + 1;
                while (end < s.length() && s.charAt(end) != c) end += s.charAt(end) == '\\' ? 2 : 1;
                i = end;
            } else if (c == '(' || c == '{' || c == '[') stack.add(new int[]{i, 0});
            else if ((c == ')' || c == '}' || c == ']') && !stack.isEmpty()) stack.removeLast();
            else if (c == ',' && !stack.isEmpty()) stack.getLast()[1]++;
        }
        if (stack.isEmpty() || s.charAt(stack.getLast()[0]) != '(') return null;
        Matcher m = CALL.matcher(s.substring(0, stack.getLast()[0]));
        if (!m.find()) return null;
        String fn = m.group(1);
        int dot = Math.max(fn.lastIndexOf('.'), fn.lastIndexOf(':'));
        for (String t : dot < 0 ? List.of("global") : tablesOf(lines, line, fn.substring(0, dot))) {
            LuaLibrary.Entry e = LuaLibrary.find(t, fn.substring(dot + 1));
            if (e != null && e.function() && !e.args().isEmpty()) return new Call(e, stack.getLast()[1]);
        }
        return null;
    }
}
