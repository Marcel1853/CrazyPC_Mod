package de.marcel1853.crazypc.api;

/** Eine Funktion: aus Lua bekommen oder in Java geschrieben und an Lua übergeben (z. B. als Rückruf). */
@FunctionalInterface
public interface LuaCallable {
    Object[] call(Object... args);
}
