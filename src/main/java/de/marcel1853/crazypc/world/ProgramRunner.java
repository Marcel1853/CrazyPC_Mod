package de.marcel1853.crazypc.world;

import static de.marcel1853.crazypc.Lang.tr;
import static de.marcel1853.crazypc.lua.Args.*;

import de.marcel1853.crazypc.api.ComputerAccess;
import de.marcel1853.crazypc.api.CrazyPcApi;
import de.marcel1853.crazypc.api.LuaApiException;
import de.marcel1853.crazypc.api.ProgramContext;
import de.marcel1853.crazypc.api.ProgramLanguage;
import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.lua.Lua;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaFunction;
import de.marcel1853.crazypc.lua.LuaState;
import de.marcel1853.crazypc.lua.LuaTable;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/** Startet Programme in den Sprachen anderer Mods. Das BIOS fragt hier für jede Datei nach, die es lädt. */
public final class ProgramRunner {
    private ProgramRunner() {
    }

    private record Context(LuaState state, LuaTable env, Object[] luaArgs, String path, String source, ComputerAccess computer) implements ProgramContext {
        @Override
        public List<String> args() {
            return Arrays.stream(luaArgs).filter(Objects::nonNull).map(Lua::tostringRaw).toList();
        }

        @Override
        public void step(int count) {
            state.consume(Math.max(1, count));
        }

        @Override
        public Object[] call(String function, Object... args) {
            Object f = env;
            for (String part : function.split("\\.")) f = f instanceof LuaTable ? Lua.index(state, f, part) : null;
            if (f == null) throw new LuaApiException(tr("Diese Lua-Funktion gibt es nicht: ") + function);
            return ApiBridge.call(state, f, args);
        }

        @Override
        public Object[] runLua(String lua) {
            LuaFunction f;
            try {
                f = state.load(lua, "@" + path.substring(path.lastIndexOf('/') + 1), env);
            } catch (LuaError e) {
                throw new LuaApiException(e.getMessage());
            }
            return ApiBridge.call(state, f, Arrays.stream(luaArgs).map(a -> ApiBridge.fromLua(state, a, 0)).toArray());
        }
    }

    /** {@code os.languages()} → Endung und Name; {@code os.loadProgram(pfad, text, env)} → Funktion oder nil bei Lua. */
    public static void install(LuaTable os, Computer c) {
        os.put("languages", LuaFunction.of("languages", (s, a) -> {
            LuaTable t = new LuaTable();
            CrazyPcApi.languages().forEach((extension, l) -> t.put(extension, l.name()));
            return ret(t);
        }));
        os.put("loadProgram", LuaFunction.of("loadProgram", (s, a) -> {
            String path = checkString(a, 0, "loadProgram"), source = checkString(a, 1, "loadProgram");
            LuaTable env = a.length > 2 && a[2] instanceof LuaTable t ? t : s.globals;
            ProgramLanguage language = CrazyPcApi.isProgram(path) ? CrazyPcApi.languageOf(path) : null;
            if (language == null) return ret((Object) null);
            try {
                c.trust.load(source, env);
            } catch (LuaError e) {
                return ret((Object) null);   // gleich danach lehnt load den Text mit dem Grund ab
            }
            String name = path.substring(path.lastIndexOf('/') + 1);
            return ret(LuaFunction.of(name, (state, args) -> {
                Context context = new Context(state, env, args, path, source, new ApiBridge.Access(c, ""));
                try {
                    return ApiBridge.many(ApiBridge.guard(name, () -> language.run(context)));
                } catch (LuaError e) {
                    throw new LuaError(e.value, true);   // die Zeile nennt die Sprache selbst
                }
            }));
        }));
    }
}
