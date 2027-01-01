package de.marcel1853.crazypc.lua;

import de.marcel1853.crazypc.lua.Ast.*;
import de.marcel1853.crazypc.lua.Exprs.*;
import de.marcel1853.crazypc.lua.OpExprs.*;
import de.marcel1853.crazypc.lua.Stats.*;

import java.util.ArrayList;
import java.util.List;

/** Basis des Parsers: Hilfen, Gültigkeitsbereiche und Ausdrücke. */
abstract class ParserBase {
    protected final Lexer lx;
    protected final String chunk;
    protected FuncState fs;

    ParserBase(String src, String chunk) {
        this.lx = new Lexer(src, chunk);
        this.chunk = chunk;
    }

    /** Parst einen Block (in {@link Parser} implementiert). */
    abstract Stat[] block();

    protected Proto finish(FuncState f) {
        if (!f.jumps.isEmpty()) {
            FuncState.Jump j = f.jumps.getFirst();
            throw new LuaError(chunk + ":" + j.line + ": no visible label '" + j.label + "' for <goto>", true);
        }
        Proto p = f.proto;
        int n = f.upNames.size();
        p.upFromLocal = new boolean[n];
        p.upIndex = new int[n];
        for (int i = 0; i < n; i++) {
            p.upFromLocal[i] = f.upFromLocal.get(i);
            p.upIndex[i] = f.upIndex.get(i);
        }
        return p;
    }

    // ---- Hilfen ----

    protected void expect(String s) {
        if (!lx.is(s)) throw lx.error("'" + s + "' expected near '" + lx.text + "'");
        lx.next();
    }

    protected void expectMatch(String what, String who, int line) {
        if (!lx.is(what)) {
            if (line == lx.tokLine) throw lx.error("'" + what + "' expected near '" + lx.text + "'");
            throw lx.error("'" + what + "' expected (to close '" + who + "' at line " + line + ") near '" + lx.text + "'");
        }
        lx.next();
    }

    protected boolean accept(String s) {
        if (lx.is(s)) {
            lx.next();
            return true;
        }
        return false;
    }

    protected String name() {
        if (lx.type != Lexer.NAME) throw lx.error("<name> expected near '" + lx.text + "'");
        String n = lx.text;
        lx.next();
        return n;
    }

    protected boolean blockEnd() {
        return lx.type == Lexer.EOF || lx.is("end") || lx.is("else") || lx.is("elseif") || lx.is("until");
    }

    protected Expr resolve(String name) {
        int local = fs.findLocal(name);
        if (local >= 0) return new LocalGet(local, name);
        int up = fs.findUpval(name);
        if (up >= 0) return new UpvalGet(up, name);
        return new GlobalGet(name);
    }

    protected void closeScope(int savedActive, int savedSlot) {
        while (fs.activeNames.size() > savedActive) {
            fs.activeNames.removeLast();
            fs.activeSlots.removeLast();
        }
        fs.nextSlot = savedSlot;
    }

    // ---- Funktionen ----

    protected Function funcBody(String name, boolean method, int line) {
        FuncState child = new FuncState(fs);
        child.proto.name = name;
        child.proto.chunk = chunk;
        child.proto.line = line;
        fs = child;
        if (method) child.declare("self");
        expect("(");
        if (!lx.is(")")) {
            do {
                if (lx.is("...")) {
                    lx.next();
                    child.proto.vararg = true;
                    break;
                }
                child.declare(name());
            } while (accept(","));
        }
        child.proto.numParams = child.activeNames.size();
        expect(")");
        Stat[] body = block();
        expectMatch("end", "function", line);
        child.proto.body = body;
        fs = child.parent;
        return new Function(finish(child));
    }

    // ---- Ausdrücke ----

    protected Expr[] exprList() {
        List<Expr> list = new ArrayList<>();
        list.add(expr());
        while (accept(",")) list.add(expr());
        return list.toArray(new Expr[0]);
    }

    protected Expr expr() {
        return subExpr(0);
    }

    protected static int leftPrio(String op) {
        return switch (op) {
            case "or" -> 1;
            case "and" -> 2;
            case "<", ">", "<=", ">=", "~=", "==" -> 3;
            case "|" -> 4;
            case "~" -> 5;
            case "&" -> 6;
            case "<<", ">>" -> 7;
            case ".." -> 9;
            case "+", "-" -> 10;
            case "*", "/", "//", "%" -> 11;
            case "^" -> 14;
            default -> -1;
        };
    }

    protected static int rightPrio(String op) {
        return switch (op) {
            case ".." -> 8;
            case "^" -> 13;
            default -> leftPrio(op);
        };
    }

    private static final int UNARY_PRIO = 12;

    protected Expr subExpr(int limit) {
        Expr left;
        if (lx.is("not") || lx.is("-") || lx.is("#") || lx.is("~")) {
            String op = lx.text;
            lx.next();
            Expr operand = subExpr(UNARY_PRIO);
            if (op.equals("not")) left = new Not(operand);
            else if (op.equals("-") && operand instanceof Const c && c.v instanceof Double d) left = new Const(-d);
            else left = new Unary(op, operand);
        } else {
            left = simpleExpr();
        }
        while ((lx.type == Lexer.OP || lx.type == Lexer.KEYWORD) && leftPrio(lx.text) > limit) {
            String op = lx.text;
            lx.next();
            Expr right = subExpr(rightPrio(op));
            if (op.equals("and")) left = new And(left, right);
            else if (op.equals("or")) left = new Or(left, right);
            else left = new Binary(op, left, right);
        }
        return left;
    }

    protected Expr simpleExpr() {
        switch (lx.type) {
            case Lexer.NUMBER -> {
                double v = lx.number;
                lx.next();
                return new Const(v);
            }
            case Lexer.STRING -> {
                String v = lx.text;
                lx.next();
                return new Const(v);
            }
            default -> {
            }
        }
        if (lx.is("nil")) {
            lx.next();
            return new Const(null);
        }
        if (lx.is("true")) {
            lx.next();
            return new Const(Boolean.TRUE);
        }
        if (lx.is("false")) {
            lx.next();
            return new Const(Boolean.FALSE);
        }
        if (lx.is("...")) {
            if (!fs.proto.vararg) throw lx.error("cannot use '...' outside a vararg function");
            lx.next();
            return new Vararg();
        }
        if (lx.is("{")) return tableCons();
        if (lx.is("function")) {
            int line = lx.tokLine;
            lx.next();
            return funcBody("anonymous", false, line);
        }
        return suffixedExpr();
    }

    protected Expr primaryExpr() {
        if (lx.type == Lexer.NAME) return resolve(name());
        if (lx.is("(")) {
            int line = lx.tokLine;
            lx.next();
            Expr e = expr();
            expectMatch(")", "(", line);
            return new Paren(e);
        }
        throw lx.error("unexpected symbol near '" + lx.text + "'");
    }

    protected Expr suffixedExpr() {
        Expr e = primaryExpr();
        while (true) {
            if (lx.is(".")) {
                lx.next();
                e = new Index(e, new Const(name()));
            } else if (lx.is("[")) {
                lx.next();
                Expr k = expr();
                expect("]");
                e = new Index(e, k);
            } else if (lx.is(":")) {
                lx.next();
                String m = name();
                e = new MethodCall(e, m, callArgs());
            } else if (lx.is("(") || lx.is("{") || lx.type == Lexer.STRING) {
                e = new Call(e, callArgs());
            } else {
                return e;
            }
        }
    }

    protected Expr[] callArgs() {
        if (lx.type == Lexer.STRING) {
            String s = lx.text;
            lx.next();
            return new Expr[]{new Const(s)};
        }
        if (lx.is("{")) return new Expr[]{tableCons()};
        int line = lx.tokLine;
        expect("(");
        if (accept(")")) return new Expr[0];
        Expr[] args = exprList();
        expectMatch(")", "(", line);
        return args;
    }

    protected Expr tableCons() {
        int line = lx.tokLine;
        expect("{");
        List<Expr> keys = new ArrayList<>();
        List<Expr> values = new ArrayList<>();
        while (!lx.is("}")) {
            if (lx.is("[")) {
                lx.next();
                Expr k = expr();
                expect("]");
                expect("=");
                keys.add(k);
                values.add(expr());
            } else if (lx.type == Lexer.NAME && lx.peekText().equals("=")) {
                String k = name();
                expect("=");
                keys.add(new Const(k));
                values.add(expr());
            } else {
                keys.add(null);
                values.add(expr());
            }
            if (!accept(",") && !accept(";")) break;
        }
        expectMatch("}", "{", line);
        return new TableCons(keys.toArray(new Expr[0]), values.toArray(new Expr[0]));
    }
}
