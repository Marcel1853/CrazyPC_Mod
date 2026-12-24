package de.marcel1853.crazypc.api;

import static de.marcel1853.crazypc.Lang.tr;

import org.jspecify.annotations.Nullable;

import java.util.Map;

/** Übergebene Werte eines Lua-Aufrufs, gezählt ab 0. Falscher oder fehlender Wert → {@link LuaApiException}. */
public final class LuaArguments {
    private final String method;
    private final Object[] values;

    /** Werte: null, Boolean, Double, String oder Map (Lua-Tabelle). */
    public LuaArguments(String method, Object[] values) {
        this.method = method;
        this.values = values;
    }

    public int count() {
        return values.length;
    }

    public @Nullable Object get(int i) {
        return i < values.length ? values[i] : null;
    }

    public boolean has(int i) {
        return get(i) != null;
    }

    public String getString(int i) {
        return get(i) instanceof String s ? s : bad(i, "Text");
    }

    public double getDouble(int i) {
        return get(i) instanceof Double d ? d : bad(i, tr("Zahl"));
    }

    public int getInt(int i) {
        return (int) getDouble(i);
    }

    public boolean getBoolean(int i) {
        return get(i) instanceof Boolean b ? b : bad(i, tr("true oder false"));
    }

    /** Lua-Tabelle als Map; Zahlen-Schlüssel sind Double (1.0, 2.0 …). */
    public Map<?, ?> getTable(int i) {
        return get(i) instanceof Map<?, ?> m ? m : bad(i, tr("Tabelle"));
    }

    public String getString(int i, String fallback) {
        return has(i) ? getString(i) : fallback;
    }

    public double getDouble(int i, double fallback) {
        return has(i) ? getDouble(i) : fallback;
    }

    public int getInt(int i, int fallback) {
        return has(i) ? getInt(i) : fallback;
    }

    public boolean getBoolean(int i, boolean fallback) {
        return has(i) ? getBoolean(i) : fallback;
    }

    private <T> T bad(int i, String want) {
        throw new LuaApiException(method + tr(": Wert ") + (i + 1) + tr(" muss ") + want + tr(" sein"));
    }
}
