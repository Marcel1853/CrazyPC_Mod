package de.marcel1853.crazypc.suit;

import de.marcel1853.crazypc.station.StationBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Block der Ladestation: anders als die übrigen Stationen hängt er selbst am Stromkabel. */
public class SuitChargerBlock extends StationBlock {
    public SuitChargerBlock(Properties properties) {
        super(properties, SuitCharger::new, false);
    }

    @Override
    public boolean connectsPower(BlockState state) {
        return true;
    }
}
