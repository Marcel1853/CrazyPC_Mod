package de.marcel1853.crazypc.conduit;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import de.marcel1853.crazypc.port.Capabilities;

/** Sucht rund um ein Bündel nach Inventaren, Tanks und fremden Stromanschlüssen. */
final class HandlerSides {
    private HandlerSides() {
    }

    /** Bits wie in {@link ConduitBlockEntity#handlerSides}; old = bisheriger Stand. */
    static int find(ConduitBlockEntity be, int old) {
        if (!(be.getLevel() instanceof ServerLevel sl)) return old;
        int found = 0;
        for (Direction d : Direction.values()) {
            BlockPos n = be.getBlockPos().relative(d);
            if (!sl.isLoaded(n)) {   // nicht geladen: Stand behalten
                found |= old & (1 | 1 << 6 | 1 << 12 | 1 << 18 | 1 << 24) << d.ordinal();
                continue;
            }
            if (be.has(ConduitTypes.REDSTONE) && !sl.isEmptyBlock(n)) found |= old & 1 << d.ordinal() + 12;
            Direction to = d.getOpposite();
            if (be.has(ConduitTypes.ITEMS) && Capabilities.find(sl, Capabilities.Item.BLOCK, n, to) != null) found |= 1 << d.ordinal();
            if ((found & 1 << d.ordinal()) != 0 && be.isOpen(ConduitTypes.ITEMS, d) && be.settings(be.slotOf(ConduitTypes.ITEMS), d).controller()) found |= 1 << d.ordinal() + 24;
            if (be.has(ConduitTypes.WATER) && Capabilities.find(sl, Capabilities.Fluid.BLOCK, n, to) != null) found |= 1 << d.ordinal() + 6;
            if (be.has(ConduitTypes.POWER) && PowerNetworks.foreign(sl, n, to) != null) found |= 1 << d.ordinal() + 18;
        }
        return found;
    }
}
