package de.marcel1853.crazypc.api;

import java.util.List;

/** Ein Block einer anderen Mod als Gerät für Computer, siehe {@link CrazyPcApi#PERIPHERAL}. */
public interface ApiPeripheral {
    /** Typ für {@code peripheral.getType} und {@code find}, am besten mit Mod-Name: "meinmod_reaktor". */
    String type();

    /** Weitere Typen, unter denen {@code peripheral.find} das Gerät findet. */
    default List<String> extraTypes() {
        return List.of();
    }

    /** Meldet die Lua-Befehle an. */
    void methods(LuaMethods methods);

    /** Ein Computer ist angeschlossen – merken, um ihm Ereignisse zu schicken. Server-Thread. */
    default void attach(ComputerAccess computer) {
    }

    /** Der Computer ist weg oder aus; {@code computer} gleicht dem aus {@link #attach} (equals). Server-Thread. */
    default void detach(ComputerAccess computer) {
    }
}
