package com.example.crazybasic;

import static com.example.crazybasic.BasicLanguage.number;
import static com.example.crazybasic.BasicLanguage.text;

import de.marcel1853.crazypc.api.LuaApiException;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Calculates while reading: comparison, + -, * /, value. Not nested deeper than 50 brackets. */
final class Expression {
    private final String s;
    private final BasicLanguage.Run names;
    private int i, depth;

    Expression(String s, BasicLanguage.Run names) {
        this.s = s;
        this.names = names;
    }

    Object single() {
        Object v = compare();
        if (!peek("")) throw new LuaApiException("cannot read: " + s.substring(i));
        return v;
    }

    /** Values separated by , or ; */
    List<Object> list() {
        List<Object> out = new ArrayList<>();
        do out.add(compare()); while (take(",") || take(";"));
        if (!peek("")) throw new LuaApiException("cannot read: " + s.substring(i));
        return out;
    }

    private Object compare() {
        Object a = sum();
        for (String op : new String[]{"<=", ">=", "<>", "=", "<", ">"}) {
            if (!take(op)) continue;
            Object b = sum();
            int c = a instanceof Double x && b instanceof Double y ? Double.compare(x, y) : text(a).compareTo(text(b));
            return switch (op) {
                case "<=" -> c <= 0;
                case ">=" -> c >= 0;
                case "<>" -> c != 0;
                case "=" -> c == 0;
                case "<" -> c < 0;
                default -> c > 0;
            } ? 1.0 : 0.0;
        }
        return a;
    }

    private Object sum() {
        Object a = product();
        while (true) {
            if (take("+")) {
                Object b = product();
                a = a instanceof Double x && b instanceof Double y ? (Object) (x + y) : text(a) + text(b);
            } else if (take("-")) a = number(a) - number(product());
            else return a;
        }
    }

    private Object product() {
        Object a = value();
        while (true) {
            if (take("*")) a = number(a) * number(value());
            else if (take("/")) a = number(a) / number(value());
            else return a;
        }
    }

    private Object value() {
        if (++depth > 50) throw new LuaApiException("too many brackets");
        try {
            if (take("-")) return -number(value());
            if (take("(")) return close(compare());
            if (peek("")) throw new LuaApiException("value expected");
            int from = i;
            if (s.charAt(i) == '"') {
                int end = s.indexOf('"', i + 1);
                if (end < 0) throw new LuaApiException("\" missing");
                i = end + 1;
                return s.substring(from + 1, end);
            }
            while (i < s.length() && (Character.isLetterOrDigit(s.charAt(i)) || s.charAt(i) == '_' || s.charAt(i) == '.')) i++;
            String word = s.substring(from, i).toLowerCase(Locale.ROOT);
            if (word.matches("\\d+(\\.\\d+)?")) return Double.parseDouble(word);
            if (word.isEmpty()) throw new LuaApiException("cannot read: " + s.substring(from));
            if (!take("(")) return names.variable(word);
            List<Object> args = new ArrayList<>();
            if (!peek(")")) do args.add(compare()); while (take(","));
            close(null);
            return names.function(word, args);
        } finally {
            depth--;
        }
    }

    private Object close(Object v) {
        if (!take(")")) throw new LuaApiException(") missing");
        return v;
    }

    /** Skips spaces; "" asks for the end of the text. */
    private boolean peek(String want) {
        while (i < s.length() && s.charAt(i) == ' ') i++;
        return want.isEmpty() ? i >= s.length() : s.startsWith(want, i);
    }

    private boolean take(String want) {
        if (!peek(want)) return false;
        i += want.length();
        return true;
    }
}
