package de.marcel1853.crazypc.lua;

/** Basisklasse aller aufrufbaren Lua-Funktionen. */
public abstract class LuaFunction {
    public final String name;

    protected LuaFunction(String name) {
        this.name = name;
    }

    public abstract Object[] call(LuaState state, Object[] args);

    /** Kurzform für Java-Funktionen. */
    @FunctionalInterface
    public interface Body {
        Object[] call(LuaState state, Object[] args);
    }

    public static LuaFunction of(String name, Body body) {
        return new LuaFunction(name) {
            @Override
            public Object[] call(LuaState state, Object[] args) {
                return body.call(state, args);
            }
        };
    }
}
