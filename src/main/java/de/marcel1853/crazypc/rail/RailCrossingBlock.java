package de.marcel1853.crazypc.rail;

import de.marcel1853.crazypc.station.StationBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Orientation;
import org.jspecify.annotations.Nullable;

/** Bahnübergang: Schranke mit Warnlicht. ON = soll geschlossen sein. */
public class RailCrossingBlock extends StationBlock {
    public RailCrossingBlock(Properties properties) {
        super(properties, RailCrossing::new, false);
    }

    /** Vom Betrachter aus geht der Balken nach links, bei Blick auf die Lampen von der Straße. */
    public static Direction arm(BlockState state) {
        return state.getValue(FACING).getClockWise();
    }

    /** Der Balken bewegt sich auch auf dem Client, deshalb tickt sie auf beiden Seiten. */
    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return (l, p, s, be) -> {
            if (be instanceof RailCrossing r) r.tick();
        };
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean moved) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof RailCrossing be) be.refresh();
    }

    @Override
    protected boolean shouldRedstoneWireConnectTo(BlockState state, BlockGetter level, BlockPos pos, @Nullable Direction direction) {
        return true;
    }
}
