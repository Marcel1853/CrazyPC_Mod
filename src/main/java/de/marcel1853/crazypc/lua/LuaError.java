package de.marcel1853.crazypc.lua;

/** Ein Lua-Fehler; value ist der Fehlerwert (meist ein String). */
public class LuaError extends RuntimeException {
    public final Object value;
    /** true, sobald Datei und Zeile vorangestellt wurden (oder nicht gewünscht sind). */
    public boolean positioned;
    /** So viele Lua-Funktionen werden noch übersprungen, bevor die Zeile dazukommt: error(text, 2) meint den Aufrufer. */
    int skip;

    public LuaError(Object value) {
        super(null, null, false, false);
        this.value = value;
    }

    public LuaError(Object value, boolean positioned) {
        this(value);
        this.positioned = positioned;
    }

    @Override
    public String getMessage() {
        return value instanceof String s ? s : Lua.tostringRaw(value);
    }
}
