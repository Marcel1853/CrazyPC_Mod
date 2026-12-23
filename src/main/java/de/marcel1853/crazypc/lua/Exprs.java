package de.marcel1853.crazypc.lua;

import de.marcel1853.crazypc.lua.Ast.*;

import static de.marcel1853.crazypc.lua.Ast.*;

/** Ausdrucksknoten des Syntaxbaums. */
final class Exprs {
    private Exprs() {
    }

    // ===================================================================
    // Ausdrücke
    // ===================================================================

    abstract static class Expr {
        abstract Object eval(Frame f);

        Object[] evalMulti(Frame f) {
            return new Object[]{eval(f)};
        }

        boolean isMulti() {
            return false;
        }

        /** Beschreibung für Fehlermeldungen, z. B. "global 'x'". */
        String describe() {
            return null;
        }
    }

    interface Assignable {
        void assign(Frame f, Object v);
    }

    static final class Const extends Expr {
        final Object v;

        Const(Object v) {
            this.v = v;
        }

        Object eval(Frame f) {
            return v;
        }
    }

    static final class Vararg extends Expr {
        Object eval(Frame f) {
            return f.varargs.length > 0 ? f.varargs[0] : null;
        }

        Object[] evalMulti(Frame f) {
            return f.varargs.clone();
        }

        boolean isMulti() {
            return true;
        }
    }

    static final class LocalGet extends Expr implements Assignable {
        final int slot;
        final String name;

        LocalGet(int slot, String name) {
            this.slot = slot;
            this.name = name;
        }

        Object eval(Frame f) {
            return f.slots[slot].v;
        }

        public void assign(Frame f, Object v) {
            f.slots[slot].v = v;
        }

        String describe() {
            return "local '" + name + "'";
        }
    }

    static final class UpvalGet extends Expr implements Assignable {
        final int idx;
        final String name;

        UpvalGet(int idx, String name) {
            this.idx = idx;
            this.name = name;
        }

        Object eval(Frame f) {
            return f.upvals[idx].v;
        }

        public void assign(Frame f, Object v) {
            f.upvals[idx].v = v;
        }

        String describe() {
            return "upvalue '" + name + "'";
        }
    }

    static final class GlobalGet extends Expr implements Assignable {
        final String name;

        GlobalGet(String name) {
            this.name = name;
        }

        Object eval(Frame f) {
            Object v = f.env.get(name);
            if (v != null || f.env.metatable == null) return v;
            return Lua.index(f.L, f.env, name);
        }

        public void assign(Frame f, Object v) {
            if (f.env.metatable == null) f.env.set(name, v);
            else Lua.setIndex(f.L, f.env, name, v);
        }

        String describe() {
            return "global '" + name + "'";
        }
    }

    static final class Index extends Expr implements Assignable {
        final Expr obj, key;

        Index(Expr obj, Expr key) {
            this.obj = obj;
            this.key = key;
        }

        Object eval(Frame f) {
            Object o = obj.eval(f);
            Object k = key.eval(f);
            if (o instanceof LuaTable t) {
                Object v = t.get(k);
                if (v != null || t.metatable == null) return v;
            } else if (o == null || !(o instanceof String)) {
                throw indexError(o);
            }
            return Lua.index(f.L, o, k);
        }

        LuaError indexError(Object o) {
            String d = obj.describe();
            return new LuaError("attempt to index a " + Lua.type(o) + " value" + (d != null ? " (" + d + ")" : ""));
        }

        public void assign(Frame f, Object v) {
            Object o = obj.eval(f);
            Object k = key.eval(f);
            assignTo(f, o, k, v);
        }

        void assignTo(Frame f, Object o, Object k, Object v) {
            if (o instanceof LuaTable t && t.metatable == null) {
                f.L.checkTableSet(t, k, v);
                t.set(k, v);
                return;
            }
            if (!(o instanceof LuaTable)) throw indexError(o);
            Lua.setIndex(f.L, o, k, v);
        }

        String describe() {
            if (key instanceof Const c && c.v instanceof String s) return "field '" + s + "'";
            return null;
        }
    }

    static final class Call extends Expr {
        final Expr fn;
        final Expr[] args;

        Call(Expr fn, Expr[] args) {
            this.fn = fn;
            this.args = args;
        }

        Object eval(Frame f) {
            Object[] r = evalMulti(f);
            return r.length > 0 ? r[0] : null;
        }

        Object[] evalMulti(Frame f) {
            Object func = fn.eval(f);
            Object[] a = evalList(args, f);
            if (func instanceof LuaFunction lf) return lf.call(f.L, a);
            if (Lua.getMetamethod(f.L, func, "__call") == null) {
                String d = fn.describe();
                throw new LuaError("attempt to call a " + Lua.type(func) + " value" + (d != null ? " (" + d + ")" : ""));
            }
            return Lua.call(f.L, func, a);
        }

        boolean isMulti() {
            return true;
        }
    }

    static final class MethodCall extends Expr {
        final Expr obj;
        final String method;
        final Expr[] args;

        MethodCall(Expr obj, String method, Expr[] args) {
            this.obj = obj;
            this.method = method;
            this.args = args;
        }

        Object eval(Frame f) {
            Object[] r = evalMulti(f);
            return r.length > 0 ? r[0] : null;
        }

        Object[] evalMulti(Frame f) {
            Object self = obj.eval(f);
            if (self == null || !(self instanceof LuaTable || self instanceof String)) {
                String d = obj.describe();
                throw new LuaError("attempt to index a " + Lua.type(self) + " value" + (d != null ? " (" + d + ")" : ""));
            }
            Object func = Lua.index(f.L, self, method);
            Object[] rest = evalList(args, f);
            Object[] a = new Object[rest.length + 1];
            a[0] = self;
            System.arraycopy(rest, 0, a, 1, rest.length);
            if (func instanceof LuaFunction lf) return lf.call(f.L, a);
            if (Lua.getMetamethod(f.L, func, "__call") == null) {
                throw new LuaError("attempt to call a " + Lua.type(func) + " value (method '" + method + "')");
            }
            return Lua.call(f.L, func, a);
        }

        boolean isMulti() {
            return true;
        }
    }

    static final class Paren extends Expr {
        final Expr e;

        Paren(Expr e) {
            this.e = e;
        }

        Object eval(Frame f) {
            return e.eval(f);
        }
    }

    static final class Function extends Expr {
        final Proto p;

        Function(Proto p) {
            this.p = p;
        }

        Object eval(Frame f) {
            int n = p.upIndex.length;
            Cell[] ups = new Cell[n];
            for (int i = 0; i < n; i++) {
                ups[i] = p.upFromLocal[i] ? f.slots[p.upIndex[i]] : f.upvals[p.upIndex[i]];
            }
            return new Closure(p, ups, f.env);
        }
    }

    static final class TableCons extends Expr {
        final Expr[] keys;   // null = Positionseintrag
        final Expr[] values;

        TableCons(Expr[] keys, Expr[] values) {
            this.keys = keys;
            this.values = values;
        }

        Object eval(Frame f) {
            int n = values.length;
            int positional = 0;
            for (Expr k : keys) if (k == null) positional++;
            LuaTable t = new LuaTable(positional, n - positional);
            int idx = 1;
            for (int i = 0; i < n; i++) {
                if (keys[i] == null) {
                    if (i == n - 1 && values[i].isMulti()) {
                        Object[] vs = values[i].evalMulti(f);
                        for (Object v : vs) t.set(idx++, v);
                    } else {
                        t.set(idx++, values[i].eval(f));
                    }
                } else {
                    Object k = keys[i].eval(f);
                    if (k == null) throw new LuaError("table index is nil");
                    t.set(k, values[i].eval(f));
                }
            }
            f.L.checkTableSize(t);
            return t;
        }
    }
}
