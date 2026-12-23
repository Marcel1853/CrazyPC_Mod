package de.marcel1853.crazypc.block;

import de.marcel1853.crazypc.core.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

public class CreativeEnergyBlock extends BaseEntityBlock implements de.marcel1853.crazypc.conduit.ConduitTarget {
    @Override
    public boolean connectsNetwork(BlockState state) {
        return false;
    }

    @Override
    public boolean connectsPower(BlockState state) {
        return true;
    }

    public CreativeEnergyBlock(Properties properties) {
        super(properties);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CreativeEnergyBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModBlockEntities.CREATIVE_ENERGY.get(), CreativeEnergyBlockEntity::serverTick);
    }
}
