package de.marcel1853.crazypc.api;

/** Sammelt die Lua-Befehle eines Geräts oder einer Bibliothek. */
public interface LuaMethods {
    /** Läuft auf dem Server-Thread, darf also die Welt lesen und ändern. Jeder Aufruf wartet auf den nächsten Tick. */
    LuaMethods add(String name, Method method);

    /** Läuft sofort auf dem Thread des Computers: schnell, aber ohne Zugriff auf Welt, Blöcke oder Inventare. */
    LuaMethods addFast(String name, Method method);

    @FunctionalInterface
    interface Method {
        /**
         * Rückgabe: null, Boolean, Zahl, String, List (Lua-Tabelle ab 1), Map (Tabelle) oder Object[] für mehrere Werte.
         * Fehler für das Lua-Programm: {@link LuaApiException} werfen.
         */
        Object call(ComputerAccess computer, LuaArguments args);
    }
}
