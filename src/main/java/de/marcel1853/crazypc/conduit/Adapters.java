package de.marcel1853.crazypc.conduit;

import net.minecraft.core.Direction;

/**
 * Farbadapter eines Bündels, höchstens einer je Seite, gepackt in einen long: je Seite 5 Bit eigene Farbe + 1 und 5 Bit
 * Farbe im Nachbarblock + 1. Beide Blöcke merken sich den Adapter, jeder aus seiner Sicht.
 */
final class Adapters {
    private Adapters() {
    }

    /** Eigenes Kabel, das an Seite d im Adapter steckt, oder −1. */
    static int own(long all, Direction d) {
        return (int) (all >>> d.ordinal() * 10 & 31) - 1;
    }

    /** Kabel des Nachbarblocks, das dort im Adapter steckt, oder −1. */
    static int other(long all, Direction d) {
        return (int) (all >>> d.ordinal() * 10 + 5 & 31) - 1;
    }

    static long with(long all, Direction d, int own, int other) {
        int shift = d.ordinal() * 10;
        return all & ~(1023L << shift) | (long) (own + 1 | other + 1 << 5) << shift;
    }

    static long without(long all, Direction d) {
        return all & ~(1023L << d.ordinal() * 10);
    }
}
