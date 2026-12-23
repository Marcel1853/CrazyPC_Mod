package de.marcel1853.crazypc.computer;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Findet Lua-Funktionen, die als Blueprint-Node markiert sind:
 * <pre>
 * --@node Lampe schalten
 * --@desc Schaltet eine Lampe an einer Seite.
 * --@param seite
 * --@param an
 * --@return erfolg
 * function M.lampe(seite, an) ... end
 * </pre>
 * Ohne @param werden die Parameter der Funktion genommen. Ergebnis je Node als eine Zeile:
 * {@code modul \t funktion \t titel \t eingänge \t ausgänge \t beschreibung}.
 */
public final class NodeScanner {
    private NodeScanner() {
    }

    private static final Pattern FUNC = Pattern.compile(
            "^\\s*(?:function\\s+(?:[A-Za-z_][\\w]*[.:])?([A-Za-z_]\\w*)\\s*\\(([^)]*)\\)"
                    + "|(?:[A-Za-z_]\\w*\\.)?([A-Za-z_]\\w*)\\s*=\\s*function\\s*\\(([^)]*)\\))");

    /** Durchsucht / und /lib nach .lua-Dateien mit markierten Funktionen. */
    public static List<String> scan(FileSystem fs) {
        List<String> out = new ArrayList<>();
        for (String dir : new String[]{"", "lib"}) {
            if (!fs.exists(dir) || !fs.isDir(dir)) continue;
            for (String name : fs.list(dir)) {
                if (!name.endsWith(".lua")) continue;
                String path = FileSystem.combine(dir, name);
                if (fs.isDir(path) || fs.size(path) > 60_000) continue;
                String module = name.substring(0, name.length() - 4);
                try {
                    parse(module, fs.read(path), out);
                } catch (RuntimeException ignored) {
                    // unlesbare Datei überspringen
                }
                if (out.size() >= 200) return out;
            }
        }
        return out;
    }

    /** Liest die Markierungen einer Datei (öffentlich für Tests). */
    public static void parse(String module, String source, List<String> out) {
        String title = null, desc = "";
        List<String> params = new ArrayList<>(), returns = new ArrayList<>();
        for (String raw : source.split("\n")) {
            String line = raw.strip();
            if (line.startsWith("--@")) {
                String body = line.substring(3);
                String key = body.split("\\s+", 2)[0];
                String value = body.length() > key.length() ? body.substring(key.length()).strip() : "";
                switch (key) {
                    case "node" -> {
                        title = value;
                        desc = "";
                        params.clear();
                        returns.clear();
                    }
                    case "desc" -> desc = value;
                    case "param" -> params.add(firstWord(value));
                    case "return" -> returns.add(firstWord(value));
                    default -> {
                    }
                }
                continue;
            }
            if (title == null) continue;
            if (line.isEmpty() || line.startsWith("--")) continue;
            Matcher m = FUNC.matcher(raw);
            if (m.find() && !raw.strip().startsWith("local ")) {
                String fn = m.group(1) != null ? m.group(1) : m.group(3);
                String args = m.group(1) != null ? m.group(2) : m.group(4);
                List<String> ins = params;
                if (ins.isEmpty()) {
                    ins = new ArrayList<>();
                    for (String a : args.split(",")) if (!a.isBlank() && !a.strip().equals("...")) ins.add(a.strip());
                }
                String t = title.isEmpty() ? fn : title;
                out.add(String.join("\t", module, fn, clean(t), String.join(",", ins), String.join(",", returns), clean(desc)));
            }
            title = null; // Markierung gilt nur für die direkt folgende Funktion
        }
    }

    private static String firstWord(String s) {
        String w = s.split("\\s+", 2)[0];
        return w.replaceAll("[^\\w]", "");
    }

    private static String clean(String s) {
        return s.replace('\t', ' ').replace(",", ";");
    }
}
