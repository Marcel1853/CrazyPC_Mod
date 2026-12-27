package de.marcel1853.crazypc.gps;

import de.marcel1853.crazypc.station.StationBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Steuerpult der GPS-Station. Kabel gehören an den Anschlussblock, nicht hierher. */
public class GpsConsoleBlock extends StationBlock {
    public GpsConsoleBlock(Properties p) {
        super(p, GpsConsoleBlockEntity::new, false);
    }

    @Override
    public boolean connectsNetwork(BlockState state) {
        return false;
    }

    @Override
    public boolean connectsPower(BlockState state) {
        return false;
    }
}
