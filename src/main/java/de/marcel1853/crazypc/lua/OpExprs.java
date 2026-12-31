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
        final char op;
        final Expr a;

        Unary(String op, Expr a) {
            this.op = op.charAt(0);
            this.a = a;
        }

        Object eval(Frame f) {
            Object v = a.eval(f);
            switch (op) {
                case '-':
                    if (v instanceof Double d) return -d;
                    return Lua.arith(f.L, "unm", v, v);
                case '#':
                    if (v instanceof String s) return (double) s.length();
                    if (v instanceof LuaTable t && t.metatable == null) return (double) t.length();
                    return Lua.len(f.L, v, a.describe());
                default: // ~
                    return Lua.arith(f.L, "bnot", v, v);
            }
        }
    }

    // Nummern statt Texte: Sie werden bei jedem Rechenschritt unterschieden.
    private static final int ADD = 0, SUB = 1, MUL = 2, DIV = 3, MOD = 4, POW = 5, IDIV = 6, LT = 7, LE = 8, GT = 9, GE = 10,
            EQ = 11, NE = 12, CONCAT = 13, BAND = 14, BOR = 15, BXOR = 16, SHL = 17, SHR = 18;

    private static int code(String op) {
        return switch (op) {
            case "+" -> ADD;
            case "-" -> SUB;
            case "*" -> MUL;
            case "/" -> DIV;
            case "%" -> MOD;
            case "^" -> POW;
            case "//" -> IDIV;
            case "<" -> LT;
            case "<=" -> LE;
            case ">" -> GT;
            case ">=" -> GE;
            case "==" -> EQ;
            case "~=" -> NE;
            case ".." -> CONCAT;
            case "&" -> BAND;
            case "|" -> BOR;
            case "~" -> BXOR;
            case "<<" -> SHL;
            case ">>" -> SHR;
            default -> throw new LuaError("unknown operator " + op);
        };
    }

    static final class Binary extends Expr {
        final int op;
        final Expr a, b;

        Binary(String op, Expr a, Expr b) {
            this.op = code(op);
            this.a = a;
            this.b = b;
        }

        Object eval(Frame f) {
            Object x = a.eval(f);
            Object y = b.eval(f);
            if (x instanceof Double dx && y instanceof Double dy) {
                double p = dx, q = dy;
                switch (op) {
                    case ADD: return p + q;
                    case SUB: return p - q;
                    case MUL: return p * q;
                    case DIV: return p / q;
                    case MOD: return Lua.mod(p, q);
                    case POW: return Math.pow(p, q);
                    case IDIV: return Math.floor(p / q);
                    case LT: return p < q;
                    case LE: return p <= q;
                    case GT: return p > q;
                    case GE: return p >= q;
                    case EQ: return p == q;
                    case NE: return p != q;
                    default:
                }
            }
            return switch (op) {
                case ADD -> Lua.arith(f.L, "add", x, y);
                case SUB -> Lua.arith(f.L, "sub", x, y);
                case MUL -> Lua.arith(f.L, "mul", x, y);
                case DIV -> Lua.arith(f.L, "div", x, y);
                case MOD -> Lua.arith(f.L, "mod", x, y);
                case POW -> Lua.arith(f.L, "pow", x, y);
                case IDIV -> Lua.arith(f.L, "idiv", x, y);
                case LT -> Lua.lt(f.L, x, y);
                case LE -> Lua.le(f.L, x, y);
                case GT -> Lua.lt(f.L, y, x);
                case GE -> Lua.le(f.L, y, x);
                case EQ -> Lua.eq(f.L, x, y);
                case NE -> !Lua.eq(f.L, x, y);
                case CONCAT -> Lua.concat(f.L, x, y);
                case BAND -> Lua.arith(f.L, "band", x, y);
                case BOR -> Lua.arith(f.L, "bor", x, y);
                case BXOR -> Lua.arith(f.L, "bxor", x, y);
                case SHL -> Lua.arith(f.L, "shl", x, y);
                default -> Lua.arith(f.L, "shr", x, y);
            };
        }
    }
}
