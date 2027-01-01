package de.marcel1853.crazypc.lua;

import de.marcel1853.crazypc.lua.Ast.*;
import de.marcel1853.crazypc.lua.Exprs.*;
import de.marcel1853.crazypc.lua.OpExprs.*;
import de.marcel1853.crazypc.lua.Stats.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Rekursiver Abstiegsparser für Lua 5.2: Anweisungen. Ausdrücke siehe {@link ParserBase}. */
final class Parser extends ParserBase {

    Parser(String src, String chunk) {
        super(src, chunk);
    }

    Proto parseChunk() {
        fs = new FuncState(null);
        fs.proto.vararg = true;
        fs.proto.chunk = chunk;
        fs.proto.name = "main chunk";
        lx.next();
        Stat[] body = block();
        if (lx.type != Lexer.EOF) throw lx.error("'<eof>' expected near '" + lx.text + "'");
        fs.proto.body = body;
        return finish(fs);
    }

    // ---- Blöcke ----

    @Override
    Stat[] block() {
        int savedActive = fs.activeNames.size();
        int savedSlot = fs.nextSlot;
        Stat[] body = stats(savedActive);
        closeScope(savedActive, savedSlot);
        return body;
    }

    /** Anweisungen bis zum Blockende; der Aufrufer schließt den Gültigkeitsbereich. */
    private Stat[] stats(int outer) {
        int firstJump = fs.jumps.size();
        List<Stat> stats = new ArrayList<>();
        Map<String, Integer> labels = new HashMap<>();   // Marke → Zahl der lokalen Variablen davor
        List<String> atEnd = new ArrayList<>();          // Marken, nach denen nichts mehr kommt
        while (!blockEnd()) {
            if (lx.is("return")) {
                atEnd.clear();
                stats.add(returnStat());
                break;
            }
            Stat s = statement();
            if (s == null) continue;
            stats.add(s);
            if (s instanceof Label l) {
                if (labels.putIfAbsent(l.name, fs.activeNames.size()) != null) throw lx.error("label '" + l.name + "' already defined");
                atEnd.add(l.name);
            } else {
                atEnd.clear();
            }
        }
        if (!lx.is("until")) for (String l : atEnd) labels.put(l, outer);
        for (var it = fs.jumps.listIterator(firstJump); it.hasNext(); ) {
            FuncState.Jump j = it.next();
            Integer active = labels.get(j.label);
            if (active == null) {
                j.active = Math.min(j.active, outer);
                continue;
            }
            if (j.active < active) {
                throw new LuaError(chunk + ":" + j.line + ": <goto " + j.label + "> jumps into the scope of local '" + fs.activeNames.get(j.active) + "'", true);
            }
            it.remove();
        }
        return stats.toArray(new Stat[0]);
    }

    private Stat returnStat() {
        int line = lx.tokLine;
        lx.next();
        Expr[] exprs;
        if (blockEnd() || lx.is(";")) exprs = new Expr[0];
        else exprs = exprList();
        accept(";");
        if (!blockEnd()) throw lx.error("'<eof>' expected near '" + lx.text + "'");
        Stat s = new Return(exprs);
        s.line = line;
        return s;
    }

    private Stat statement() {
        int line = lx.tokLine;
        Stat s;
        if (lx.type == Lexer.KEYWORD || lx.type == Lexer.OP) {
            switch (lx.text) {
                case ";" -> {
                    lx.next();
                    return null;
                }
                case "if" -> s = ifStat(line);
                case "while" -> {
                    lx.next();
                    Expr cond = expr();
                    expect("do");
                    Stat[] body = block();
                    expectMatch("end", "while", line);
                    s = new While(cond, body);
                }
                case "do" -> {
                    lx.next();
                    Stat[] body = block();
                    expectMatch("end", "do", line);
                    s = new Do(body);
                }
                case "for" -> s = forStat(line);
                case "repeat" -> {
                    lx.next();
                    int savedActive = fs.activeNames.size();
                    int savedSlot = fs.nextSlot;
                    Stat[] body = stats(savedActive);   // ohne Scope-Ende, damit die Bedingung die Locals sieht
                    expectMatch("until", "repeat", line);
                    Expr cond = expr();
                    closeScope(savedActive, savedSlot);
                    s = new Repeat(body, cond);
                }
                case "function" -> s = functionStat(line);
                case "local" -> {
                    lx.next();
                    if (accept("function")) {
                        String n = name();
                        int slot = fs.declare(n);
                        s = new LocalFunction(slot, funcBody(n, false, line));
                    } else {
                        List<String> names = new ArrayList<>();
                        do {
                            names.add(name());
                            if (accept("<")) { // Lua-5.4-Attribute ignorieren
                                name();
                                expect(">");
                            }
                        } while (accept(","));
                        Expr[] exprs = accept("=") ? exprList() : new Expr[0];
                        int[] slots = new int[names.size()];
                        for (int i = 0; i < slots.length; i++) slots[i] = fs.declare(names.get(i));
                        s = new LocalAssign(slots, exprs);
                    }
                }
                case "return" -> throw lx.error("unexpected 'return'");
                case "break" -> {
                    lx.next();
                    s = new Break();
                }
                case "goto" -> {
                    lx.next();
                    String label = name();
                    fs.jumps.add(new FuncState.Jump(label, line, fs.activeNames.size()));
                    s = new Goto(label);
                }
                case "::" -> {
                    lx.next();
                    s = new Label(name());
                    expect("::");
                }
                default -> s = exprStat();
            }
        } else {
            s = exprStat();
        }
        s.line = line;
        return s;
    }

    private Stat ifStat(int line) {
        List<Expr> conds = new ArrayList<>();
        List<Stat[]> blocks = new ArrayList<>();
        Stat[] elseBlock = null;
        lx.next();
        conds.add(expr());
        expect("then");
        blocks.add(block());
        while (true) {
            if (lx.is("elseif")) {
                lx.next();
                conds.add(expr());
                expect("then");
                blocks.add(block());
            } else if (lx.is("else")) {
                lx.next();
                elseBlock = block();
                expectMatch("end", "if", line);
                break;
            } else {
                expectMatch("end", "if", line);
                break;
            }
        }
        return new If(conds.toArray(new Expr[0]), blocks.toArray(new Stat[0][]), elseBlock);
    }

    private Stat forStat(int line) {
        lx.next();
        String first = name();
        int savedActive = fs.activeNames.size();
        int savedSlot = fs.nextSlot;
        Stat s;
        if (accept("=")) {
            Expr start = expr();
            expect(",");
            Expr limit = expr();
            Expr step = accept(",") ? expr() : null;
            expect("do");
            int slot = fs.declare(first);
            Stat[] body = block();
            expectMatch("end", "for", line);
            s = new NumFor(slot, start, limit, step, body);
        } else {
            List<String> names = new ArrayList<>();
            names.add(first);
            while (accept(",")) names.add(name());
            expect("in");
            Expr[] exprs = exprList();
            expect("do");
            int[] slots = new int[names.size()];
            for (int i = 0; i < slots.length; i++) slots[i] = fs.declare(names.get(i));
            Stat[] body = block();
            expectMatch("end", "for", line);
            s = new GenFor(slots, exprs, body);
        }
        closeScope(savedActive, savedSlot);
        return s;
    }

    private Stat functionStat(int line) {
        lx.next();
        String n = name();
        Expr target = resolve(n);
        String fullName = n;
        boolean method = false;
        while (lx.is(".") || lx.is(":")) {
            boolean colon = lx.is(":");
            lx.next();
            String key = name();
            fullName += (colon ? ":" : ".") + key;
            target = new Index(target, new Const(key));
            if (colon) {
                method = true;
                break;
            }
        }
        Function fn = funcBody(fullName, method, line);
        return new Assign(new Expr[]{target}, new Expr[]{fn});
    }

    private Stat exprStat() {
        Expr e = suffixedExpr();
        if (lx.is("=") || lx.is(",")) {
            List<Expr> targets = new ArrayList<>();
            targets.add(checkAssignable(e));
            while (accept(",")) targets.add(checkAssignable(suffixedExpr()));
            expect("=");
            Expr[] exprs = exprList();
            return new Assign(targets.toArray(new Expr[0]), exprs);
        }
        if (!(e instanceof Call) && !(e instanceof MethodCall)) throw lx.error("syntax error near '" + lx.text + "'");
        return new CallStat(e);
    }

    private Expr checkAssignable(Expr e) {
        if (!(e instanceof Assignable)) throw lx.error("syntax error near '" + lx.text + "'");
        return e;
    }
}
