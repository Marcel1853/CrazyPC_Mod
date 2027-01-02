package de.marcel1853.crazypc.conduit;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Strom, Items, Flüssigkeiten und Redstone im Netz verteilen (gerechnet wird nur auf dem ersten Bündel). */
final class ConduitTicker {
    private ConduitTicker() {
    }

    static void tick(Level level, BlockPos pos, BlockState state, ConduitBlockEntity be) {
        if (!(level instanceof ServerLevel sl)) return;
        if (be.has(ConduitTypes.POWER)) PowerNetworks.tick(sl, pos);
        if (be.has(ConduitTypes.REDSTONE)) RedstoneNetworks.tick(sl, pos, be);
        be.checkSignal();
        // Anschlüsse anderer Mods können auch ohne Blockänderung kommen und gehen: einmal pro Sekunde nachsehen
        if ((sl.getGameTime() + pos.getX() + 3L * pos.getY() + 7L * pos.getZ()) % 20 == 0) be.refreshSides();   // gleichmäßig auf alle Ticks verteilt
        if (be.has(ConduitTypes.ITEMS)) Transport.items(sl, pos);
        if (be.has(ConduitTypes.WATER)) Transport.fluids(sl, pos);
    }
}
