package de.marcel1853.crazypc.lua;

import de.marcel1853.crazypc.lua.Ast.*;
import de.marcel1853.crazypc.lua.Exprs.Expr;

/** Operator-Ausdrücke (and, or, not, Rechen- und Vergleichsoperatoren). */
final class OpExprs {
    private OpExprs() {
    }

    static final class And extends Expr {
        final Expr a, b;

        And(Expr a, Expr b) {
            this.a = a;
            this.b = b;
        }

        Object eval(Frame f) {
            Object v = a.eval(f);
            return Lua.isTrue(v) ? b.eval(f) : v;
        }
    }

    static final class Or extends Expr {
        final Expr a, b;

        Or(Expr a, Expr b) {
            this.a = a;
            this.b = b;
        }

        Object eval(Frame f) {
            Object v = a.eval(f);
            return Lua.isTrue(v) ? v : b.eval(f);
        }
    }

    static final class Not extends Expr {
        final Expr a;

        Not(Expr a) {
            this.a = a;
        }

        Object eval(Frame f) {
            return !Lua.isTrue(a.eval(f));
        }
    }

    static final class Unary extends Expr {
        final String op;
        final Expr a;

        Unary(String op, Expr a) {
            this.op = op;
            this.a = a;
        }

        Object eval(Frame f) {
            Object v = a.eval(f);
            switch (op) {
                case "-":
                    if (v instanceof Double d) return -d;
                    return Lua.arith(f.L, "unm", v, v);
                case "#":
                    if (v instanceof String s) return (double) s.length();
                    if (v instanceof LuaTable t && t.metatable == null) return (double) t.length();
                    return Lua.len(f.L, v, a.describe());
                default: // "~"
                    return Lua.arith(f.L, "bnot", v, v);
            }
        }
    }

    static final class Binary extends Expr {
        final String op;
        final Expr a, b;

        Binary(String op, Expr a, Expr b) {
            this.op = op;
            this.a = a;
            this.b = b;
        }

        Object eval(Frame f) {
            Object x = a.eval(f);
            Object y = b.eval(f);
            if (x instanceof Double dx && y instanceof Double dy) {
                double p = dx, q = dy;
                switch (op) {
                    case "+": return p + q;
                    case "-": return p - q;
                    case "*": return p * q;
                    case "/": return p / q;
                    case "<": return p < q;
                    case "<=": return p <= q;
                    case ">": return p > q;
                    case ">=": return p >= q;
                    case "==": return p == q;
                    case "~=": return p != q;
                    default:
                }
            }
            switch (op) {
                case "+": return Lua.arith(f.L, "add", x, y);
                case "-": return Lua.arith(f.L, "sub", x, y);
                case "*": return Lua.arith(f.L, "mul", x, y);
                case "/": return Lua.arith(f.L, "div", x, y);
                case "%": return Lua.arith(f.L, "mod", x, y);
                case "^": return Lua.arith(f.L, "pow", x, y);
                case "//": return Lua.arith(f.L, "idiv", x, y);
                case "&": return Lua.arith(f.L, "band", x, y);
                case "|": return Lua.arith(f.L, "bor", x, y);
                case "~": return Lua.arith(f.L, "bxor", x, y);
                case "<<": return Lua.arith(f.L, "shl", x, y);
                case ">>": return Lua.arith(f.L, "shr", x, y);
                case "..": return Lua.concat(f.L, x, y);
                case "==": return Lua.eq(f.L, x, y);
                case "~=": return !Lua.eq(f.L, x, y);
                case "<": return Lua.lt(f.L, x, y);
                case "<=": return Lua.le(f.L, x, y);
                case ">": return Lua.lt(f.L, y, x);
                case ">=": return Lua.le(f.L, y, x);
                default: throw new LuaError("unknown operator " + op);
            }
        }
    }
}
