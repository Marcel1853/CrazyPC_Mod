package de.marcel1853.crazypc.lua;

import static de.marcel1853.crazypc.Lang.tr;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

/**
 * Lua-Koroutine. Jede Koroutine läuft auf einem eigenen virtuellen Thread;
 * es läuft aber immer nur genau einer gleichzeitig (Übergabe über Warteschlangen).
 */
public final class Coroutine {
    public enum Status { SUSPENDED, RUNNING, NORMAL, DEAD }

    private record Msg(int kind, Object[] vals, Throwable err) {
    }

    private static final int VALUES = 0, DONE = 1, ERROR = 2;

    private final LuaState L;
    private final LuaFunction fn;
    volatile Status status = Status.SUSPENDED;
    private Thread thread;
    private final BlockingQueue<Msg> toCo = new LinkedBlockingQueue<>();
    private final BlockingQueue<Msg> fromCo = new LinkedBlockingQueue<>();
    private int savedDepth;

    public Coroutine(LuaState L, LuaFunction fn) {
        this.L = L;
        this.fn = fn;
    }

    public String statusName() {
        return status.name().toLowerCase(java.util.Locale.ROOT);
    }

    public Object[] resume(Object[] args) {
        if (status == Status.DEAD) throw new LuaError("cannot resume dead coroutine");
        if (status != Status.SUSPENDED) throw new LuaError("cannot resume non-suspended coroutine");
        Coroutine prev = L.current;
        int prevDepth = L.depth;
        if (prev != null) prev.status = Status.NORMAL;
        status = Status.RUNNING;
        L.current = this;
        L.depth = savedDepth;
        Msg m;
        try {
            if (thread == null) {
                if (L.coroutines.size() >= L.maxCoroutines) {
                    status = Status.SUSPENDED;
                    throw new LuaError(tr("too many coroutines (mehr RAM einbauen)"));
                }
                L.coroutines.add(this);
                thread = Thread.ofVirtual().name("crazypc-coroutine").start(this::run);
            }
            toCo.add(new Msg(VALUES, args, null));
            m = take(fromCo);
        } finally {
            L.current = prev;
            L.depth = prevDepth;
            if (prev != null) prev.status = Status.RUNNING;
        }
        switch (m.kind) {
            case VALUES -> {
                status = Status.SUSPENDED;
                return m.vals;
            }
            case DONE -> {
                status = Status.DEAD;
                L.coroutines.remove(this);
                return m.vals;
            }
            default -> {
                status = Status.DEAD;
                L.coroutines.remove(this);
                if (m.err instanceof LuaKilled k) throw k;
                if (m.err instanceof LuaError e) throw e;
                throw new LuaError(String.valueOf(m.err));
            }
        }
    }

    /** Wird im Thread der laufenden Koroutine aufgerufen. */
    public static Object[] yield(LuaState L, Object[] vals) {
        Coroutine co = L.current;
        if (co == null) throw new LuaError("attempt to yield from outside a coroutine");
        co.savedDepth = L.depth;
        co.fromCo.add(new Msg(VALUES, vals, null));
        return co.take(co.toCo).vals;
    }

    private Msg take(BlockingQueue<Msg> q) {
        try {
            return q.take();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new LuaKilled();
        }
    }

    private void run() {
        Msg first;
        try {
            first = toCo.take();
        } catch (InterruptedException e) {
            return;
        }
        try {
            Object[] r = fn.call(L, first.vals);
            fromCo.add(new Msg(DONE, r, null));
        } catch (LuaError | LuaKilled e) {
            fromCo.add(new Msg(ERROR, null, e));
        } catch (StackOverflowError e) {
            fromCo.add(new Msg(ERROR, null, new LuaError("stack overflow")));
        } catch (Throwable e) {   // auch OutOfMemoryError: Ohne Antwort würde resume ewig warten
            fromCo.add(new Msg(ERROR, null, new LuaError(tr("Java-Fehler: ") + e)));
        }
    }

    /**
     * Beendet eine wartende Koroutine und gibt ihren Platz frei; ohne das zählt sie bis zum Ausschalten mit.
     * Wartet, bis ihr Thread fertig ist, denn der zählt dabei noch die Aufruftiefe herunter.
     */
    void close() {
        if (status == Status.DEAD) return;
        if (status != Status.SUSPENDED) throw new LuaError("cannot close a " + statusName() + " coroutine");
        int depth = L.depth;
        kill();
        L.coroutines.remove(this);
        try {
            if (thread != null) thread.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new LuaKilled();
        }
        L.depth = depth;
    }

    void kill() {
        status = Status.DEAD;
        if (thread != null) thread.interrupt();
    }
}
