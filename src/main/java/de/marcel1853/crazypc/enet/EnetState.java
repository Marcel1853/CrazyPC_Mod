package de.marcel1853.crazypc.enet;

import de.marcel1853.crazypc.computer.Computer;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

/** Ender-Netz-Zustand eines Computers: geöffnet?, Schlüssel zum Verschlüsseln und für Relais mit Passwort, angebotene Dienste (host). */
public final class EnetState {
    private static final Map<Computer, EnetState> STATES = Collections.synchronizedMap(new WeakHashMap<>());

    public volatile boolean open;
    public volatile @Nullable String key;
    /** Funkt die Signale der GPS-Stationen an seinem Kabel weiter (gps.broadcast). */
    public volatile boolean gps;
    /** Protokoll → Hostname */
    public final Map<String, String> hosts = new ConcurrentHashMap<>();

    public static EnetState of(Computer c) {
        return STATES.computeIfAbsent(c, k -> new EnetState());
    }

    /** Beim Einschalten: alles vergessen (geschlossen, keine Dienste). */
    public static EnetState reset(Computer c) {
        EnetState s = new EnetState();
        STATES.put(c, s);
        return s;
    }
}
