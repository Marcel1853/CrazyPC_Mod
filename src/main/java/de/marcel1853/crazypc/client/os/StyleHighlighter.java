package de.marcel1853.crazypc.client.os;

import static de.marcel1853.crazypc.client.os.LuaHighlighter.add;

import de.marcel1853.crazypc.api.CodeStyle;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/** Syntaxfarben für Sprachen anderer Mods, nach ihrem {@link CodeStyle}. */
final class StyleHighlighter {
    private StyleHighlighter() {
    }

    /** Zerlegt eine Zeile; Zustand 1 = in einem mehrzeiligen Kommentar. */
    static int scan(CodeStyle s, String l, int state, @Nullable List<LuaHighlighter.Span> out) {
        int i = 0, n = l.length();
        if (state != 0) {
            int close = s.blockEnd().isEmpty() ? 0 : l.indexOf(s.blockEnd());
            i = close < 0 ? n : close + s.blockEnd().length();
            add(out, 0, i, LuaHighlighter.COMMENT);
            if (close < 0) return 1;
        }
        while (i < n) {
            char c = l.charAt(i);
            if (starts(l, i, s.blockStart())) {
                int close = l.indexOf(s.blockEnd(), i + s.blockStart().length());
                int end = close < 0 ? n : close + s.blockEnd().length();
                add(out, i, end, LuaHighlighter.COMMENT);
                if (close < 0) return 1;
                i = Math.max(end, i + 1);
                continue;
            }
            boolean word = EditorBuffer.isWord(c), begins = i == 0 || !EditorBuffer.isWord(l.charAt(i - 1));
            // Kommentarwörter wie REM nur als ganzes Wort
            int mark = s.lineComment().length();
            if (starts(s.ignoreCase() ? l.toLowerCase(Locale.ROOT) : l, i, s.ignoreCase() ? s.lineComment().toLowerCase(Locale.ROOT) : s.lineComment())
                    && (!word || begins && (i + mark >= n || !EditorBuffer.isWord(l.charAt(i + mark))))) {
                add(out, i, n, LuaHighlighter.COMMENT);
                return 0;
            }
            int j = i + 1;
            if (s.quotes().indexOf(c) >= 0) {
                while (j < n && l.charAt(j) != c) j += l.charAt(j) == '\\' ? 2 : 1;
                add(out, i, j = Math.min(n, j + 1), LuaHighlighter.STRING);
            } else if (Character.isDigit(c)) {
                while (j < n && (Character.isLetterOrDigit(l.charAt(j)) || l.charAt(j) == '.')) j++;
                add(out, i, j, LuaHighlighter.NUMBER);
            } else if (word) {
                while (j < n && EditorBuffer.isWord(l.charAt(j))) j++;
                String w = l.substring(i, j);
                if (s.ignoreCase()) w = w.toLowerCase(Locale.ROOT);
                int k = j;
                while (k < n && l.charAt(k) == ' ') k++;
                add(out, i, j, s.keywords().contains(w) ? LuaHighlighter.KEYWORD : s.constants().contains(w) ? LuaHighlighter.CONSTANT
                        : s.builtins().contains(w) ? LuaHighlighter.BUILTIN : k < n && l.charAt(k) == '(' ? LuaHighlighter.FUNCTION : LuaHighlighter.TEXT);
            } else if (c != ' ') add(out, i, j, LuaHighlighter.PUNCT);
            i = j;
        }
        return 0;
    }

    private static boolean starts(String l, int i, String mark) {
        return !mark.isEmpty() && l.startsWith(mark, i);
    }
}
