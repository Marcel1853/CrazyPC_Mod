package de.marcel1853.crazypc.computer;

import net.minecraft.core.Direction;
import org.jspecify.annotations.Nullable;

/** Wird von Block-Entities implementiert, die als Peripherie dienen. */
public interface PeripheralProvider {
    /** @param side Seite dieses Blocks, an der der Computer sitzt */
    @Nullable Peripheral getPeripheral(Direction side);
}
