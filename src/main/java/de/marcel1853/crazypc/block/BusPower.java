package de.marcel1853.crazypc.block;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.Peripheral;

import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Strom für Monitore, Laufwerke, Lautsprecher …: Den zahlt der Computer, an dem sie hängen ({@link Peripheral#busPower}).
 * Erreichen mehrere laufende Computer dasselbe Gerät übers Netzwerk, teilen sie sich den Verbrauch.
 */
final class BusPower {
    /** Gerät → Computer-Nummer → letzte Meldung (Spielzeit). Nur auf dem Server-Thread. */
    private static final Map<Peripheral, Map<Integer, Long>> USERS = new WeakHashMap<>();
    private static final int TIMEOUT = 40;

    private BusPower() {
    }

    /** Anteil dieses Computers in FE/t; wird einmal pro Sekunde berechnet. */
    static double share(Computer c, long now) {
        Set<Peripheral> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        double sum = 0;
        for (Peripheral p : c.getPeripherals().values()) {
            double use = p.busPower();
            if (use <= 0 || !seen.add(p)) continue;   // dasselbe Gerät kann an der Seite und im Netz hängen
            Map<Integer, Long> users = USERS.computeIfAbsent(p, k -> new HashMap<>());
            users.put(c.getId(), now);
            users.values().removeIf(t -> now - t > TIMEOUT || t > now);
            sum += use / users.size();
        }
        return sum;
    }
}
