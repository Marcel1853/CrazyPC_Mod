package de.marcel1853.crazypc.lua;

import de.marcel1853.crazypc.lua.Ast.Proto;

import java.util.ArrayList;
import java.util.List;

/** Verwaltung lokaler Variablen und Upvalues einer Funktion beim Parsen. */
final class FuncState {
    final FuncState parent;
    final Proto proto = new Proto();
    final List<String> activeNames = new ArrayList<>();
    final List<Integer> activeSlots = new ArrayList<>();
    final List<String> upNames = new ArrayList<>();
    final List<Boolean> upFromLocal = new ArrayList<>();
    final List<Integer> upIndex = new ArrayList<>();
    int nextSlot;

    /** Sprünge, deren Marke noch fehlt; active = Zahl der lokalen Variablen, die dort gelten. */
    static final class Jump {
        final String label;
        final int line;
        int active;

        Jump(String label, int line, int active) {
            this.label = label;
            this.line = line;
            this.active = active;
        }
    }

    final List<Jump> jumps = new ArrayList<>();

    FuncState(FuncState parent) {
        this.parent = parent;
    }

    int declare(String name) {
        int slot = nextSlot++;
        if (nextSlot > proto.numSlots) proto.numSlots = nextSlot;
        activeNames.add(name);
        activeSlots.add(slot);
        return slot;
    }

    int findLocal(String name) {
        for (int i = activeNames.size() - 1; i >= 0; i--) {
            if (activeNames.get(i).equals(name)) return activeSlots.get(i);
        }
        return -1;
    }

    int findUpval(String name) {
        int i = upNames.indexOf(name);
        if (i >= 0) return i;
        if (parent == null) return -1;
        int local = parent.findLocal(name);
        if (local >= 0) return addUp(name, true, local);
        int up = parent.findUpval(name);
        if (up >= 0) return addUp(name, false, up);
        return -1;
    }

    private int addUp(String name, boolean fromLocal, int idx) {
        upNames.add(name);
        upFromLocal.add(fromLocal);
        upIndex.add(idx);
        return upNames.size() - 1;
    }
}
