package de.marcel1853.crazypc.port;

import java.util.function.Predicate;
import org.jspecify.annotations.Nullable;

public final class ResourceHandlerUtil {
    private ResourceHandlerUtil() {
    }

    /** Füllt erst Plätze auf, an denen das Gleiche schon liegt, dann leere. */
    public static <T> int insertStacking(ResourceHandler<T> to, T what, int max, TransactionContext tx) {
        int n = 0;
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < to.size() && n < max; i++) {
                if (to.getAmountAsLong(i) > 0 == (pass == 0)) n += to.insert(i, what, max - n, tx);
            }
        }
        return n;
    }

    public static <T> int moveStacking(@Nullable ResourceHandler<T> from, @Nullable ResourceHandler<T> to, Predicate<T> want, int max,
                                       @Nullable TransactionContext tx) {
        return move(from, to, want, max, tx, true);
    }

    public static <T> int move(@Nullable ResourceHandler<T> from, @Nullable ResourceHandler<T> to, Predicate<T> want, int max,
                               @Nullable TransactionContext tx) {
        return move(from, to, want, max, tx, false);
    }

    private static <T> int move(@Nullable ResourceHandler<T> from, @Nullable ResourceHandler<T> to, Predicate<T> want, int max,
                                @Nullable TransactionContext tx, boolean stacking) {
        if (from == null || to == null) return 0;
        int moved = 0;
        for (int i = 0; i < from.size() && moved < max; i++) {
            if (from.getAmountAsLong(i) <= 0) continue;
            T r = from.getResource(i);
            if (!want.test(r)) continue;
            int can;
            try (Transaction t = Transaction.open(tx)) {
                can = put(to, r, from.extract(i, r, max - moved, t), t, stacking);
            }
            if (can <= 0) continue;
            try (Transaction t = Transaction.open(tx)) {
                if (from.extract(i, r, can, t) != can || put(to, r, can, t, stacking) != can) continue;
                t.commit();
                moved += can;
            }
        }
        return moved;
    }

    private static <T> int put(ResourceHandler<T> to, T r, int n, TransactionContext tx, boolean stacking) {
        return n <= 0 ? 0 : stacking ? insertStacking(to, r, n, tx) : to.insert(r, n, tx);
    }
}
