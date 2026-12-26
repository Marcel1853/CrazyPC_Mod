package com.example.crazybasic;

import de.marcel1853.crazypc.api.CodeStyle;
import de.marcel1853.crazypc.api.LuaApiException;
import de.marcel1853.crazypc.api.ProgramContext;
import de.marcel1853.crazypc.api.ProgramLanguage;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * A tiny BASIC: PRINT, LET, INPUT, IF … THEN, GOTO, GOSUB, RETURN, FOR … TO, NEXT, SLEEP, CALL, END, REM.
 * Any Lua function can be used in expressions: {@code LET c = LUA("redstone.getAnalogInput", "left")}.
 */
final class BasicLanguage implements ProgramLanguage {
    @Override
    public String name() {
        return "BASIC";
    }

    @Override
    public CodeStyle style() {
        return CodeStyle.of("REM").quotes("\"").anyCase()
                .keywords("print", "let", "input", "if", "then", "goto", "gosub", "return", "for", "to", "next", "sleep", "call", "end")
                .builtins("lua", "rnd", "int", "len", "str");
    }

    @Override
    public Object run(ProgramContext program) {
        new Run(program).start();
        return null;
    }

    private record Loop(String name, double end, int line) {
    }

    static final class Run {
        private final ProgramContext program;
        private final List<String> lines = new ArrayList<>();
        private final Map<String, Integer> labels = new HashMap<>();
        private final Map<String, Object> variables = new HashMap<>();
        private final ArrayDeque<Integer> calls = new ArrayDeque<>();
        private final ArrayDeque<Loop> loops = new ArrayDeque<>();
        private int next;

        Run(ProgramContext program) {
            this.program = program;
            for (String raw : program.source().split("\r?\n")) {
                String line = raw.strip(), number = line.split("\\s", 2)[0];
                if (number.matches("\\d+")) {
                    labels.put(number, lines.size());
                    line = line.substring(number.length()).strip();
                }
                lines.add(line);
            }
        }

        void start() {
            while (next < lines.size()) {
                program.step();   // uses CPU time and lets the player stop the program
                int current = next++;
                try {
                    execute(lines.get(current));
                } catch (LuaApiException e) {
                    if ("Terminated".equals(e.getMessage())) throw e;
                    throw new LuaApiException(program.path() + ":" + (current + 1) + ": " + e.getMessage());
                }
            }
        }

        private void execute(String line) {
            if (line.isEmpty()) return;
            String[] parts = line.split("\\s+", 2);
            String rest = parts.length > 1 ? parts[1].strip() : "";
            switch (parts[0].toUpperCase(Locale.ROOT)) {
                case "REM" -> {
                }
                case "PRINT" -> {
                    StringBuilder out = new StringBuilder();
                    if (!rest.isEmpty()) for (Object v : new Expression(rest, this).list()) out.append(text(v));
                    program.print(out.toString());
                }
                case "LET" -> assign(rest);
                case "INPUT" -> {
                    program.write("? ");
                    String typed = program.readLine();
                    variables.put(rest.toLowerCase(Locale.ROOT), typed.matches("-?\\d+(\\.\\d+)?") ? (Object) Double.parseDouble(typed) : typed);
                }
                case "IF" -> {
                    int then = rest.toUpperCase(Locale.ROOT).lastIndexOf(" THEN ");
                    if (then < 0) throw new LuaApiException("THEN expected");
                    if (!truthy(new Expression(rest.substring(0, then), this).single())) return;
                    String action = rest.substring(then + 6).strip();
                    if (action.matches("\\d+")) jump(action);
                    else execute(action);
                }
                case "GOTO" -> jump(rest);
                case "GOSUB" -> {
                    if (calls.size() >= 1000) throw new LuaApiException("too many GOSUB");
                    calls.push(next);
                    jump(rest);
                }
                case "RETURN" -> {
                    if (calls.isEmpty()) throw new LuaApiException("RETURN without GOSUB");
                    next = calls.pop();
                }
                case "FOR" -> {
                    int to = rest.toUpperCase(Locale.ROOT).lastIndexOf(" TO ");
                    if (to < 0) throw new LuaApiException("TO expected");
                    String name = assign(rest.substring(0, to));
                    loops.removeIf(l -> l.name.equals(name));
                    loops.push(new Loop(name, number(new Expression(rest.substring(to + 4), this).single()), next));
                }
                case "NEXT" -> {
                    Loop loop = loops.peek();
                    if (loop == null) throw new LuaApiException("NEXT without FOR");
                    double value = number(variables.get(loop.name)) + 1;
                    variables.put(loop.name, value);
                    if (value <= loop.end) next = loop.line;
                    else loops.pop();
                }
                case "SLEEP" -> program.sleep(number(new Expression(rest, this).single()));
                case "CALL" -> new Expression("LUA(" + rest + ")", this).single();
                case "END" -> next = lines.size();
                default -> {
                    if (!line.matches("(?i)[a-z_]\\w*\\s*=.*")) throw new LuaApiException("unknown command " + parts[0]);
                    assign(line);
                }
            }
        }

        private String assign(String text) {
            int eq = text.indexOf('=');
            if (eq < 0) throw new LuaApiException("= expected");
            String name = text.substring(0, eq).strip().toLowerCase(Locale.ROOT);
            variables.put(name, new Expression(text.substring(eq + 1), this).single());
            return name;
        }

        private void jump(String label) {
            Integer line = labels.get(label.strip());
            if (line == null) throw new LuaApiException("no line " + label);
            next = line;
        }

        Object variable(String name) {
            return variables.getOrDefault(name, 0.0);
        }

        Object function(String name, List<Object> args) {
            return switch (name) {
                case "lua" -> {
                    if (args.isEmpty()) throw new LuaApiException("LUA needs a function name");
                    Object[] r = program.call(text(args.getFirst()), args.subList(1, args.size()).toArray());
                    yield r.length == 0 || r[0] == null ? 0.0 : r[0] instanceof Boolean b ? (Object) (b ? 1.0 : 0.0) : r[0];
                }
                case "rnd" -> Math.floor(Math.random() * number(args.getFirst())) + 1;
                case "int" -> Math.floor(number(args.getFirst()));
                case "len" -> (double) text(args.getFirst()).length();
                case "str" -> text(args.getFirst());
                default -> throw new LuaApiException("unknown function " + name);
            };
        }
    }

    static boolean truthy(Object v) {
        return v instanceof Double d ? d != 0 : v != null && !v.equals("");
    }

    static double number(Object v) {
        if (v instanceof Double d) return d;
        throw new LuaApiException("number expected, got " + text(v));
    }

    static String text(Object v) {
        return v instanceof Double d && d == Math.rint(d) && Math.abs(d) < 1e15 ? String.valueOf(d.longValue()) : String.valueOf(v);
    }
}
