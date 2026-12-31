package de.marcel1853.crazypc.lua;

import java.util.Arrays;
import java.util.Random;

import static de.marcel1853.crazypc.lua.Args.*;

/** Lua-Bibliothek string (inkl. format und Muster). */
final class StringLib {
    private StringLib() {
    }

    private static void reg(LuaTable t, String name, LuaFunction.Body body) {
        t.put(name, LuaFunction.of(name, body));
    }

    // ==================================================================
    // string
    // ==================================================================

    private static int posrelat(int pos, int len) {
        if (pos >= 0) return pos;
        if (-pos > len) return 0;
        return len + pos + 1;
    }

    static LuaTable string(LuaState L0) {
        LuaTable t = new LuaTable();
        reg(t, "len", (s, a) -> ret((double) checkString(a, 0, "len").length()));
        reg(t, "sub", (s, a) -> {
            String str = checkString(a, 0, "sub");
            int len = str.length();
            int i = posrelat(optInt(a, 1, "sub", 1), len);
            int j = posrelat(optInt(a, 2, "sub", -1), len);
            if (i < 1) i = 1;
            if (j > len) j = len;
            return ret(i <= j ? str.substring(i - 1, j) : "");
        });
        reg(t, "upper", (s, a) -> ret(checkString(a, 0, "upper").toUpperCase(java.util.Locale.ROOT)));
        reg(t, "lower", (s, a) -> ret(checkString(a, 0, "lower").toLowerCase(java.util.Locale.ROOT)));
        reg(t, "reverse", (s, a) -> ret(new StringBuilder(checkString(a, 0, "reverse")).reverse().toString()));
        reg(t, "rep", (s, a) -> {
            String str = checkString(a, 0, "rep");
            int n = checkInt(a, 1, "rep");
            String sep = optString(a, 2, "rep", "");
            if (n <= 0 || str.isEmpty() && sep.isEmpty()) return ret("");
            s.checkStringLength((long) (str.length() + sep.length()) * n);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < n; i++) {
                if (i > 0) sb.append(sep);
                sb.append(str);
            }
            return ret(sb.toString());
        });
        reg(t, "byte", (s, a) -> {
            String str = checkString(a, 0, "byte");
            int len = str.length();
            int i = posrelat(optInt(a, 1, "byte", 1), len);
            int j = posrelat(a.length > 2 && a[2] != null ? checkInt(a, 2, "byte") : i, len);
            if (i < 1) i = 1;
            if (j > len) j = len;
            if (i > j) return Lua.NONE;
            Object[] r = new Object[j - i + 1];
            for (int k = i; k <= j; k++) r[k - i] = (double) (str.charAt(k - 1) & 0xFF);
            return r;
        });
        reg(t, "char", (s, a) -> {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < a.length; i++) {
                int c = checkInt(a, i, "char");
                if (c < 0 || c > 255) throw new LuaError("bad argument #" + (i + 1) + " to 'char' (value out of range)");
                sb.append((char) c);
            }
            return ret(sb.toString());
        });
        reg(t, "format", (s, a) -> ret(format(s, a)));
        reg(t, "find", (s, a) -> find(s, a, true));
        reg(t, "match", (s, a) -> find(s, a, false));
        reg(t, "gmatch", (s, a) -> {
            String src = checkString(a, 0, "gmatch");
            String pat = checkString(a, 1, "gmatch");
            int[] pos = {0};
            return ret(LuaFunction.of("gmatch_iter", (s2, a2) -> {
                LuaPatterns ms = new LuaPatterns(s2, src, pat);
                for (int st = pos[0]; st <= src.length(); st++) {
                    ms.reset();
                    int e = ms.match(st, 0);
                    if (e != -1) {
                        pos[0] = e == st ? e + 1 : e;
                        return ms.captures(st, e, true);
                    }
                }
                pos[0] = src.length() + 1;
                return ret((Object) null);
            }));
        });
        reg(t, "gsub", StringLib::gsub);
        return t;
    }

    private static Object[] find(LuaState L, Object[] a, boolean find) {
        String fname = find ? "find" : "match";
        String src = checkString(a, 0, fname);
        String pat = checkString(a, 1, fname);
        int init = posrelat(optInt(a, 2, fname, 1), src.length());
        if (init < 1) init = 1;
        if (init > src.length() + 1) return ret((Object) null);
        boolean plain = find && Lua.isTrue(arg(a, 3));
        if (find && (plain || noSpecials(pat))) {
            int idx = src.indexOf(pat, init - 1);
            if (idx < 0) return ret((Object) null);
            return ret((double) (idx + 1), (double) (idx + pat.length()));
        }
        LuaPatterns ms = new LuaPatterns(L, src, pat);
        boolean anchor = pat.startsWith("^");
        int p = anchor ? 1 : 0;
        int s = init - 1;
        do {
            ms.reset();
            int e = ms.match(s, p);
            if (e != -1) {
                if (find) {
                    Object[] caps = ms.captures(s, e, false);
                    Object[] r = new Object[2 + caps.length];
                    r[0] = (double) (s + 1);
                    r[1] = (double) e;
                    System.arraycopy(caps, 0, r, 2, caps.length);
                    return r;
                }
                return ms.captures(s, e, true);
            }
            s++;
        } while (s <= src.length() && !anchor);
        return ret((Object) null);
    }

    private static boolean noSpecials(String p) {
        for (int i = 0; i < p.length(); i++) if (LuaPatterns.SPECIALS.indexOf(p.charAt(i)) >= 0) return false;
        return true;
    }

    private static Object[] gsub(LuaState L, Object[] a) {
        String src = checkString(a, 0, "gsub");
        String pat = checkString(a, 1, "gsub");
        Object repl = arg(a, 2);
        if (!(repl instanceof String || repl instanceof Double || repl instanceof LuaTable || repl instanceof LuaFunction)) {
            throw badArg(2, "gsub", "string/function/table", repl);
        }
        int maxN = a.length > 3 && a[3] != null ? checkInt(a, 3, "gsub") : Integer.MAX_VALUE;
        boolean anchor = pat.startsWith("^");
        int p = anchor ? 1 : 0;
        LuaPatterns ms = new LuaPatterns(L, src, pat);
        StringBuilder sb = new StringBuilder();
        int s = 0, n = 0;
        while (n < maxN) {
            ms.reset();
            int e = ms.match(s, p);
            if (e != -1) {
                n++;
                Object[] caps = ms.captures(s, e, true);
                Object rv;
                String whole = src.substring(s, e);
                if (repl instanceof LuaTable rt) {
                    rv = Lua.index(L, rt, caps[0]);
                } else if (repl instanceof LuaFunction rf) {
                    rv = Lua.first(rf.call(L, caps));
                } else {
                    String rs = Lua.tostringRaw(repl);
                    StringBuilder r = new StringBuilder();
                    for (int i = 0; i < rs.length(); i++) {
                        char c = rs.charAt(i);
                        if (c == '%' && i + 1 < rs.length()) {
                            char d = rs.charAt(++i);
                            if (d == '0') r.append(whole);
                            else if (Character.isDigit(d)) r.append(Lua.tostringRaw(ms.getCapture(d - '1', s, e)));
                            else if (d == '%') r.append('%');
                            else throw new LuaError("invalid use of '%' in replacement string");
                            L.checkStringLength((long) sb.length() + r.length());
                        } else {
                            r.append(c);
                        }
                    }
                    rv = r.toString();
                }
                if (rv == null || rv == Boolean.FALSE) sb.append(whole);
                else if (rv instanceof String || rv instanceof Double) sb.append(Lua.tostringRaw(rv));
                else throw new LuaError("invalid replacement value (a " + Lua.type(rv) + ")");
                L.checkStringLength(sb.length());
            }
            if (e != -1 && e > s) {
                s = e;
            } else {
                if (s < src.length()) sb.append(src.charAt(s));
                s++;
            }
            if (s > src.length() || anchor) break;
        }
        if (s < src.length()) sb.append(src, s, src.length());
        return ret(sb.toString(), (double) n);
    }

    private static String format(LuaState L, Object[] a) {
        String fmt = checkString(a, 0, "format");
        StringBuilder sb = new StringBuilder();
        int argi = 1;
        for (int i = 0; i < fmt.length(); i++) {
            char c = fmt.charAt(i);
            if (c != '%') {
                sb.append(c);
                continue;
            }
            if (++i >= fmt.length()) throw new LuaError("invalid conversion '%' to 'format'");
            if (fmt.charAt(i) == '%') {
                sb.append('%');
                continue;
            }
            int start = i;
            while (i < fmt.length() && "-+ #0".indexOf(fmt.charAt(i)) >= 0) i++;
            while (i < fmt.length() && Character.isDigit(fmt.charAt(i))) i++;
            if (i < fmt.length() && fmt.charAt(i) == '.') {
                i++;
                while (i < fmt.length() && Character.isDigit(fmt.charAt(i))) i++;
            }
            if (i >= fmt.length()) throw new LuaError("invalid conversion to 'format'");
            char conv = fmt.charAt(i);
            String spec = checkSpec(fmt.substring(start, i), conv);
            int ai = argi++;
            switch (conv) {
                case 'd', 'i' -> {
                    double d = checkNumber(a, ai, "format");
                    if (d != Math.floor(d)) throw new LuaError("bad argument #" + (ai + 1) + " to 'format' (number has no integer representation)");
                    sb.append(integer(spec, Long.toString(Math.abs((long) d)), d < 0));
                }
                case 'u' -> sb.append(integer(spec, Long.toUnsignedString((long) checkNumber(a, ai, "format")), false));
                case 'c' -> sb.append((char) checkInt(a, ai, "format"));
                case 'x', 'X', 'o' -> {
                    long v = (long) checkNumber(a, ai, "format");
                    String digits = conv == 'o' ? Long.toOctalString(v) : Long.toHexString(v);
                    if (spec.contains("#") && v != 0) digits = (conv == 'o' ? "0" : "0x") + digits;
                    sb.append(integer(spec, conv == 'X' ? digits.toUpperCase(java.util.Locale.ROOT) : digits, false));
                }
                case 'e', 'E', 'f', 'F' -> {
                    double d = checkNumber(a, ai, "format");
                    int dot = spec.indexOf('.');
                    int prec = dot >= 0 ? Integer.parseInt("0" + spec.substring(dot + 1)) : 6;
                    boolean finite = !Double.isNaN(d) && !Double.isInfinite(d), minus = d < 0 || d == 0 && 1 / d < 0;
                    String digits = finite ? String.format(java.util.Locale.ROOT, "%." + prec + (conv == 'F' ? 'f' : conv), Math.abs(d)) : Double.isNaN(d) ? "nan" : "inf";
                    String wide = dot >= 0 ? spec.substring(0, dot) : spec;
                    sb.append(integer(finite ? wide : wide.replaceFirst("^([-+ #]*)0+", "$1"), digits, minus));
                }
                case 'g', 'G' -> {
                    double d = checkNumber(a, ai, "format");
                    int dot = spec.indexOf('.');
                    int prec = dot >= 0 ? Integer.parseInt("0" + spec.substring(dot + 1)) : 6;
                    String r = Lua.formatG(d, prec);
                    if (conv == 'G') r = r.toUpperCase(java.util.Locale.ROOT);
                    String widthSpec = dot >= 0 ? spec.substring(0, dot) : spec;
                    sb.append(pad(r, widthSpec));
                }
                case 'a', 'A' -> sb.append(Double.toHexString(checkNumber(a, ai, "format")));
                case 's' -> {
                    String str = Lua.tostring(L, arg(a, ai));
                    if (ai >= a.length) throw badArg(ai, "format", "value", null);
                    int dot = spec.indexOf('.');
                    if (dot >= 0) {
                        int prec = Integer.parseInt("0" + spec.substring(dot + 1));
                        if (str.length() > prec) str = str.substring(0, prec);
                        spec = spec.substring(0, dot);
                    }
                    sb.append(pad(str, spec));
                }
                case 'q' -> {
                    Object v = arg(a, ai);
                    if (v instanceof String str) {
                        sb.append('"');
                        for (int k = 0; k < str.length(); k++) {
                            char ch = str.charAt(k);
                            switch (ch) {
                                case '"' -> sb.append("\\\"");
                                case '\\' -> sb.append("\\\\");
                                case '\n' -> sb.append("\\n");
                                case '\r' -> sb.append("\\r");
                                case '\0' -> sb.append("\\0");
                                default -> {
                                    if (ch < 32 || ch == 127) sb.append('\\').append((int) ch);
                                    else sb.append(ch);
                                }
                            }
                        }
                        sb.append('"');
                    } else {
                        sb.append(Lua.tostringRaw(v));
                    }
                }
                default -> throw new LuaError("invalid option '%" + conv + "' to 'format'");
            }
            L.checkStringLength(sb.length());
        }
        L.checkStringLength(sb.length());
        return sb.toString();
    }

    /** Breite und Genauigkeit haben wie in Lua höchstens zwei Stellen, sonst fräße ein einziges Leerzeichen-Feld den Speicher des Servers. */
    private static String checkSpec(String spec, char conv) {
        if (!spec.matches("[-+ #0]*[0-9]{0,2}(\\.[0-9]{0,2})?")) throw new LuaError("invalid conversion '%" + spec + conv + "' to 'format'");
        return spec;
    }

    /** Ziffern mit Vorzeichen, Mindestzahl an Stellen und Breite, wie printf in C. */
    private static String integer(String spec, String digits, boolean minus) {
        int dot = spec.indexOf('.');
        String wide = dot >= 0 ? spec.substring(0, dot) : spec, flags = wide.replaceFirst("[1-9].*$", "");
        if (dot >= 0) digits = "0".repeat(Math.max(0, Integer.parseInt("0" + spec.substring(dot + 1)) - digits.length())) + digits;
        String sign = minus ? "-" : flags.contains("+") ? "+" : flags.contains(" ") ? " " : "";
        int width = Integer.parseInt("0" + wide.substring(flags.length()));
        if (flags.contains("0") && !flags.contains("-") && dot < 0) digits = "0".repeat(Math.max(0, width - sign.length() - digits.length())) + digits;
        return pad(sign + digits, (flags.contains("-") ? "-" : "") + (width > 0 ? width : ""));
    }

    private static String pad(String s, String spec) {
        boolean left = spec.contains("-");
        String digits = spec.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) return s;
        int w = Integer.parseInt(digits);
        if (s.length() >= w) return s;
        String padding = " ".repeat(w - s.length());
        return left ? s + padding : padding + s;
    }
}
