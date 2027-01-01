package de.marcel1853.crazypc.machine;

import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.IntPredicate;
import java.util.function.ToIntFunction;

/** Verteilt die Eingänge gleichmäßig auf alle Reihen; leere Reihen bekommen etwas von dem, wovon am meisten da ist. */
final class MachineSplit {
    private MachineSplit() {
    }

    private static final class Group {
        final ItemStack kind;
        final int unit;
        final List<Integer> lanes = new ArrayList<>();
        int total;

        Group(ItemStack kind, int unit) {
            this.kind = kind;
            this.unit = Math.max(1, unit);
        }
    }

    /**
     * in = Eingang je Reihe (wird verändert), busy = Reihe arbeitet gerade, unit = so viel braucht ein Durchgang davon.
     * Zweimal hintereinander aufgerufen ändert sich nichts mehr.
     */
    static boolean spread(ItemStack[] in, IntPredicate busy, ToIntFunction<ItemStack> unit) {
        List<Group> groups = new ArrayList<>();
        List<Integer> free = new ArrayList<>();
        for (int i = 0; i < in.length; i++) {
            ItemStack s = in[i];
            if (s.isEmpty()) {
                free.add(i);
                continue;
            }
            Group g = groups.stream().filter(x -> ItemStack.isSameItemSameComponents(x.kind, s)).findFirst().orElse(null);
            if (g == null) groups.add(g = new Group(s.copyWithCount(1), unit.applyAsInt(s)));
            g.total += s.getCount();
            g.lanes.add(i);
        }
        for (int lane : free) {
            Group best = null;
            for (Group g : groups) {
                if (g.total / g.unit > g.lanes.size() && (best == null || share(g) > share(best))) best = g;
            }
            if (best == null) break;
            best.lanes.add(lane);
        }
        boolean changed = false;
        for (Group g : groups) changed |= fill(in, busy, g);
        return changed;
    }

    private static double share(Group g) {
        return (double) g.total / g.unit / g.lanes.size();
    }

    private static boolean fill(ItemStack[] in, IntPredicate busy, Group g) {
        // Wer schon arbeitet oder mehr hat, kommt zuerst dran und behält so seinen Fortschritt
        g.lanes.sort(Comparator.comparing((Integer i) -> !busy.test(i)).thenComparing(i -> -in[i].getCount()).thenComparing(i -> i));
        int n = g.lanes.size(), max = g.kind.getMaxStackSize(), left = g.total;
        int[] get = new int[n];
        for (boolean more = true; more; ) {
            more = false;
            for (int i = 0; i < n; i++) {
                if (left < g.unit || get[i] + g.unit > max) continue;
                get[i] += g.unit;
                left -= g.unit;
                more = true;
            }
        }
        for (int i = 0; i < n && left > 0; i++) {
            int add = Math.min(left, max - get[i]);
            get[i] += add;
            left -= add;
        }
        boolean changed = false;
        for (int i = 0; i < n; i++) {
            int lane = g.lanes.get(i);
            if (in[lane].getCount() == get[i]) continue;
            in[lane] = get[i] == 0 ? ItemStack.EMPTY : g.kind.copyWithCount(get[i]);
            changed = true;
        }
        return changed;
    }
}
