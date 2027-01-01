package de.marcel1853.crazypc.computer;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntConsumer;

/** Laufende Timer eines Computers: Nummer und verbleibende Ticks. */
final class Timers {
    private final Map<Integer, Integer> left = new ConcurrentHashMap<>();
    private final AtomicInteger nextId = new AtomicInteger(1);

    int start(double seconds) {
        int id = nextId.getAndIncrement();
        left.put(id, (int) Math.clamp(Math.round(seconds * 20), 1L, (long) Integer.MAX_VALUE));
        return id;
    }

    void cancel(int id) {
        left.remove(id);
    }

    void clear() {
        left.clear();
    }

    void tick(IntConsumer done) {
        for (Map.Entry<Integer, Integer> t : left.entrySet()) {
            int n = t.getValue() - 1;
            if (n <= 0) {
                left.remove(t.getKey());
                done.accept(t.getKey());
            } else {
                left.replace(t.getKey(), t.getValue(), n);   // nicht setValue: Das würde einen gerade abgebrochenen Timer wieder eintragen
            }
        }
    }
}
