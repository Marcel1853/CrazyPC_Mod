package de.marcel1853.crazypc.world;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.api.ComputerAccess;
import de.marcel1853.crazypc.api.CrazyPcApi;
import de.marcel1853.crazypc.api.LuaApiException;
import de.marcel1853.crazypc.api.LuaArguments;
import de.marcel1853.crazypc.api.LuaMethods;
import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaFunction;
import de.marcel1853.crazypc.lua.LuaTable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Übersetzt zwischen der Mod-API und dem Lua-Kern. */
public final class ApiBridge {
    private static final int MAX_DEPTH = 16;

    private ApiBridge() {
    }

    record Access(Computer computer, String attachedName) implements ComputerAccess {
        @Override
        public int id() {
            return computer.getId();
        }

        @Override
        public Level level() {
            return computer.host.getLevel();
        }

        @Override
        public BlockPos pos() {
            return computer.host.getBlockPos();
        }

        @Override
        public void queueEvent(String name, Object... values) {
            Object[] e = new Object[values.length + 1];
            e[0] = name;
            for (int i = 0; i < values.length; i++) e[i + 1] = toLua(values[i], 0);
            computer.queueEvent(e);
        }
    }

    /** Schreibt die Methoden in eine Lua-Tabelle. */
    record Methods(LuaTable table, Computer computer, Access access) implements LuaMethods {
        @Override
        public LuaMethods add(String name, Method method) {
            table.put(name, LuaFunction.of(name, (s, a) -> {
                LuaArguments args = arguments(name, a);
                return computer.callMain(() -> run(name, method, args));
            }));
            return this;
        }

        @Override
        public LuaMethods addFast(String name, Method method) {
            table.put(name, LuaFunction.of(name, (s, a) -> run(name, method, arguments(name, a))));
            return this;
        }

        /** Fehler fremder Mods landen im Lua-Programm, nicht im Server. */
        private Object[] run(String name, Method method, LuaArguments args) {
            try {
                Object r = method.call(access, args);
                if (!(r instanceof Object[] many)) return new Object[]{toLua(r, 0)};
                Object[] out = new Object[many.length];
                for (int i = 0; i < many.length; i++) out[i] = toLua(many[i], 0);
                return out;
            } catch (LuaApiException e) {
                throw new LuaError(e.getMessage());
            } catch (LuaError e) {
                throw e;
            } catch (RuntimeException e) {
                throw new LuaError(name + ": " + e);
            }
        }
    }

    /** Bibliotheken anderer Mods als globale Tabellen. */
    public static void addLibraries(LuaTable globals, Computer c) {
        CrazyPcApi.libraries().forEach((name, methods) -> {
            LuaTable t = new LuaTable();
            methods.accept(new Methods(t, c, new Access(c, "")));
            globals.put(name, t);
        });
    }

    private static LuaArguments arguments(String name, Object[] a) {
        Object[] out = new Object[a.length];
        for (int i = 0; i < a.length; i++) out[i] = fromLua(a[i], 0);
        return new LuaArguments(name, out);
    }

    private static Object fromLua(Object v, int depth) {
        if (v == null || v instanceof Boolean || v instanceof String) return v;
        if (v instanceof Number n) return n.doubleValue();
        if (!(v instanceof LuaTable t)) throw new LuaError(tr("Funktionen können nicht übergeben werden"));
        if (depth >= MAX_DEPTH) throw new LuaError(tr("Tabelle zu tief verschachtelt"));
        Map<Object, Object> m = new HashMap<>();
        for (Object[] e = t.next(null); e != null; e = t.next(e[0])) m.put(fromLua(e[0], depth + 1), fromLua(e[1], depth + 1));
        return m;
    }

    static Object toLua(Object v, int depth) {
        if (v == null || v instanceof Boolean || v instanceof String) return v;
        if (v instanceof Number n) return n.doubleValue();
        if (depth >= MAX_DEPTH) throw new LuaError(tr("Tabelle zu tief verschachtelt"));
        LuaTable t = new LuaTable();
        if (v instanceof List<?> l) {
            int i = 1;
            for (Object x : l) t.set(i++, toLua(x, depth + 1));
        } else if (v instanceof Map<?, ?> m) {
            m.forEach((k, x) -> {
                if (k != null && x != null) t.set(toLua(k, depth + 1), toLua(x, depth + 1));
            });
        } else return v.toString();   // z. B. ResourceLocation oder enum
        return t;
    }
}
