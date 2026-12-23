package de.marcel1853.crazypc.lua;

/** Wird geworfen, wenn der Computer ausgeschaltet wird; kann von pcall nicht abgefangen werden. */
public final class LuaKilled extends Error {
    public LuaKilled() {
        super(null, null, false, false);
    }
}
