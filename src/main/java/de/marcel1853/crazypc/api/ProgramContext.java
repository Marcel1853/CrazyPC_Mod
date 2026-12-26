package de.marcel1853.crazypc.api;

import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Ein laufendes Programm in einer eigenen Sprache. Alle Methoden nur auf dem Thread von {@link ProgramLanguage#run} aufrufen.
 * Fehler aus Lua kommen als {@link LuaApiException}; wird der Computer ausgeschaltet, fliegt ein {@link Error}, den man nicht fangen darf.
 */
public interface ProgramContext {
    /** Pfad auf dem Computer, z. B. {@code "spiele/schlange.bas"}. */
    String path();

    String source();

    /** Wörter hinter dem Programmnamen. */
    List<String> args();

    ComputerAccess computer();

    /** Ein Rechenschritt, etwa je Anweisung. Ist die Rechenzeit der CPU aufgebraucht, wartet er auf den nächsten Tick. */
    default void step() {
        step(1);
    }

    void step(int count);

    /**
     * Ruft eine Lua-Funktion mit ihrem Namen auf, z. B. {@code call("peripheral.call", "left", "getItems")}.
     * Werte wie bei {@link LuaMethods.Method}; Lua-Tabellen kommen als Map (Kopie, Zahlen sind Double), Funktionen als {@link LuaCallable}.
     *
     * @return alle Rückgabewerte, vielleicht keine
     */
    Object[] call(String function, @Nullable Object... args);

    /** Lua-Code mit den Argumenten des Programms ausführen, z. B. übersetzten Quelltext. */
    Object[] runLua(String lua);

    default void print(@Nullable Object value) {
        call("print", value);
    }

    default void write(@Nullable Object value) {
        call("write", value);
    }

    /** Wartet auf eine Eingabezeile. */
    default String readLine() {
        return first(call("read")) instanceof String s ? s : "";
    }

    default void sleep(double seconds) {
        call("sleep", seconds);
    }

    /** Wartet auf ein Ereignis; {@code filter} null = jedes. Erster Wert ist sein Name. Strg+T beendet das Programm. */
    default Object[] pullEvent(@Nullable String filter) {
        return call("os.pullEvent", filter);
    }

    private static @Nullable Object first(Object[] values) {
        return values.length == 0 ? null : values[0];
    }
}
