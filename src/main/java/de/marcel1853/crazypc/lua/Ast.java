package de.marcel1853.crazypc.lua;

import de.marcel1853.crazypc.lua.Exprs.Expr;
import de.marcel1853.crazypc.lua.Stats.Stat;

/**
 * Syntaxbaum und Auswertung. Jeder Knoten kann sich selbst ausführen
 * (Tree-Walking-Interpreter mit zur Parse-Zeit aufgelösten lokalen Variablen).
 */
final class Ast {
    private Ast() {
    }

    static final Object[] NONE = new Object[0];
    static final int NORMAL = 0, BREAK = 1, RETURN = 2, GOTO = 3;

    // ===================================================================
    // Laufzeitstrukturen
    // ===================================================================

    static final class Cell {
        Object v;

        Cell(Object v) {
            this.v = v;
        }
    }

    static final class Frame {
        final LuaState L;
        final Cell[] slots;
        final Cell[] upvals;
        final LuaTable env;
        Object[] varargs = NONE;
        Object[] ret = NONE;
        String label;   // Ziel eines laufenden goto
        int line;

        Frame(LuaState L, int numSlots, Cell[] upvals, LuaTable env) {
            this.L = L;
            this.slots = new Cell[numSlots];
            this.upvals = upvals;
            this.env = env;
        }
    }

    static final class Proto {
        String name = "?";
        String chunk;
        int line;
        int numParams;
        boolean vararg;
        int numSlots;
        boolean[] upFromLocal = new boolean[0];
        int[] upIndex = new int[0];
        Stat[] body;
    }

    static final class Closure extends LuaFunction {
        final Proto p;
        final Cell[] upvals;
        final LuaTable env;

        Closure(Proto p, Cell[] upvals, LuaTable env) {
            super(p.name);
            this.p = p;
            this.upvals = upvals;
            this.env = env;
        }

        @Override
        public Object[] call(LuaState L, Object[] args) {
            L.enterCall();
            Frame f = new Frame(L, p.numSlots, upvals, env);
            f.line = p.line;
            try {
                int np = p.numParams;
                for (int i = 0; i < np; i++) f.slots[i] = new Cell(i < args.length ? args[i] : null);
                if (p.vararg && args.length > np) f.varargs = java.util.Arrays.copyOfRange(args, np, args.length);
                if (execBlock(f, p.body) == RETURN) return f.ret;
                return NONE;
            } catch (LuaError e) {
                if (!e.positioned) {
                    if (e.skip > 0) {
                        e.skip--;
                        throw e;
                    }
                    e = new LuaError(p.chunk + ":" + f.line + ": " + e.getMessage(), true);
                }
                throw e;
            } catch (StackOverflowError e) {
                throw new LuaError(p.chunk + ":" + f.line + ": stack overflow", true);
            } catch (RuntimeException e) {   // Fehler in einer Java-Funktion: das Programm kann ihn mit pcall abfangen
                throw new LuaError(p.chunk + ":" + f.line + ": " + e, true);
            } finally {
                L.depth--;
            }
        }
    }

    static int execBlock(Frame f, Stat[] body) {
        LuaState L = f.L;
        for (int i = 0; i < body.length; i++) {
            Stat s = body[i];
            f.line = s.line;
            L.step();
            int sig = s.exec(f);
            if (sig == NORMAL) continue;
            if (sig != GOTO) return sig;
            i = labelIndex(body, f.label);
            if (i < 0) return sig;   // die Marke steht weiter außen
        }
        return NORMAL;
    }

    private static int labelIndex(Stat[] body, String name) {
        for (int i = 0; i < body.length; i++) if (body[i] instanceof Stats.Label l && l.name.equals(name)) return i;
        return -1;
    }

    /** Wertet eine Ausdrucksliste aus; der letzte Ausdruck darf mehrere Werte liefern. */
    static Object[] evalList(Expr[] exprs, Frame f) {
        int n = exprs.length;
        if (n == 0) return NONE;
        Expr last = exprs[n - 1];
        if (!last.isMulti()) {
            Object[] r = new Object[n];
            for (int i = 0; i < n; i++) r[i] = exprs[i].eval(f);
            return r;
        }
        Object[] first = new Object[n - 1];
        for (int i = 0; i < n - 1; i++) first[i] = exprs[i].eval(f);
        Object[] rest = last.evalMulti(f);
        if (n == 1) return rest;
        Object[] r = new Object[n - 1 + rest.length];
        System.arraycopy(first, 0, r, 0, n - 1);
        System.arraycopy(rest, 0, r, n - 1, rest.length);
        return r;
    }
}
