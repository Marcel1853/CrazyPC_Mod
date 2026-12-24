package de.marcel1853.crazypc.rail;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Halteschiene: hält Loren an und schickt sie los, wenn ein Computer es sagt. Immer eben, ON = hält an. */
public class RailStopBlock extends RailSensorBlock {
    public RailStopBlock(Properties properties) {
        super(properties);
    }

    @Override
    public boolean canMakeSlopes(BlockState state, BlockGetter level, BlockPos pos) {
        return false;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RailStop(pos, state);
    }
}
