package de.marcel1853.crazypc.port;

import org.jspecify.annotations.Nullable;

public final class EnergyHandlerUtil {
    private EnergyHandlerUtil() {
    }

    /** Bewegt so viel, wie hinausgeht und hineinpasst. */
    public static int move(@Nullable EnergyHandler from, @Nullable EnergyHandler to, int max, @Nullable TransactionContext tx) {
        if (from == null || to == null || max <= 0) return 0;
        int can;
        try (Transaction t = Transaction.open(tx)) {
            can = to.insert(from.extract(max, t), t);
        }
        if (can <= 0) return 0;
        try (Transaction t = Transaction.open(tx)) {
            if (from.extract(can, t) != can || to.insert(can, t) != can) return 0;
            t.commit();
            return can;
        }
    }
}
