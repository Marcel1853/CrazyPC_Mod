package de.marcel1853.crazypc.lua;

import java.util.Arrays;
import java.util.Random;

import static de.marcel1853.crazypc.lua.Args.*;

/** Lua-Bibliotheken table, math und coroutine. */
final class TableLib {
    private TableLib() {
    }

    private static void reg(LuaTable t, String name, LuaFunction.Body body) {
        t.put(name, LuaFunction.of(name, body));
    }

    // ==================================================================
    // table
    // ==================================================================

    static LuaTable table() {
        LuaTable t = new LuaTable();
        reg(t, "insert", (s, a) -> {
            LuaTable tb = checkTable(a, 0, "insert");
            if (a.length == 2) {
                s.checkTableSet(tb, null, a[1]);
                tb.set(tb.length() + 1, a[1]);
            } else if (a.length >= 3) {
                int n = tb.length();
                int pos = checkInt(a, 1, "insert");
                if (pos < 1 || pos > n + 1) throw new LuaError("bad argument #2 to 'insert' (position out of bounds)");
                s.checkTableSet(tb, null, a[2]);
                tb.insert(pos, a[2]);
            } else {
                throw new LuaError("wrong number of arguments to 'insert'");
            }
            return Lua.NONE;
        });
        reg(t, "remove", (s, a) -> {
            LuaTable tb = checkTable(a, 0, "remove");
            int n = tb.length();
            if (a.length < 2 || a[1] == null) {
                if (n == 0) return ret((Object) null);
                return ret(tb.remove(n));
            }
            int pos = checkInt(a, 1, "remove");
            if (n == 0 && (pos == 0 || pos == n)) return ret(tb.get(pos));
            if (pos < 1 || pos > n + 1) throw new LuaError("bad argument #2 to 'remove' (position out of bounds)");
            return ret(tb.remove(pos));
        });
        reg(t, "concat", (s, a) -> {
            LuaTable tb = checkTable(a, 0, "concat");
            String sep = optString(a, 1, "concat", "");
            int i = optInt(a, 2, "concat", 1);
            int j = a.length > 3 && a[3] != null ? checkInt(a, 3, "concat") : tb.length();
            StringBuilder sb = new StringBuilder();
            for (int k = i; k <= j; k++) {
                Object v = tb.get(k);
                if (!(v instanceof String || v instanceof Double)) {
                    throw new LuaError("invalid value (at index " + k + ") in table for 'concat'");
                }
                if (k > i) sb.append(sep);
                sb.append(Lua.tostringRaw(v));
                s.checkStringLength(sb.length());
            }
            return ret(sb.toString());
        });
        reg(t, "pack", (s, a) -> {
            LuaTable tb = new LuaTable(a.length, 1);
            for (int i = 0; i < a.length; i++) tb.set(i + 1, a[i]);
            tb.put("n", (double) a.length);
            return ret(tb);
        });
        reg(t, "sort", (s, a) -> {
            LuaTable tb = checkTable(a, 0, "sort");
            Object cmp = arg(a, 1);
            int n = tb.length();
            Object[] arr = new Object[n];
            for (int i = 0; i < n; i++) arr[i] = tb.get(i + 1);
            sort(s, cmp, arr, new Object[n], 0, n);
            for (int i = 0; i < n; i++) tb.set(i + 1, arr[i]);
            return Lua.NONE;
        });
        return t;
    }

    /**
     * Mischsortieren: fragt den Vergleich nur einmal je Paar, während Arrays.sort zwei Fragen bräuchte (kleiner und größer).
     * Ein widersprüchlicher Vergleich ergibt nur eine falsche Reihenfolge, keinen Fehler.
     */
    private static void sort(LuaState s, Object cmp, Object[] arr, Object[] tmp, int from, int to) {
        if (to - from < 2) return;
        int mid = (from + to) >>> 1;
        sort(s, cmp, arr, tmp, from, mid);
        sort(s, cmp, arr, tmp, mid, to);
        if (!less(s, cmp, arr[mid], arr[mid - 1])) return;   // schon in der richtigen Reihenfolge
        System.arraycopy(arr, from, tmp, from, mid - from);
        int l = from, r = mid, out = from;
        while (l < mid && r < to) arr[out++] = less(s, cmp, arr[r], tmp[l]) ? arr[r++] : tmp[l++];
        System.arraycopy(tmp, l, arr, out, mid - l);
    }

    private static boolean less(LuaState s, Object cmp, Object x, Object y) {
        s.step();
        return cmp == null ? Lua.lt(s, x, y) : Lua.isTrue(Lua.first(Lua.call(s, cmp, new Object[]{x, y})));
    }

    // ==================================================================
    // math
    // ==================================================================

    static LuaTable math() {
        LuaTable t = new LuaTable();
        Random rnd = new Random();
        t.put("pi", Math.PI);
        t.put("huge", Double.POSITIVE_INFINITY);
        t.put("maxinteger", 9007199254740991.0);
        t.put("mininteger", -9007199254740991.0);
        reg(t, "floor", (s, a) -> ret(Math.floor(checkNumber(a, 0, "floor"))));
        reg(t, "ceil", (s, a) -> ret(Math.ceil(checkNumber(a, 0, "ceil"))));
        reg(t, "abs", (s, a) -> ret(Math.abs(checkNumber(a, 0, "abs"))));
        reg(t, "sqrt", (s, a) -> ret(Math.sqrt(checkNumber(a, 0, "sqrt"))));
        reg(t, "sin", (s, a) -> ret(Math.sin(checkNumber(a, 0, "sin"))));
        reg(t, "cos", (s, a) -> ret(Math.cos(checkNumber(a, 0, "cos"))));
        reg(t, "tan", (s, a) -> ret(Math.tan(checkNumber(a, 0, "tan"))));
        reg(t, "asin", (s, a) -> ret(Math.asin(checkNumber(a, 0, "asin"))));
        reg(t, "acos", (s, a) -> ret(Math.acos(checkNumber(a, 0, "acos"))));
        reg(t, "atan", (s, a) -> ret(a.length > 1 && a[1] != null
                ? Math.atan2(checkNumber(a, 0, "atan"), checkNumber(a, 1, "atan"))
                : Math.atan(checkNumber(a, 0, "atan"))));
        reg(t, "atan2", (s, a) -> ret(Math.atan2(checkNumber(a, 0, "atan2"), checkNumber(a, 1, "atan2"))));
        reg(t, "exp", (s, a) -> ret(Math.exp(checkNumber(a, 0, "exp"))));
        reg(t, "log", (s, a) -> {
            double x = checkNumber(a, 0, "log");
            if (a.length > 1 && a[1] != null) return ret(Math.log(x) / Math.log(checkNumber(a, 1, "log")));
            return ret(Math.log(x));
        });
        reg(t, "log10", (s, a) -> ret(Math.log10(checkNumber(a, 0, "log10"))));
        reg(t, "pow", (s, a) -> ret(Math.pow(checkNumber(a, 0, "pow"), checkNumber(a, 1, "pow"))));
        reg(t, "fmod", (s, a) -> ret(checkNumber(a, 0, "fmod") % checkNumber(a, 1, "fmod")));
        reg(t, "modf", (s, a) -> {
            double x = checkNumber(a, 0, "modf");
            double ip = x >= 0 ? Math.floor(x) : Math.ceil(x);
            return ret(ip, Double.isInfinite(x) ? 0.0 : x - ip);
        });
        reg(t, "deg", (s, a) -> ret(Math.toDegrees(checkNumber(a, 0, "deg"))));
        reg(t, "rad", (s, a) -> ret(Math.toRadians(checkNumber(a, 0, "rad"))));
        reg(t, "min", (s, a) -> {
            double m = checkNumber(a, 0, "min");
            for (int i = 1; i < a.length; i++) m = Math.min(m, checkNumber(a, i, "min"));
            return ret(m);
        });
        reg(t, "max", (s, a) -> {
            double m = checkNumber(a, 0, "max");
            for (int i = 1; i < a.length; i++) m = Math.max(m, checkNumber(a, i, "max"));
            return ret(m);
        });
        reg(t, "random", (s, a) -> {
            if (a.length == 0) return ret(rnd.nextDouble());
            long lo = 1, hi;
            if (a.length == 1) {
                hi = (long) checkNumber(a, 0, "random");
            } else {
                lo = (long) checkNumber(a, 0, "random");
                hi = (long) checkNumber(a, 1, "random");
            }
            if (lo > hi) throw new LuaError("bad argument to 'random' (interval is empty)");
            return ret((double) (lo + (long) (rnd.nextDouble() * (hi - lo + 1))));
        });
        reg(t, "randomseed", (s, a) -> {
            rnd.setSeed((long) optNumber(a, 0, "randomseed", System.nanoTime()));
            return Lua.NONE;
        });
        return t;
    }

    // ==================================================================
    // coroutine
    // ==================================================================

    static LuaTable coroutine() {
        LuaTable t = new LuaTable();
        reg(t, "create", (s, a) -> ret(new Coroutine(s, checkFunction(a, 0, "create"))));
        reg(t, "resume", (s, a) -> {
            if (!(arg(a, 0) instanceof Coroutine co)) throw badArg(0, "resume", "coroutine", arg(a, 0));
            try {
                Object[] r = co.resume(Arrays.copyOfRange(a, 1, Math.max(1, a.length)));
                Object[] out = new Object[r.length + 1];
                out[0] = Boolean.TRUE;
                System.arraycopy(r, 0, out, 1, r.length);
                return out;
            } catch (LuaError e) {
                return ret(Boolean.FALSE, e.value);
            }
        });
        reg(t, "yield", (s, a) -> Coroutine.yield(s, a));
        reg(t, "status", (s, a) -> {
            if (!(arg(a, 0) instanceof Coroutine co)) throw badArg(0, "status", "coroutine", arg(a, 0));
            return ret(co.statusName());
        });
        reg(t, "close", (s, a) -> {
            if (!(arg(a, 0) instanceof Coroutine co)) throw badArg(0, "close", "coroutine", arg(a, 0));
            co.close();
            return ret(Boolean.TRUE);
        });
        reg(t, "running", (s, a) -> ret(s.current, s.current == null));
        reg(t, "isyieldable", (s, a) -> ret(s.current != null));
        reg(t, "wrap", (s, a) -> {
            Coroutine co = new Coroutine(s, checkFunction(a, 0, "wrap"));
            return ret(LuaFunction.of("wrap", (s2, a2) -> {
                try {
                    return co.resume(a2);
                } catch (LuaError e) {
                    throw new LuaError(e.value, true);
                }
            }));
        });
        return t;
    }
}
