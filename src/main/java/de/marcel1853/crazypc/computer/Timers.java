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
        left.put(id, Math.max(1, (int) Math.round(seconds * 20)));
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
                t.setValue(n);
            }
        }
    }
}
