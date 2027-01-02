package de.marcel1853.crazypc.lua;

import java.util.Arrays;

import static de.marcel1853.crazypc.lua.Args.*;

/** Lua-Standardbibliothek: Basis, string, table, math, coroutine. */
final class Stdlib {
    private Stdlib() {
    }

    static void install(LuaState L) {
        LuaTable G = L.globals;
        G.put("_G", G);
        G.put("_VERSION", "Lua 5.2");
        base(L, G);
        G.put("string", StringLib.string(L));
        LuaTable tableLib = TableLib.table();
        tableLib.put("unpack", G.get("unpack"));
        G.put("table", tableLib);
        G.put("math", TableLib.math());
        G.put("coroutine", TableLib.coroutine());
        L.stringMeta = new LuaTable();
        L.stringMeta.put("__index", G.get("string"));
    }

    private static void reg(LuaTable t, String name, LuaFunction.Body body) {
        t.put(name, LuaFunction.of(name, body));
    }

    // ==================================================================
    // Basis
    // ==================================================================

    private static void base(LuaState L, LuaTable G) {
        reg(G, "type", (s, a) -> {
            if (a.length == 0) throw badArg(0, "type", "value", null);
            return ret(Lua.type(a[0]));
        });
        reg(G, "tostring", (s, a) -> ret(Lua.tostring(s, arg(a, 0))));
        reg(G, "tonumber", (s, a) -> {
            Object v = arg(a, 0);
            if (a.length > 1 && a[1] != null) {
                int base = checkInt(a, 1, "tonumber");
                if (base < 2 || base > 36) throw new LuaError("bad argument #2 to 'tonumber' (base out of range)");
                return ret(Lua.parseNumber(checkString(a, 0, "tonumber").toLowerCase(), base));
            }
            return ret(Lua.toNumber(v));
        });
        LuaFunction next = LuaFunction.of("next", (s, a) -> {
            Object[] r = checkTable(a, 0, "next").next(arg(a, 1));
            return r == null ? ret((Object) null) : r;
        });
        L.nextFunction = next;
        G.put("next", next);
        reg(G, "pairs", (s, a) -> {
            Object t = arg(a, 0);
            Object mm = Lua.getMetamethod(s, t, "__pairs");
            if (mm != null) {
                Object[] r = Lua.call(s, mm, new Object[]{t});
                return new Object[]{arg(r, 0), arg(r, 1), arg(r, 2)};
            }
            checkTable(a, 0, "pairs");
            return ret(next, t, null);
        });
        LuaFunction ipairsIter = LuaFunction.of("ipairs_iter", (s, a) -> {
            double i = checkNumber(a, 1, "ipairs") + 1;
            Object t = a[0];
            Object v = t instanceof LuaTable tt && tt.metatable == null ? tt.get((int) i) : Lua.index(s, t, i);
            return v == null ? ret((Object) null) : ret(i, v);
        });
        reg(G, "ipairs", (s, a) -> {
            if (a.length == 0) throw badArg(0, "ipairs", "table", null);
            return ret(ipairsIter, a[0], 0.0);
        });
        reg(G, "rawget", (s, a) -> ret(checkTable(a, 0, "rawget").get(arg(a, 1))));
        reg(G, "rawset", (s, a) -> {
            LuaTable t = checkTable(a, 0, "rawset");
            s.checkTableSet(t, arg(a, 1), arg(a, 2));
            t.set(arg(a, 1), arg(a, 2));
            return ret(t);
        });
        reg(G, "rawequal", (s, a) -> ret(Lua.rawEquals(arg(a, 0), arg(a, 1))));
        reg(G, "rawlen", (s, a) -> {
            Object v = arg(a, 0);
            if (v instanceof LuaTable t) return ret((double) t.length());
            if (v instanceof String str) return ret((double) str.length());
            throw new LuaError("table or string expected");
        });
        reg(G, "setmetatable", (s, a) -> {
            LuaTable t = checkTable(a, 0, "setmetatable");
            Object mt = arg(a, 1);
            if (mt != null && !(mt instanceof LuaTable)) throw badArg(1, "setmetatable", "nil or table", mt);
            if (t.metatable != null && t.metatable.get("__metatable") != null) {
                throw new LuaError("cannot change a protected metatable");
            }
            t.metatable = (LuaTable) mt;
            return ret(t);
        });
        reg(G, "getmetatable", (s, a) -> {
            LuaTable mt = Lua.getMetatable(s, arg(a, 0));
            if (mt == null) return ret((Object) null);
            Object prot = mt.get("__metatable");
            return ret(prot != null ? prot : mt);
        });
        reg(G, "assert", (s, a) -> {
            if (!Lua.isTrue(arg(a, 0))) {
                if (a.length > 1) throw new LuaError(a[1], !(a[1] instanceof String));
                throw new LuaError("assertion failed!");
            }
            return a;
        });
        reg(G, "error", (s, a) -> {
            Object v = arg(a, 0);
            int level = optInt(a, 1, "error", 1);
            // Bei Stufe 0 oder Nicht-Strings keine Position voranstellen
            LuaError e = new LuaError(v, level <= 0 || !(v instanceof String));
            e.skip = Math.max(0, level - 1);
            throw e;
        });
        reg(G, "pcall", (s, a) -> {
            if (a.length == 0) throw badArg(0, "pcall", "value", null);
            int depth = s.depth;
            try {
                Object[] r = Lua.call(s, a[0], Arrays.copyOfRange(a, 1, a.length));
                Object[] out = new Object[r.length + 1];
                out[0] = Boolean.TRUE;
                System.arraycopy(r, 0, out, 1, r.length);
                return out;
            } catch (LuaError e) {
                s.depth = depth;
                return ret(Boolean.FALSE, e.value);
            } catch (StackOverflowError e) {
                s.depth = depth;
                return ret(Boolean.FALSE, "stack overflow");
            } catch (RuntimeException e) {   // Fehler in einer direkt aufgerufenen Java-Funktion
                s.depth = depth;
                return ret(Boolean.FALSE, e.toString());
            }
        });
        reg(G, "xpcall", (s, a) -> {
            Object handler = arg(a, 1);
            int depth = s.depth;
            try {
                Object[] r = Lua.call(s, arg(a, 0), a.length > 2 ? Arrays.copyOfRange(a, 2, a.length) : Lua.NONE);
                Object[] out = new Object[r.length + 1];
                out[0] = Boolean.TRUE;
                System.arraycopy(r, 0, out, 1, r.length);
                return out;
            } catch (LuaError e) {
                s.depth = depth;
                Object[] h = Lua.call(s, handler, new Object[]{e.value});
                return ret(Boolean.FALSE, Lua.first(h));
            } catch (StackOverflowError e) {
                s.depth = depth;
                return ret(Boolean.FALSE, "stack overflow");
            } catch (RuntimeException e) {   // Fehler in einer direkt aufgerufenen Java-Funktion
                s.depth = depth;
                return ret(Boolean.FALSE, e.toString());
            }
        });
        reg(G, "select", (s, a) -> {
            Object n = arg(a, 0);
            if ("#".equals(n)) return ret((double) (a.length - 1));
            int i = checkInt(a, 0, "select");
            if (i < 0) i = a.length + i;
            else if (i == 0) throw new LuaError("bad argument #1 to 'select' (index out of range)");
            if (i < 1) throw new LuaError("bad argument #1 to 'select' (index out of range)");
            if (i >= a.length) return Lua.NONE;
            return Arrays.copyOfRange(a, i, a.length);
        });
        LuaFunction unpack = LuaFunction.of("unpack", (s, a) -> {
            LuaTable t = checkTable(a, 0, "unpack");
            int i = optInt(a, 1, "unpack", 1);
            int j = a.length > 2 && a[2] != null ? checkInt(a, 2, "unpack") : t.length();
            if (j < i) return Lua.NONE;
            if (j - i >= 100000) throw new LuaError("too many results to unpack");
            Object[] r = new Object[j - i + 1];
            for (int k = i; k <= j; k++) r[k - i] = t.get(k);
            return r;
        });
        G.put("unpack", unpack);
        reg(G, "load", (s, a) -> {
            Object chunk = arg(a, 0);
            String name = optString(a, 1, "load", "=(load)");
            if (name.startsWith("=") || name.startsWith("@")) name = name.substring(1);
            LuaTable env = arg(a, 3) instanceof LuaTable t ? t : null;
            String src;
            if (chunk instanceof String str) {
                src = str;
            } else if (chunk instanceof LuaFunction f) {
                StringBuilder sb = new StringBuilder();
                while (true) {
                    Object piece = Lua.first(f.call(s, Lua.NONE));
                    if (piece == null || "".equals(piece)) break;
                    sb.append(Lua.tostringRaw(piece));
                }
                src = sb.toString();
            } else {
                throw badArg(0, "load", "string", chunk);
            }
            try {
                if (s.onLoad != null) s.onLoad.accept(src, env);
                return ret(s.load(src, name, env));
            } catch (LuaError e) {
                return ret(null, e.value);
            }
        });
        G.put("loadstring", G.get("load"));
        reg(G, "collectgarbage", (s, a) -> ret(0.0));
    }
}
