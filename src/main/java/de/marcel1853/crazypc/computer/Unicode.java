package de.marcel1853.crazypc.computer;

import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaTable;

import static de.marcel1853.crazypc.lua.Args.*;

/**
 * Schriftzeichen im Terminal: Chinesisch, Japanisch, Koreanisch und Emojis sind zwei Felder breit, alles andere eins.
 * In Lua ist ein Emoji zwei Zeichen lang (#text), daher rechnet die API {@code unicode} in ganzen Schriftzeichen.
 */
public final class Unicode {
    private Unicode() {
    }

    /** Steht im Feld rechts neben einem breiten Zeichen. */
    public static final char FILLER = '\uFFFF';

    public static int width(int cp) {
        if (cp < 0x1100) return 1;
        return cp <= 0x115F || cp >= 0x2E80 && cp <= 0xA4CF || cp >= 0xAC00 && cp <= 0xD7A3 || cp >= 0xF900 && cp <= 0xFAFF
                || cp >= 0xFE30 && cp <= 0xFE6F || cp >= 0xFF00 && cp <= 0xFF60 || cp >= 0xFFE0 && cp <= 0xFFE6 || cp > 0xFFFF ? 2 : 1;
    }

    public static int width(String s) {
        int n = 0;
        for (int i = 0; i < s.length(); i++) n += width(s.charAt(i));   // ein Emoji besteht aus zwei Hälften zu je einem Feld
        return n;
    }

    /** Das Schriftzeichen in diesem Feld; -1 = keins (leer oder rechte Hälfte eines breiten). */
    public static int at(Terminal t, int col, int row) {
        char c = t.charAt(col, row);
        if (c == ' ' || c == 0 || c == FILLER) return -1;
        if (Character.isLowSurrogate(c)) return col > 0 && Character.isHighSurrogate(t.charAt(col - 1, row)) ? -1 : '?';
        if (!Character.isHighSurrogate(c)) return c;
        char next = col + 1 < t.getWidth() ? t.charAt(col + 1, row) : ' ';
        return Character.isLowSurrogate(next) ? Character.toCodePoint(c, next) : '?';
    }

    /** Darf man das tippen? */
    public static boolean typeable(int cp) {
        return cp >= 32 && cp != 127 && !(cp > 0x7F && cp < 0xA0) && !(cp >= 0xD800 && cp <= 0xDFFF) && cp < 0x10FFFE && cp != FILLER;
    }

    private static int next(String s, int pos) {
        if (pos < 0) return 0;
        return pos >= s.length() ? s.length() : pos + (Character.isHighSurrogate(s.charAt(pos)) && pos + 1 < s.length() && Character.isLowSurrogate(s.charAt(pos + 1)) ? 2 : 1);
    }

    private static int prev(String s, int pos) {
        pos = Math.min(pos, s.length());
        if (pos <= 0) return 0;
        return pos - (Character.isLowSurrogate(s.charAt(pos - 1)) && pos > 1 && Character.isHighSurrogate(s.charAt(pos - 2)) ? 2 : 1);
    }

    /** So viel vom Anfang, wie in {@code cells} Felder passt; zerschneidet kein Zeichen. */
    private static String fit(String s, int cells) {
        int i = 0;
        while (i < s.length()) {
            int cp = s.codePointAt(i);
            cells -= width(cp);
            if (cells < 0) break;
            i += Character.charCount(cp);
        }
        return s.substring(0, i);
    }

    static LuaTable create() {
        LuaTable api = new LuaTable();
        Apis.reg(api, "width", (s, a) -> ret((double) width(checkString(a, 0, "width"))));
        Apis.reg(api, "len", (s, a) -> {
            String t = checkString(a, 0, "len");
            return ret((double) t.codePointCount(0, t.length()));
        });
        Apis.reg(api, "sub", (s, a) -> {
            String t = checkString(a, 0, "sub");
            int n = t.codePointCount(0, t.length()), from = checkInt(a, 1, "sub"), to = optInt(a, 2, "sub", -1);
            from = Math.max(1, from < 0 ? n + from + 1 : from);
            to = Math.min(n, to < 0 ? n + to + 1 : to);
            if (from > to) return ret("");
            int start = t.offsetByCodePoints(0, from - 1);
            return ret(t.substring(start, t.offsetByCodePoints(start, to - from + 1)));
        });
        Apis.reg(api, "char", (s, a) -> {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < a.length; i++) {
                int cp = checkInt(a, i, "char");
                if (!Character.isValidCodePoint(cp)) throw new LuaError("bad argument #" + (i + 1) + " to 'char' (value out of range)");
                sb.appendCodePoint(cp);
            }
            return ret(sb.toString());
        });
        Apis.reg(api, "code", (s, a) -> {
            String t = checkString(a, 0, "code");
            int i = optInt(a, 1, "code", 1), n = t.codePointCount(0, t.length());
            return i < 1 || i > n ? ret((Object) null) : ret((double) t.codePointAt(t.offsetByCodePoints(0, i - 1)));
        });
        Apis.reg(api, "fit", (s, a) -> ret(fit(checkString(a, 0, "fit"), checkInt(a, 1, "fit"))));
        Apis.reg(api, "next", (s, a) -> ret((double) next(checkString(a, 0, "next"), checkInt(a, 1, "next"))));
        Apis.reg(api, "prev", (s, a) -> ret((double) prev(checkString(a, 0, "prev"), checkInt(a, 1, "prev"))));
        return api;
    }
}
