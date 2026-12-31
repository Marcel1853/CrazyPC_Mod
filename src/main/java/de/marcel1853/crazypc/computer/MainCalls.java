package de.marcel1853.crazypc.computer;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaKilled;

import java.util.Queue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

/** Aufrufe vom Lua-Thread an den Server-Thread. */
final class MainCalls {
    private MainCalls() {
    }

    /** Reiht die Aufgabe ein und wartet auf das Ergebnis; ticks zählt nur, solange der Computer läuft. */
    static <T> T call(Queue<Runnable> tasks, LongSupplier ticks, Supplier<T> task) {
        CompletableFuture<T> f = new CompletableFuture<>();
        tasks.add(() -> {
            try {
                f.complete(task.get());
            } catch (Throwable t) {
                f.completeExceptionally(t);
            }
        });
        try {
            long since = ticks.getAsLong();
            while (true) {
                try {
                    return f.get(10, TimeUnit.SECONDS);
                } catch (TimeoutException e) {
                    // Ist niemand in der Nähe, ruht der Block: dann geht es später weiter, das ist kein Fehler
                    if (ticks.getAsLong() - since > 100) throw new LuaError(tr("Zeitüberschreitung"));
                    since = ticks.getAsLong();
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new LuaKilled();
        } catch (ExecutionException e) {
            if (e.getCause() instanceof LuaError le) throw le;
            throw new LuaError(tr("Fehler: ") + e.getCause());
        }
    }

    /** Arbeitet die Aufgaben eines Computers ab. Ein Fehler darin wird gemeldet und darf nicht den ganzen Server mitnehmen. */
    static void run(Queue<Runnable> tasks, int id) {
        Runnable r;
        int n = 0;
        while (n++ < 256 && (r = tasks.poll()) != null) {
            try {
                r.run();
            } catch (RuntimeException e) {
                de.marcel1853.crazypc.CrazyPC.LOGGER.error("CrazyPC: Fehler in einer Aufgabe von Computer {}", id, e);
            }
        }
    }
}
