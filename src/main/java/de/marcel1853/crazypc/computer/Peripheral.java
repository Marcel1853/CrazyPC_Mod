package de.marcel1853.crazypc.computer;

import de.marcel1853.crazypc.lua.LuaTable;

/** Ein Gerät, das an einen Computer angeschlossen werden kann. */
public interface Peripheral {
    String getPeripheralType();

    /** Weitere Typen, unter denen peripheral.find das Gerät findet (z. B. "inventory"). */
    default java.util.List<String> extraTypes() {
        return java.util.List.of();
    }

    /** Erzeugt die Lua-Methoden; Aufrufe laufen auf dem Lua-Thread. */
    LuaTable createMethods(Computer computer, String side);

    /** Woran ein Programm merkt, dass seine gemerkten Methoden noch das richtige Gerät treffen. */
    default @org.jspecify.annotations.Nullable Object identity() {
        return this;
    }

    default void attach(Computer computer, String side) {
    }

    default void detach(Computer computer, String side) {
    }

    /** Strom in FE/t, den das Gerät vom Computer bezieht (übers Kabel wie bei USB); 0 = keiner oder eigener Anschluss. */
    default double busPower() {
        return 0;
    }

    /** Name im Netzwerk (z. B. "monitor_0"); null = über Kabel nicht erreichbar. Nur auf dem Server-Thread. */
    default @org.jspecify.annotations.Nullable String networkName() {
        return null;
    }
}
