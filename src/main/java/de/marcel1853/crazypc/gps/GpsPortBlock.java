package de.marcel1853.crazypc.gps;

import de.marcel1853.crazypc.conduit.ConduitTarget;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Anschlussblock im Fundament: Strom und Daten für die ganze Station, von jeder Seite, auch von oben und unten. */
public class GpsPortBlock extends de.marcel1853.crazypc.port.PortEntityBlock implements ConduitTarget {
    public GpsPortBlock(Properties p) {
        super(p);
    }

    @Override
    public boolean connectsPower(BlockState state) {
        return true;
    }

    @Override
    public boolean connectsNetwork(BlockState state) {
        return true;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GpsPortBlockEntity(pos, state);
    }
}
