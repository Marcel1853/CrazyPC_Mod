package de.marcel1853.crazypc.computer;

import de.marcel1853.crazypc.lua.LuaTable;

/** Ein Gerät, das an einen Computer angeschlossen werden kann. */
public interface Peripheral {
    String getPeripheralType();

    /** Erzeugt die Lua-Methoden; Aufrufe laufen auf dem Lua-Thread. */
    LuaTable createMethods(Computer computer, String side);

    default void attach(Computer computer, String side) {
    }

    default void detach(Computer computer, String side) {
    }

    /** Name im Netzwerk (z. B. "monitor_0"); null = über Kabel nicht erreichbar. Nur auf dem Server-Thread. */
    default @org.jspecify.annotations.Nullable String networkName() {
        return null;
    }
}
