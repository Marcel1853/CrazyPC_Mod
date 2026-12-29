package de.marcel1853.crazypc.conduit;

import de.marcel1853.crazypc.core.init.ModItems;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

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

    /** Farbe, in der das Kabel type an Seite d weitergeht, oder −1. Zählt nur, wenn beide Bündel den Adapter kennen. */
    static int to(ConduitBlockEntity be, int type, Direction d) {
        if (own(be.adapters(), d) != type) return -1;
        int to = other(be.adapters(), d);
        ConduitBlockEntity o = be.beside(d);
        return o != null && o.has(to) && own(o.adapters(), d.getOpposite()) == to && other(o.adapters(), d.getOpposite()) == type ? to : -1;
    }

    static void connect(ConduitBlockEntity be, Direction d, int own, int other) {
        ConduitBlockEntity o = be.beside(d);
        if (o == null || !be.has(own) || !o.has(other)) return;
        be.adapters = with(be.adapters, d, own, other);
        o.adapters = with(o.adapters, d.getOpposite(), other, own);
        be.changed();
        o.changed();
    }

    static void disconnect(ConduitBlockEntity be, Direction d, boolean drop) {
        if (own(be.adapters, d) < 0) return;
        be.adapters = without(be.adapters, d);
        ConduitBlockEntity o = be.beside(d);
        if (o != null) {
            o.adapters = without(o.adapters, d.getOpposite());
            o.changed();
        }
        if (drop && be.getLevel() != null) Block.popResource(be.getLevel(), be.getBlockPos(), new ItemStack(ModItems.CABLE_ADAPTER.get()));
        if (!be.isRemoved()) be.changed();
    }
}
