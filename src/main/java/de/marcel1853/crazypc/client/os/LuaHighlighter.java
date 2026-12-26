package de.marcel1853.crazypc.client.os;

import de.marcel1853.crazypc.api.CodeStyle;
import de.marcel1853.crazypc.client.Theme;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Syntaxfarben für Lua, Zeile für Zeile; mehrzeilige Kommentare und Texte werden mitgeführt. */
public final class LuaHighlighter {
    static int KEYWORD = 0xFFC586C0, BUILTIN = 0xFF4FC1FF, STRING = 0xFFE5A27A, NUMBER = 0xFFB5CEA8,
            COMMENT = 0xFF6A9955, FUNCTION = 0xFFDCDCAA, CONSTANT = 0xFF569CD6, PUNCT = 0xFFA9B1C2, TEXT = Theme.TEXT;

    static int[] colors() {
        return new int[]{KEYWORD, BUILTIN, STRING, NUMBER, COMMENT, FUNCTION, CONSTANT, PUNCT, TEXT};
    }

    static void setColors(int[] c) {
        KEYWORD = c[0];
        BUILTIN = c[1];
        STRING = c[2];
        NUMBER = c[3];
        COMMENT = c[4];
        FUNCTION = c[5];
        CONSTANT = c[6];
        PUNCT = c[7];
        TEXT = c[8];
    }

    private static final Set<String> KEYWORDS = Set.of("and", "break", "do", "else", "elseif", "end", "for", "function",
            "goto", "if", "in", "local", "not", "or", "repeat", "return", "then", "until", "while");
    private static final Set<String> CONSTANTS = Set.of("true", "false", "nil", "self");
    private static final Set<String> BUILTINS = Set.of("print", "write", "read", "sleep", "printError", "pairs", "ipairs",
            "type", "tostring", "tonumber", "pcall", "error", "assert", "select", "next", "require", "setmetatable",
            "getmetatable", "rawget", "rawset", "unpack", "load", "loadfile", "dofile", "term", "fs", "os", "peripheral",
            "redstone", "rs", "hw", "colors", "colours", "keys", "string", "table", "math", "coroutine", "textutils",
            "parallel", "shell");

    public record Span(int start, int end, int color) {
    }

    /** Zustand am Zeilenanfang: 0 normal, >0 = in Langkommentar (Ebene+1), <0 = in Langtext (-(Ebene+1)). */
    private int[] states = new int[0];
    private int version = -1;
    private @Nullable EditorBuffer known;
    /** Farben einer anderen Sprache, null = Lua. */
    private @Nullable CodeStyle style;

    void update(EditorBuffer buf) {
        update(buf, null);
    }

    void update(EditorBuffer buf, @Nullable CodeStyle style) {
        if (buf == known && buf.version == version && style == this.style && states.length == buf.lines.size()) return;
        known = buf;
        this.style = style;
        version = buf.version;
        states = new int[buf.lines.size()];
        int s = 0;
        for (int i = 0; i < states.length; i++) {
            states[i] = s;
            s = line(buf.lines.get(i), s, null);
        }
    }

    /** Zustand an dieser Stelle, siehe {@link #states}. */
    int stateAfter(EditorBuffer buf, int line, int col) {
        return line(buf.lines.get(line).substring(0, col), line < states.length ? states[line] : 0, null);
    }

    List<Span> spans(EditorBuffer buf, int lineIndex) {
        List<Span> out = new ArrayList<>();
        line(buf.lines.get(lineIndex), lineIndex < states.length ? states[lineIndex] : 0, out);
        return out;
    }

    private int line(String l, int state, @Nullable List<Span> out) {
        return style == null ? scan(l, state, out) : StyleHighlighter.scan(style, l, state, out);
    }

    /** Einzelne Zeile außerhalb des Editors (z. B. Wiki-Codeblöcke); liefert den Zustand für die nächste Zeile. */
    public static int scanLine(String line, int state, List<Span> out) {
        return scan(line, state, out);
    }

    /** Zerlegt eine Zeile; liefert den Zustand am Zeilenende. */
    private static int scan(String l, int state, List<Span> out) {
        int i = 0, n = l.length();
        if (state != 0) {
            int level = Math.abs(state) - 1;
            int close = l.indexOf("]" + "=".repeat(level) + "]");
            int end = close < 0 ? n : close + level + 2;
            add(out, 0, end, state > 0 ? COMMENT : STRING);
            if (close < 0) return state;
            i = end;
        }
        String prevWord = "";
        while (i < n) {
            char c = l.charAt(i);
            if (c == '-' && i + 1 < n && l.charAt(i + 1) == '-') {
                int level = longBracket(l, i + 2);
                if (level >= 0) {
                    int close = l.indexOf("]" + "=".repeat(level) + "]", i + 4 + level);
                    if (close < 0) {
                        add(out, i, n, COMMENT);
                        return level + 1;
                    }
                    add(out, i, close + level + 2, COMMENT);
                    i = close + level + 2;
                    continue;
                }
                add(out, i, n, COMMENT);
                return 0;
            }
            if (c == '[') {
                int level = longBracket(l, i);
                if (level >= 0) {
                    int close = l.indexOf("]" + "=".repeat(level) + "]", i + 2 + level);
                    if (close < 0) {
                        add(out, i, n, STRING);
                        return -(level + 1);
                    }
                    add(out, i, close + level + 2, STRING);
                    i = close + level + 2;
                    continue;
                }
            }
            if (c == '"' || c == '\'') {
                int j = i + 1;
                while (j < n && l.charAt(j) != c) j += l.charAt(j) == '\\' ? 2 : 1;
                j = Math.min(n, j + 1);
                add(out, i, j, STRING);
                i = j;
                continue;
            }
            if (Character.isDigit(c) || (c == '.' && i + 1 < n && Character.isDigit(l.charAt(i + 1)))) {
                int j = i + 1;
                while (j < n && (Character.isLetterOrDigit(l.charAt(j)) || l.charAt(j) == '.')) j++;
                add(out, i, j, NUMBER);
                i = j;
                continue;
            }
            if (EditorBuffer.isWord(c)) {
                int j = i;
                while (j < n && EditorBuffer.isWord(l.charAt(j))) j++;
                String word = l.substring(i, j);
                int k = j;
                while (k < n && l.charAt(k) == ' ') k++;
                boolean call = k < n && (l.charAt(k) == '(' || l.charAt(k) == '"' || l.charAt(k) == '{');
                boolean member = i > 0 && (l.charAt(i - 1) == '.' || l.charAt(i - 1) == ':');
                int color;
                if (KEYWORDS.contains(word)) color = KEYWORD;
                else if (CONSTANTS.contains(word)) color = CONSTANT;
                else if (prevWord.equals("function") || call) color = FUNCTION;
                else if (!member && BUILTINS.contains(word)) color = BUILTIN;
                else color = TEXT;
                add(out, i, j, color);
                prevWord = word;
                i = j;
                continue;
            }
            if (c != ' ') add(out, i, i + 1, PUNCT);
            i++;
        }
        return 0;
    }

    /** Ebene einer langen Klammer [[ / [=[ ab Position i, sonst -1. */
    private static int longBracket(String l, int i) {
        if (i >= l.length() || l.charAt(i) != '[') return -1;
        int j = i + 1, level = 0;
        while (j < l.length() && l.charAt(j) == '=') {
            level++;
            j++;
        }
        return j < l.length() && l.charAt(j) == '[' ? level : -1;
    }

    static void add(List<Span> out, int s, int e, int color) {
        if (out != null && e > s) out.add(new Span(s, e, color));
    }
}
