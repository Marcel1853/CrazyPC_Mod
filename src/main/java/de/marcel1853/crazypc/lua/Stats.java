package de.marcel1853.crazypc.lua;

import de.marcel1853.crazypc.lua.Ast.*;

import de.marcel1853.crazypc.lua.Exprs.*;

import static de.marcel1853.crazypc.lua.Ast.*;

/** Anweisungsknoten des Syntaxbaums. */
final class Stats {
    private Stats() {
    }

    // ===================================================================
    // Anweisungen
    // ===================================================================

    abstract static class Stat {
        int line;

        abstract int exec(Frame f);
    }

    static final class LocalAssign extends Stat {
        final int[] slots;
        final Expr[] exprs;

        LocalAssign(int[] slots, Expr[] exprs) {
            this.slots = slots;
            this.exprs = exprs;
        }

        int exec(Frame f) {
            if (slots.length == 1 && exprs.length == 1) {
                f.slots[slots[0]] = new Cell(exprs[0].eval(f));
                return NORMAL;
            }
            Object[] vs = evalList(exprs, f);
            for (int i = 0; i < slots.length; i++) f.slots[slots[i]] = new Cell(i < vs.length ? vs[i] : null);
            return NORMAL;
        }
    }

    static final class LocalFunction extends Stat {
        final int slot;
        final Function fn;

        LocalFunction(int slot, Function fn) {
            this.slot = slot;
            this.fn = fn;
        }

        int exec(Frame f) {
            Cell c = new Cell(null);
            f.slots[slot] = c;
            c.v = fn.eval(f);
            return NORMAL;
        }
    }

    static final class Assign extends Stat {
        final Expr[] targets;
        final Expr[] exprs;

        Assign(Expr[] targets, Expr[] exprs) {
            this.targets = targets;
            this.exprs = exprs;
        }

        int exec(Frame f) {
            if (targets.length == 1 && exprs.length == 1) {
                Expr t = targets[0];
                if (t instanceof Index ix) {
                    Object o = ix.obj.eval(f);
                    Object k = ix.key.eval(f);
                    ix.assignTo(f, o, k, exprs[0].eval(f));
                } else {
                    ((Assignable) t).assign(f, exprs[0].eval(f));
                }
                return NORMAL;
            }
            // Erst Ziele vorbereiten, dann Werte auswerten, dann zuweisen
            Object[] objs = new Object[targets.length];
            Object[] ks = new Object[targets.length];
            for (int i = 0; i < targets.length; i++) {
                if (targets[i] instanceof Index ix) {
                    objs[i] = ix.obj.eval(f);
                    ks[i] = ix.key.eval(f);
                }
            }
            Object[] vs = evalList(exprs, f);
            for (int i = 0; i < targets.length; i++) {
                Object v = i < vs.length ? vs[i] : null;
                if (targets[i] instanceof Index ix) ix.assignTo(f, objs[i], ks[i], v);
                else ((Assignable) targets[i]).assign(f, v);
            }
            return NORMAL;
        }
    }

    static final class CallStat extends Stat {
        final Expr call;

        CallStat(Expr call) {
            this.call = call;
        }

        int exec(Frame f) {
            call.evalMulti(f);
            return NORMAL;
        }
    }

    static final class Do extends Stat {
        final Stat[] body;

        Do(Stat[] body) {
            this.body = body;
        }

        int exec(Frame f) {
            return execBlock(f, body);
        }
    }

    static final class While extends Stat {
        final Expr cond;
        final Stat[] body;

        While(Expr cond, Stat[] body) {
            this.cond = cond;
            this.body = body;
        }

        int exec(Frame f) {
            while (Lua.isTrue(cond.eval(f))) {
                f.L.step();
                int sig = execBlock(f, body);
                if (sig == BREAK) break;
                if (sig != NORMAL) return sig;
            }
            return NORMAL;
        }
    }

    static final class Repeat extends Stat {
        final Stat[] body;
        final Expr cond;

        Repeat(Stat[] body, Expr cond) {
            this.body = body;
            this.cond = cond;
        }

        int exec(Frame f) {
            do {
                f.L.step();
                int sig = execBlock(f, body);
                if (sig == BREAK) break;
                if (sig != NORMAL) return sig;
            } while (!Lua.isTrue(cond.eval(f)));
            return NORMAL;
        }
    }

    static final class If extends Stat {
        final Expr[] conds;
        final Stat[][] blocks;
        final Stat[] elseBlock;

        If(Expr[] conds, Stat[][] blocks, Stat[] elseBlock) {
            this.conds = conds;
            this.blocks = blocks;
            this.elseBlock = elseBlock;
        }

        int exec(Frame f) {
            for (int i = 0; i < conds.length; i++) {
                if (Lua.isTrue(conds[i].eval(f))) return execBlock(f, blocks[i]);
            }
            return elseBlock != null ? execBlock(f, elseBlock) : NORMAL;
        }
    }

    static final class NumFor extends Stat {
        final int slot;
        final Expr start, limit, step;
        final Stat[] body;

        NumFor(int slot, Expr start, Expr limit, Expr step, Stat[] body) {
            this.slot = slot;
            this.start = start;
            this.limit = limit;
            this.step = step;
            this.body = body;
        }

        int exec(Frame f) {
            double a = forNum(start.eval(f), "initial");
            double b = forNum(limit.eval(f), "limit");
            double s = step == null ? 1 : forNum(step.eval(f), "step");
            if (s == 0) throw new LuaError("'for' step is zero");
            for (double i = a; s > 0 ? i <= b : i >= b; i += s) {
                f.L.step();
                f.slots[slot] = new Cell(i);
                int sig = execBlock(f, body);
                if (sig == BREAK) break;
                if (sig != NORMAL) return sig;
            }
            return NORMAL;
        }

        private static double forNum(Object v, String what) {
            Double d = Lua.toNumber(v);
            if (d == null) throw new LuaError("'for' " + what + " value must be a number");
            return d;
        }
    }

    static final class GenFor extends Stat {
        final int[] slots;
        final Expr[] exprs;
        final Stat[] body;

        GenFor(int[] slots, Expr[] exprs, Stat[] body) {
            this.slots = slots;
            this.exprs = exprs;
            this.body = body;
        }

        int exec(Frame f) {
            Object[] init = evalList(exprs, f);
            Object fn = init.length > 0 ? init[0] : null;
            Object state = init.length > 1 ? init[1] : null;
            Object ctl = init.length > 2 ? init[2] : null;
            // Schnellpfad für pairs/next über Tabellen
            boolean isNext = fn == f.L.nextFunction && state instanceof LuaTable;
            Object[] args = new Object[2];
            while (true) {
                f.L.step();
                Object[] r;
                if (isNext) {
                    r = ((LuaTable) state).next(ctl);
                    if (r == null) break;
                } else {
                    args[0] = state;
                    args[1] = ctl;
                    r = Lua.call(f.L, fn, args.clone());
                    if (r.length == 0 || r[0] == null) break;
                }
                ctl = r[0];
                for (int i = 0; i < slots.length; i++) f.slots[slots[i]] = new Cell(i < r.length ? r[i] : null);
                int sig = execBlock(f, body);
                if (sig == BREAK) break;
                if (sig != NORMAL) return sig;
            }
            return NORMAL;
        }
    }

    static final class Return extends Stat {
        final Expr[] exprs;

        Return(Expr[] exprs) {
            this.exprs = exprs;
        }

        int exec(Frame f) {
            f.ret = evalList(exprs, f);
            return RETURN;
        }
    }

    static final class Break extends Stat {
        int exec(Frame f) {
            return BREAK;
        }
    }

    static final class Goto extends Stat {
        final String label;

        Goto(String label) {
            this.label = label;
        }

        int exec(Frame f) {
            f.label = label;
            return GOTO;
        }
    }

    static final class Label extends Stat {
        final String name;

        Label(String name) {
            this.name = name;
        }

        int exec(Frame f) {
            return NORMAL;
        }
    }
}
