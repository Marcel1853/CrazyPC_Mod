package de.marcel1853.crazypc.lua;

/** Hilfen zum Prüfen von Funktionsargumenten. */
public final class Args {
    private Args() {
    }

    public static Object arg(Object[] a, int i) {
        return i < a.length ? a[i] : null;
    }

    public static LuaError badArg(int i, String fname, String expected, Object got) {
        return new LuaError("bad argument #" + (i + 1) + " to '" + fname + "' (" + expected + " expected, got "
                + (got == null ? "no value" : Lua.type(got)) + ")");
    }

    public static double checkNumber(Object[] a, int i, String fname) {
        Object v = arg(a, i);
        Double d = Lua.toNumber(v);
        if (d == null) throw badArg(i, fname, "number", v);
        return d;
    }

    public static int checkInt(Object[] a, int i, String fname) {
        double d = checkNumber(a, i, fname);
        return (int) Math.floor(d);
    }

    public static double optNumber(Object[] a, int i, String fname, double def) {
        return arg(a, i) == null ? def : checkNumber(a, i, fname);
    }

    public static int optInt(Object[] a, int i, String fname, int def) {
        return arg(a, i) == null ? def : checkInt(a, i, fname);
    }

    public static String checkString(Object[] a, int i, String fname) {
        Object v = arg(a, i);
        if (v instanceof String s) return s;
        if (v instanceof Double d) return Lua.numberToString(d);
        throw badArg(i, fname, "string", v);
    }

    public static String optString(Object[] a, int i, String fname, String def) {
        return arg(a, i) == null ? def : checkString(a, i, fname);
    }

    public static LuaTable checkTable(Object[] a, int i, String fname) {
        Object v = arg(a, i);
        if (v instanceof LuaTable t) return t;
        throw badArg(i, fname, "table", v);
    }

    public static LuaFunction checkFunction(Object[] a, int i, String fname) {
        Object v = arg(a, i);
        if (v instanceof LuaFunction f) return f;
        throw badArg(i, fname, "function", v);
    }

    public static boolean optBoolean(Object[] a, int i, boolean def) {
        Object v = arg(a, i);
        return v == null ? def : Lua.isTrue(v);
    }

    public static boolean checkBoolean(Object[] a, int i, String fname) {
        Object v = arg(a, i);
        if (v instanceof Boolean b) return b;
        throw badArg(i, fname, "boolean", v);
    }

    public static Object[] ret(Object... values) {
        return values;
    }
}
