package de.marcel1853.crazypc.lua;

/** Grundoperationen der Lua-Semantik (Metatabellen, Vergleiche, Umwandlungen). */
public final class Lua {
    private Lua() {
    }

    public static final Object[] NONE = Ast.NONE;

    public static String type(Object v) {
        if (v == null) return "nil";
        if (v instanceof Boolean) return "boolean";
        if (v instanceof Double) return "number";
        if (v instanceof String) return "string";
        if (v instanceof LuaTable) return "table";
        if (v instanceof LuaFunction) return "function";
        if (v instanceof Coroutine) return "thread";
        if (v instanceof Number) return "number";
        return "userdata";
    }

    public static boolean isTrue(Object v) {
        return v != null && v != Boolean.FALSE && !(v instanceof Boolean b && !b);
    }

    // ------------------------------------------------------------------
    // Zahlen
    // ------------------------------------------------------------------

    public static Double toNumber(Object v) {
        if (v instanceof Double d) return d;
        if (v instanceof Number n) return n.doubleValue();
        if (v instanceof String s) return parseNumber(s, 10);
        return null;
    }

    public static Double parseNumber(String s, int base) {
        s = s.trim();
        if (s.isEmpty()) return null;
        try {
            if (base == 10) {
                boolean neg = false;
                String t = s;
                if (t.startsWith("-")) {
                    neg = true;
                    t = t.substring(1);
                } else if (t.startsWith("+")) {
                    t = t.substring(1);
                }
                if (t.startsWith("0x") || t.startsWith("0X")) {
                    String h = t.substring(2);
                    if (h.isEmpty()) return null;
                    double v = 0;
                    for (int i = 0; i < h.length(); i++) {
                        int d = Character.digit(h.charAt(i), 16);
                        if (d < 0) return null;
                        v = v * 16 + d;
                    }
                    return neg ? -v : v;
                }
                char c0 = t.isEmpty() ? ' ' : t.charAt(0);
                if (!(Character.isDigit(c0) || c0 == '.')) return null;
                char last = s.charAt(s.length() - 1);
                if (last == 'd' || last == 'D' || last == 'f' || last == 'F') return null;
                return Double.parseDouble(s);
            }
            boolean neg = s.startsWith("-");
            if (neg) s = s.substring(1);
            if (s.isEmpty()) return null;
            double v = 0;
            for (int i = 0; i < s.length(); i++) {
                int d = Character.digit(s.charAt(i), base);
                if (d < 0) return null;
                v = v * base + d;
            }
            return neg ? -v : v;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static String numberToString(double d) {
        if (d == (long) d && Math.abs(d) < 1e15) {
            if (d == 0 && 1 / d < 0) return "-0";
            return Long.toString((long) d);
        }
        if (Double.isNaN(d)) return d > 0 ? "nan" : "nan";
        if (Double.isInfinite(d)) return d > 0 ? "inf" : "-inf";
        return formatG(d, 14);
    }

    /** Entspricht C-printf "%.{prec}g". */
    public static String formatG(double d, int prec) {
        if (d == 0) return "0";
        if (Double.isNaN(d)) return "nan";
        if (Double.isInfinite(d)) return d > 0 ? "inf" : "-inf";
        if (prec == 0) prec = 1;
        int exp = (int) Math.floor(Math.log10(Math.abs(d)));
        String s;
        if (exp < -4 || exp >= prec) {
            s = String.format(java.util.Locale.ROOT, "%." + (prec - 1) + "e", d);
            // Mantisse kürzen, Exponent im C-Format
            int e = s.indexOf('e');
            String mant = stripZeros(s.substring(0, e));
            String ex = s.substring(e + 1);
            int ev = Integer.parseInt(ex);
            s = mant + "e" + (ev < 0 ? "-" : "+") + (Math.abs(ev) < 10 ? "0" : "") + Math.abs(ev);
        } else {
            s = String.format(java.util.Locale.ROOT, "%." + Math.max(0, prec - 1 - exp) + "f", d);
            s = stripZeros(s);
        }
        return s;
    }

    private static String stripZeros(String s) {
        if (s.indexOf('.') < 0) return s;
        int end = s.length();
        while (end > 0 && s.charAt(end - 1) == '0') end--;
        if (end > 0 && s.charAt(end - 1) == '.') end--;
        return s.substring(0, end);
    }

    // ------------------------------------------------------------------
    // tostring
    // ------------------------------------------------------------------

    public static String tostringRaw(Object v) {
        if (v == null) return "nil";
        if (v instanceof String s) return s;
        if (v instanceof Double d) return numberToString(d);
        if (v instanceof Boolean b) return b ? "true" : "false";
        if (v instanceof LuaFunction f) {
            if (f instanceof Ast.Closure) return "function: 0x" + Integer.toHexString(System.identityHashCode(v));
            return "function: builtin: 0x" + Integer.toHexString(System.identityHashCode(v));
        }
        return type(v) + ": 0x" + Integer.toHexString(System.identityHashCode(v));
    }

    public static String tostring(LuaState L, Object v) {
        Object mm = getMetamethod(L, v, "__tostring");
        if (mm != null) {
            Object r = first(call(L, mm, new Object[]{v}));
            if (!(r instanceof String) && !(r instanceof Double)) throw new LuaError("'__tostring' must return a string");
            return tostringRaw(r);
        }
        if (v instanceof LuaTable t && t.metatable != null && t.metatable.get("__name") instanceof String n) {
            return n + ": 0x" + Integer.toHexString(System.identityHashCode(v));
        }
        return tostringRaw(v);
    }

    public static Object first(Object[] r) {
        return r.length > 0 ? r[0] : null;
    }

    // ------------------------------------------------------------------
    // Metatabellen
    // ------------------------------------------------------------------

    public static LuaTable getMetatable(LuaState L, Object v) {
        if (v instanceof LuaTable t) return t.metatable;
        if (v instanceof String) return L.stringMeta;
        return null;
    }

    public static Object getMetamethod(LuaState L, Object v, String event) {
        LuaTable mt = getMetatable(L, v);
        return mt == null ? null : mt.get(event);
    }

    public static Object index(LuaState L, Object obj, Object key) {
        for (int loop = 0; loop < 100; loop++) {
            Object handler;
            if (obj instanceof LuaTable t) {
                Object v = t.get(key);
                if (v != null) return v;
                if (t.metatable == null) return null;
                handler = t.metatable.get("__index");
                if (handler == null) return null;
            } else {
                handler = getMetamethod(L, obj, "__index");
                if (handler == null) throw new LuaError("attempt to index a " + type(obj) + " value");
            }
            if (handler instanceof LuaFunction f) return first(f.call(L, new Object[]{obj, key}));
            obj = handler;
        }
        throw new LuaError("'__index' chain too long; possible loop");
    }

    public static void setIndex(LuaState L, Object obj, Object key, Object value) {
        for (int loop = 0; loop < 100; loop++) {
            Object handler;
            if (obj instanceof LuaTable t) {
                if (t.metatable == null || t.get(key) != null) {
                    L.checkTableSet(t, key, value);
                    t.set(key, value);
                    return;
                }
                handler = t.metatable.get("__newindex");
                if (handler == null) {
                    L.checkTableSet(t, key, value);
                    t.set(key, value);
                    return;
                }
            } else {
                handler = getMetamethod(L, obj, "__newindex");
                if (handler == null) throw new LuaError("attempt to index a " + type(obj) + " value");
            }
            if (handler instanceof LuaFunction f) {
                f.call(L, new Object[]{obj, key, value});
                return;
            }
            obj = handler;
        }
        throw new LuaError("'__newindex' chain too long; possible loop");
    }

    public static Object[] call(LuaState L, Object fn, Object[] args) {
        if (fn instanceof LuaFunction f) return f.call(L, args);
        Object mm = getMetamethod(L, fn, "__call");
        if (mm == null) throw new LuaError("attempt to call a " + type(fn) + " value");
        Object[] a = new Object[args.length + 1];
        a[0] = fn;
        System.arraycopy(args, 0, a, 1, args.length);
        return call(L, mm, a);
    }

    // ------------------------------------------------------------------
    // Arithmetik
    // ------------------------------------------------------------------

    /** Rest wie in Lua: hat das Vorzeichen des Teilers. */
    static double mod(double p, double q) {
        if (q == 0) return Double.NaN;
        double m = p % q;
        return m != 0 && m < 0 != q < 0 ? m + q : m;
    }

    public static Object arith(LuaState L, String op, Object a, Object b) {
        Double x = toNumber(a), y = toNumber(b);
        if (x != null && y != null) {
            double p = x, q = y;
            switch (op) {
                case "add": return p + q;
                case "sub": return p - q;
                case "mul": return p * q;
                case "div": return p / q;
                case "mod": return mod(p, q);
                case "pow": return Math.pow(p, q);
                case "idiv": return Math.floor(p / q);
                case "unm": return -p;
                case "band": return (double) (toInt(p) & toInt(q));
                case "bor": return (double) (toInt(p) | toInt(q));
                case "bxor": return (double) (toInt(p) ^ toInt(q));
                case "shl": { long s = toInt(q); return (double) (s >= 64 ? 0 : s <= -64 ? 0 : s >= 0 ? toInt(p) << s : toInt(p) >>> -s); }
                case "shr": { long s = toInt(q); return (double) (s >= 64 ? 0 : s <= -64 ? 0 : s >= 0 ? toInt(p) >>> s : toInt(p) << -s); }
                case "bnot": return (double) (~toInt(p));
                default:
            }
        }
        Object mm = getMetamethod(L, a, "__" + op);
        if (mm == null) mm = getMetamethod(L, b, "__" + op);
        if (mm != null) return first(call(L, mm, new Object[]{a, b}));
        Object bad = x == null ? a : b;
        if (op.startsWith("b") || op.equals("shl") || op.equals("shr")) {
            throw new LuaError("attempt to perform bitwise operation on a " + type(bad) + " value");
        }
        throw new LuaError("attempt to perform arithmetic on a " + type(bad) + " value");
    }

    private static long toInt(double d) {
        if (d != Math.floor(d) || Double.isInfinite(d)) throw new LuaError("number has no integer representation");
        return (long) d;
    }

    public static Object concat(LuaState L, Object a, Object b) {
        if ((a instanceof String || a instanceof Double) && (b instanceof String || b instanceof Double)) {
            String s = tostringRaw(a);
            String t = tostringRaw(b);
            long len = (long) s.length() + t.length();
            L.checkStringLength(len);
            return s.concat(t);
        }
        Object mm = getMetamethod(L, a, "__concat");
        if (mm == null) mm = getMetamethod(L, b, "__concat");
        if (mm != null) return first(call(L, mm, new Object[]{a, b}));
        Object bad = (a instanceof String || a instanceof Double) ? b : a;
        throw new LuaError("attempt to concatenate a " + type(bad) + " value");
    }

    public static Object len(LuaState L, Object v, String desc) {
        if (v instanceof String s) return (double) s.length();
        Object mm = getMetamethod(L, v, "__len");
        if (mm != null) return first(call(L, mm, new Object[]{v}));
        if (v instanceof LuaTable t) return (double) t.length();
        throw new LuaError("attempt to get length of a " + type(v) + " value" + (desc != null ? " (" + desc + ")" : ""));
    }

    // ------------------------------------------------------------------
    // Vergleiche
    // ------------------------------------------------------------------

    public static boolean rawEquals(Object a, Object b) {
        if (a == b) return true;
        if (a == null || b == null) return false;
        if (a instanceof Double x && b instanceof Double y) return x.doubleValue() == y.doubleValue();
        if (a instanceof String || a instanceof Boolean) return a.equals(b);
        return false;
    }

    public static boolean eq(LuaState L, Object a, Object b) {
        if (rawEquals(a, b)) return true;
        if (a instanceof LuaTable && b instanceof LuaTable) {
            Object mm = getMetamethod(L, a, "__eq");
            if (mm == null) mm = getMetamethod(L, b, "__eq");
            if (mm != null) return isTrue(first(call(L, mm, new Object[]{a, b})));
        }
        return false;
    }

    public static boolean lt(LuaState L, Object a, Object b) {
        if (a instanceof Double x && b instanceof Double y) return x < y;
        if (a instanceof String x && b instanceof String y) return x.compareTo(y) < 0;
        Object mm = getMetamethod(L, a, "__lt");
        if (mm == null) mm = getMetamethod(L, b, "__lt");
        if (mm != null) return isTrue(first(call(L, mm, new Object[]{a, b})));
        throw compareError(a, b);
    }

    public static boolean le(LuaState L, Object a, Object b) {
        if (a instanceof Double x && b instanceof Double y) return x <= y;
        if (a instanceof String x && b instanceof String y) return x.compareTo(y) <= 0;
        Object mm = getMetamethod(L, a, "__le");
        if (mm == null) mm = getMetamethod(L, b, "__le");
        if (mm != null) return isTrue(first(call(L, mm, new Object[]{a, b})));
        mm = getMetamethod(L, a, "__lt");
        if (mm == null) mm = getMetamethod(L, b, "__lt");
        if (mm != null) return !isTrue(first(call(L, mm, new Object[]{b, a})));
        throw compareError(a, b);
    }

    private static LuaError compareError(Object a, Object b) {
        String ta = type(a), tb = type(b);
        if (ta.equals(tb)) return new LuaError("attempt to compare two " + ta + " values");
        return new LuaError("attempt to compare " + ta + " with " + tb);
    }
}
