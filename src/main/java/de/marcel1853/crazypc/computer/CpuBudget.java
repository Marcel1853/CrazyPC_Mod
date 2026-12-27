package de.marcel1853.crazypc.computer;

import de.marcel1853.crazypc.lua.LuaState;

import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;

/** Rechenbudget: So viele Schritte darf ein Computer je Tick machen, danach wartet sein Lua-Thread auf den nächsten Tick. */
final class CpuBudget {
    private final Object lock = new Object();
    private long ticks;
    private volatile int perTick = 1000;
    private final AtomicLong used = new AtomicLong();
    private volatile double usage;

    void reset(int stepsPerTick) {
        perTick = stepsPerTick;
        used.set(0);
        usage = 0;
    }

    void idle() {
        usage = 0;
    }

    int perTick() {
        return perTick;
    }

    /** Geglättete Auslastung, 0 bis 1. */
    double usage() {
        return usage;
    }

    long ticks() {
        synchronized (lock) {
            return ticks;
        }
    }

    void use(int steps) {
        if (steps > 0) used.addAndGet(steps);
    }

    /** Weckt den Lua-Thread, z. B. damit er merkt, dass er aufhören soll. */
    void wake() {
        synchronized (lock) {
            lock.notifyAll();
        }
    }

    /** Ein neuer Tick (Server-Thread); die Musik rechnet mit. */
    void nextTick(int musicSteps) {
        synchronized (lock) {
            ticks++;
            lock.notifyAll();
        }
        double now = Math.min(1.0, (used.getAndSet(0) + musicSteps) / (double) Math.max(1, perTick));
        usage = usage * 0.9 + now * 0.1;
    }

    /** Budget aufgebraucht: wartet auf den nächsten Tick (Lua-Thread). */
    void waitForNext(Supplier<LuaState> lua) throws InterruptedException {
        used.addAndGet(perTick);
        synchronized (lock) {
            long t = ticks;
            while (ticks == t) {
                LuaState l = lua.get();
                if (l == null || l.killed) throw new InterruptedException();
                lock.wait();
            }
        }
    }
}
