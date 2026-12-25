package de.marcel1853.crazypc.port;

import java.util.LinkedHashMap;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/** Übertragung, die ganz oder gar nicht stattfindet: ohne {@link #commit} macht {@link #close} alles rückgängig. */
public final class Transaction implements AutoCloseable, TransactionContext {
    private static final ThreadLocal<Transaction> CURRENT = new ThreadLocal<>();

    private final @Nullable Transaction parent;
    private final Map<SnapshotJournal<?>, Object> before = new LinkedHashMap<>();
    private boolean closed;

    private Transaction(@Nullable Transaction parent) {
        this.parent = parent;
        CURRENT.set(this);
    }

    public static Transaction openRoot() {
        if (CURRENT.get() != null) throw new IllegalStateException("Es läuft schon eine Übertragung");
        return new Transaction(null);
    }

    /** Teil einer laufenden Übertragung, ohne eine solche eine neue. */
    public static Transaction open(@Nullable TransactionContext in) {
        if (in == null) return openRoot();
        if (CURRENT.get() != in) throw new IllegalStateException("Nicht die innerste Übertragung");
        return new Transaction((Transaction) in);
    }

    static Transaction openHere() {
        return new Transaction(CURRENT.get());
    }

    <T> void remember(SnapshotJournal<T> j) {
        if (closed) throw new IllegalStateException("Übertragung ist schon beendet");
        if (!before.containsKey(j)) before.put(j, j.createSnapshot());
    }

    private void end() {
        if (CURRENT.get() != this) throw new IllegalStateException("Nicht die innerste Übertragung");
        closed = true;
        if (parent == null) CURRENT.remove();
        else CURRENT.set(parent);
    }

    public void commit() {
        if (closed) throw new IllegalStateException("Übertragung ist schon beendet");
        end();
        if (parent != null) before.forEach(parent.before::putIfAbsent);
        else before.forEach(Transaction::commitRoot);
    }

    @Override
    public void close() {
        if (closed) return;
        end();
        before.forEach(Transaction::revert);
    }

    @SuppressWarnings("unchecked")
    private static <T> void commitRoot(SnapshotJournal<T> j, Object o) {
        j.onRootCommit((T) o);
    }

    @SuppressWarnings("unchecked")
    private static <T> void revert(SnapshotJournal<T> j, Object o) {
        j.revertToSnapshot((T) o);
    }

    @Override
    public int depth() {
        return parent == null ? 0 : parent.depth() + 1;
    }
}
