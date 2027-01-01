package de.marcel1853.crazypc.lua;

/** Zerlegt Lua-Quelltext in Tokens. */
final class Lexer {
    // Token-Typen
    static final int EOF = 0, NAME = 1, NUMBER = 2, STRING = 3, OP = 4, KEYWORD = 5;

    private static final java.util.Set<String> KEYWORDS = java.util.Set.of(
            "and", "break", "do", "else", "elseif", "end", "false", "for", "function", "goto", "if", "in",
            "local", "nil", "not", "or", "repeat", "return", "then", "true", "until", "while");

    private final String src;
    private final String chunk;
    private int pos;
    int line = 1;

    // aktuelles Token
    int type;
    String text;
    double number;
    int tokLine;

    // ein Token Vorschau
    private boolean hasPeek;
    private int pType, pLine;
    private String pText;
    private double pNumber;
    private int pAfterPos, pAfterLine;

    Lexer(String src, String chunk) {
        this.src = src;
        this.chunk = chunk;
        if (src.startsWith("\uFEFF")) pos = 1;   // unsichtbare Kennung, die manche Windows-Editoren voranstellen
        if (src.startsWith("#", pos)) { // Shebang-Zeile überspringen
            while (pos < src.length() && src.charAt(pos) != '\n') pos++;
        }
    }

    LuaError error(String msg) {
        return new LuaError(chunk + ":" + tokLine + ": " + msg, true);
    }

    boolean is(String s) {
        return (type == OP || type == KEYWORD) && text.equals(s);
    }

    void next() {
        if (hasPeek) {
            hasPeek = false;
            type = pType;
            text = pText;
            number = pNumber;
            tokLine = pLine;
            pos = pAfterPos;
            line = pAfterLine;
            return;
        }
        scan();
    }

    /** Liefert den Text des nächsten Tokens, ohne es zu verbrauchen. */
    String peekText() {
        if (!hasPeek) {
            int sType = type, sLine = tokLine;
            String sText = text;
            double sNum = number;
            scan();
            pType = type;
            pText = text;
            pNumber = number;
            pLine = tokLine;
            pAfterPos = pos;
            pAfterLine = line;
            type = sType;
            text = sText;
            number = sNum;
            tokLine = sLine;
            hasPeek = true;
        }
        return pType == EOF ? "" : pText;
    }

    private char ch(int off) {
        int p = pos + off;
        return p < src.length() ? src.charAt(p) : '\0';
    }

    private void scan() {
        skipWhitespace();
        tokLine = line;
        if (pos >= src.length()) {
            type = EOF;
            text = "<eof>";
            return;
        }
        char c = src.charAt(pos);
        if (Character.isLetter(c) || c == '_') {
            int start = pos;
            while (pos < src.length() && (Character.isLetterOrDigit(src.charAt(pos)) || src.charAt(pos) == '_')) pos++;
            text = src.substring(start, pos);
            type = KEYWORDS.contains(text) ? KEYWORD : NAME;
            return;
        }
        if (Character.isDigit(c) || (c == '.' && Character.isDigit(ch(1)))) {
            readNumber();
            return;
        }
        if (c == '"' || c == '\'') {
            readString(c);
            return;
        }
        if (c == '[' && (ch(1) == '[' || ch(1) == '=')) {
            int level = longBracketLevel();
            if (level >= 0) {
                text = readLongString(level);
                type = STRING;
                return;
            }
        }
        type = OP;
        String three = pos + 3 <= src.length() ? src.substring(pos, pos + 3) : "";
        if (three.equals("...")) {
            text = "...";
            pos += 3;
            return;
        }
        String two = pos + 2 <= src.length() ? src.substring(pos, pos + 2) : "";
        switch (two) {
            case "==", "~=", "<=", ">=", "..", "::", "//", "<<", ">>" -> {
                text = two;
                pos += 2;
                return;
            }
            default -> {
            }
        }
        if ("+-*/%^#&~|<>=(){}[];:,.".indexOf(c) >= 0) {
            text = String.valueOf(c);
            pos++;
            return;
        }
        throw error("unexpected symbol near '" + c + "'");
    }

    private void skipWhitespace() {
        while (pos < src.length()) {
            char c = src.charAt(pos);
            if (c == '\n') {
                line++;
                pos++;
            } else if (c == ' ' || c == '\t' || c == '\r' || c == '\f') {
                pos++;
            } else if (c == '-' && ch(1) == '-') {
                pos += 2;
                if (ch(0) == '[') {
                    int level = longBracketLevel();
                    if (level >= 0) {
                        readLongString(level);
                        continue;
                    }
                }
                while (pos < src.length() && src.charAt(pos) != '\n') pos++;
            } else {
                break;
            }
        }
    }

    /** Prüft auf „[==[“ und liefert die Anzahl der '=' oder -1. Position bleibt unverändert. */
    private int longBracketLevel() {
        int p = pos + 1, level = 0;
        while (p < src.length() && src.charAt(p) == '=') {
            level++;
            p++;
        }
        return p < src.length() && src.charAt(p) == '[' ? level : -1;
    }

    private String readLongString(int level) {
        pos += level + 2;
        if (ch(0) == '\r') pos++;
        if (ch(0) == '\n') {
            line++;
            pos++;
        }
        StringBuilder sb = new StringBuilder();
        while (true) {
            if (pos >= src.length()) throw error("unfinished long string");
            char c = src.charAt(pos);
            if (c == ']') {
                int p = pos + 1, l = 0;
                while (p < src.length() && src.charAt(p) == '=') {
                    l++;
                    p++;
                }
                if (l == level && p < src.length() && src.charAt(p) == ']') {
                    pos = p + 1;
                    return sb.toString();
                }
            }
            if (c == '\n') line++;
            sb.append(c);
            pos++;
        }
    }

    private void readNumber() {
        int start = pos;
        type = NUMBER;
        if (ch(0) == '0' && (ch(1) == 'x' || ch(1) == 'X')) {
            pos += 2;
            int s = pos;
            while (pos < src.length() && Character.digit(src.charAt(pos), 16) >= 0) pos++;
            if (s == pos) throw error("malformed number near '" + src.substring(start, pos) + "'");
            number = new java.math.BigInteger(src.substring(s, pos), 16).doubleValue();
            return;
        }
        while (pos < src.length() && (Character.isDigit(src.charAt(pos)) || src.charAt(pos) == '.')) pos++;
        if (ch(0) == 'e' || ch(0) == 'E') {
            pos++;
            if (ch(0) == '+' || ch(0) == '-') pos++;
            while (pos < src.length() && Character.isDigit(src.charAt(pos))) pos++;
        }
        String s = src.substring(start, pos);
        try {
            number = Double.parseDouble(s);
        } catch (NumberFormatException e) {
            throw error("malformed number near '" + s + "'");
        }
    }

    /** Schriftzeichen zu einer Hexadezimalzahl; -1 = keins. */
    private static int codePoint(String hex) {
        try {
            int cp = Integer.parseInt(hex, 16);
            return Character.isValidCodePoint(cp) ? cp : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private void readString(char quote) {
        pos++;
        StringBuilder sb = new StringBuilder();
        while (true) {
            if (pos >= src.length()) throw error("unfinished string");
            char c = src.charAt(pos);
            if (c == quote) {
                pos++;
                break;
            }
            if (c == '\n') throw error("unfinished string");
            if (c == '\\') {
                pos++;
                char e = ch(0);
                switch (e) {
                    case 'n' -> { sb.append('\n'); pos++; }
                    case 't' -> { sb.append('\t'); pos++; }
                    case 'r' -> { sb.append('\r'); pos++; }
                    case 'a' -> { sb.append('\u0007'); pos++; }
                    case 'b' -> { sb.append('\b'); pos++; }
                    case 'f' -> { sb.append('\f'); pos++; }
                    case 'v' -> { sb.append('\u000B'); pos++; }
                    case '\\' -> { sb.append('\\'); pos++; }
                    case '"' -> { sb.append('"'); pos++; }
                    case '\'' -> { sb.append('\''); pos++; }
                    case '\n' -> { sb.append('\n'); line++; pos++; }
                    case 'x' -> {
                        pos++;
                        int v = 0;
                        for (int i = 0; i < 2; i++) {
                            int d = Character.digit(ch(0), 16);
                            if (d < 0) throw error("hexadecimal digit expected");
                            v = v * 16 + d;
                            pos++;
                        }
                        sb.append((char) v);
                    }
                    case 'u' -> {
                        int end = src.indexOf('}', pos);
                        int cp = ch(1) == '{' && end > pos + 2 && end <= pos + 10 ? codePoint(src.substring(pos + 2, end)) : -1;
                        if (cp < 0) throw error("invalid escape sequence '\\u'");
                        sb.appendCodePoint(cp);
                        pos = end + 1;
                    }
                    case 'z' -> {
                        pos++;
                        while (pos < src.length() && Character.isWhitespace(src.charAt(pos))) {
                            if (src.charAt(pos) == '\n') line++;
                            pos++;
                        }
                    }
                    default -> {
                        if (Character.isDigit(e)) {
                            int v = 0, n = 0;
                            while (n < 3 && Character.isDigit(ch(0))) {
                                v = v * 10 + (ch(0) - '0');
                                pos++;
                                n++;
                            }
                            if (v > 255) throw error("decimal escape too large");
                            sb.append((char) v);
                        } else {
                            throw error("invalid escape sequence '\\" + e + "'");
                        }
                    }
                }
                continue;
            }
            sb.append(c);
            pos++;
        }
        type = STRING;
        text = sb.toString();
    }
}
