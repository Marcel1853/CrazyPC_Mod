package de.marcel1853.crazypc.lua;

import static de.marcel1853.crazypc.Lang.tr;

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Zustand einer Lua-Umgebung (ein Computer). Begrenzt Rechenzeit pro Tick,
 * Tabellengröße, Stringlänge und Koroutinen, damit kein Programm den Server belastet.
 */
public class LuaState {
    public final LuaTable globals = new LuaTable();
    public LuaTable stringMeta;
    LuaFunction nextFunction;

    /** Wird aufgerufen, wenn das Befehlsbudget aufgebraucht ist (blockiert bis zum nächsten Tick). */
    public interface Scheduler {
        int waitForBudget() throws InterruptedException;
    }

    private final Scheduler scheduler;
    private int remaining;
    public volatile boolean killed;

    int depth;
    public int maxDepth = 180;
    public int maxTableSize = 65536;
    public int maxStringLength = 1 << 20;
    public int maxCoroutines = 64;

    final Set<Coroutine> coroutines = Collections.newSetFromMap(new ConcurrentHashMap<>());
    Coroutine current; // null = Hauptthread

    public LuaState(Scheduler scheduler) {
        this.scheduler = scheduler;
        Stdlib.install(this);
    }

    /** Ein Rechenschritt; blockiert, wenn das Budget dieses Ticks aufgebraucht ist. */
    public final void step() {
        if (--remaining <= 0) refill();
    }

    /** Verbraucht mehrere Schritte auf einmal (z. B. für langsame Festplattenzugriffe). */
    public final void consume(int steps) {
        remaining -= steps;
        if (remaining <= 0) refill();
    }

    public final int getRemaining() {
        return remaining;
    }

    public final void setRemaining(int r) {
        remaining = r;
    }

    private void refill() {
        checkKilled();
        try {
            remaining = scheduler.waitForBudget();
        } catch (InterruptedException e) {
            throw new LuaKilled();
        }
        checkKilled();
    }

    public final void checkKilled() {
        if (killed || Thread.currentThread().isInterrupted()) throw new LuaKilled();
    }

    void enterCall() {
        if (++depth > maxDepth) {
            depth--;
            throw new LuaError("stack overflow");
        }
    }

    void checkTableSet(LuaTable t, Object key, Object value) {
        if (value != null && t.approxSize() >= maxTableSize && t.get(key) == null) {
            throw new LuaError(tr("not enough memory (Tabelle zu groß, mehr RAM einbauen)"));
        }
    }

    void checkTableSize(LuaTable t) {
        if (t.approxSize() > maxTableSize) throw new LuaError(tr("not enough memory (Tabelle zu groß, mehr RAM einbauen)"));
    }

    public void checkStringLength(long len) {
        if (len > maxStringLength) throw new LuaError(tr("not enough memory (Text zu lang, mehr RAM einbauen)"));
    }

    /** Beendet alle Koroutinen-Threads. */
    public void kill() {
        killed = true;
        for (Coroutine c : coroutines) c.kill();
        coroutines.clear();
    }

    // ------------------------------------------------------------------
    // Laden von Quelltext
    // ------------------------------------------------------------------

    /** Prüft Programmtexte, die ein Programm laden will; ein Fehler verhindert das Laden. */
    public java.util.function.@org.jspecify.annotations.Nullable BiConsumer<String, LuaTable> onLoad;

    public LuaFunction load(String source, String chunkName, LuaTable env) {
        Ast.Proto p = new Parser(source, chunkName).parseChunk();
        return new Ast.Closure(p, new Ast.Cell[0], env != null ? env : globals);
    }

    public Object[] call(Object fn, Object... args) {
        return Lua.call(this, fn, args);
    }

    public Coroutine currentCoroutine() {
        return current;
    }
}
