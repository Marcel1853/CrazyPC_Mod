package de.marcel1853.crazypc.client.os;

import de.marcel1853.crazypc.Lang;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Nachschlagewerk der Lua-Funktionen (assets/crazypc/editor/lua.txt) für die Vorschläge im Editor. */
public final class LuaLibrary {
    private LuaLibrary() {
    }

    /** params ist null bei Werten, sonst der Text in den Klammern. */
    public record Entry(String table, String name, String params, String paramsEn, String help, String helpEn) {
        public boolean function() {
            return params != null;
        }

        public String args() {
            return params == null ? "" : Lang.german() ? params : paramsEn;
        }

        public String text() {
            return Lang.german() ? help : helpEn;
        }

        /** Voller Name, z. B. peripheral.getMethods. */
        public String full() {
            return table.equals("global") || table.startsWith("@") || table.equals("file") ? name : table + "." + name;
        }
    }

    private static final Map<String, List<Entry>> TABLES = load();

    private static Map<String, List<Entry>> load() {
        Map<String, List<Entry>> out = new LinkedHashMap<>();
        try (InputStream in = LuaLibrary.class.getResourceAsStream("/assets/crazypc/editor/lua.txt")) {
            if (in == null) return out;
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String table = "global";
            for (String l = r.readLine(); l != null; l = r.readLine()) {
                if (l.isBlank() || l.startsWith("#")) continue;
                if (l.startsWith("[")) {
                    table = l.substring(1, l.indexOf(']'));
                    continue;
                }
                String[] f = l.split("\\|", -1);
                String en = f[1].isEmpty() ? f[0] : f[1];
                int k = f[0].indexOf('(');
                String name = k < 0 ? f[0] : f[0].substring(0, k);
                out.computeIfAbsent(table, t -> new ArrayList<>()).add(new Entry(table, name, k < 0 ? null : f[0].substring(k + 1, f[0].length() - 1),
                        k < 0 ? null : en.substring(en.indexOf('(') + 1, en.length() - 1), f[2], f[3]));
            }
        } catch (IOException e) {
            return out;
        }
        out.put("rs", out.getOrDefault("redstone", List.of()));
        out.put("colours", out.getOrDefault("colors", List.of()));
        return out;
    }

    /** Alle Tabellen: „fs“, „@monitor“, „event“ … */
    public static Map<String, List<Entry>> tables() {
        return TABLES;
    }

    public static List<Entry> table(String name) {
        return TABLES.getOrDefault(name, List.of());
    }

    /** Namen der Bibliotheken, die im Programm direkt verfügbar sind. */
    static List<String> modules() {
        return TABLES.keySet().stream().filter(t -> !t.startsWith("@") && !t.equals("global") && !t.equals("file") && !t.equals("event")).toList();
    }

    static Entry find(String table, String name) {
        for (Entry e : table(table)) if (e.name().equals(name)) return e;
        return null;
    }
}
