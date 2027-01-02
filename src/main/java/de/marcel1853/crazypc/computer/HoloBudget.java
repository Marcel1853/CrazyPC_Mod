package de.marcel1853.crazypc.computer;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.IntSupplier;

/** Wie viele Hologramm-Teile die Grafikkarten eines Computers schaffen und welche Geräte sie sich teilen. Wer zuerst da war, geht vor. */
public final class HoloBudget {
    private final Map<Object, IntSupplier> users = new LinkedHashMap<>();
    private volatile int max;

    void reset(Hardware hw) {
        max = hw.holoParts();
    }

    /** Alle Karten zusammen; 0 = keine Grafikkarte. */
    public int max() {
        return max;
    }

    public synchronized int used() {
        return users.values().stream().mapToInt(IntSupplier::getAsInt).sum();
    }

    /** Gerät anmelden; true, wenn es mit allen früheren zusammen noch passt. */
    public synchronized boolean use(Object device, IntSupplier load) {
        users.put(device, load);
        int sum = 0;
        for (var e : users.entrySet()) {
            sum += e.getValue().getAsInt();
            if (e.getKey() == device) break;
        }
        return max > 0 && sum <= max;
    }

    /** Passt es noch, wenn dieses Gerät künftig so viel braucht? */
    public synchronized boolean fits(Object device, int load) {
        IntSupplier now = users.get(device);
        return used() - (now == null ? 0 : now.getAsInt()) + load <= max;
    }

    public synchronized void remove(Object device) {
        users.remove(device);
    }

    /** Anteil an der Auslastung der Karten: Hologramme lasten sie höchstens zur Hälfte aus. */
    double load() {
        return max == 0 ? 0 : Math.min(0.5, 0.5 * used() / max);
    }
}
