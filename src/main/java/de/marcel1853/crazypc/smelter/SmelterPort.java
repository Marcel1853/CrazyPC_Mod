package de.marcel1853.crazypc.smelter;

import de.marcel1853.crazypc.computer.Peripheral;
import de.marcel1853.crazypc.computer.PeripheralProvider;
import de.marcel1853.crazypc.conduit.PowerUser;
import de.marcel1853.crazypc.conduit.WiredNetworks;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** Ofen-Anschluss: reicht Strom, Gegenstände, Redstone und Daten an den Ofenkern weiter. */
public class SmelterPort extends de.marcel1853.crazypc.port.PortBlockEntity implements PeripheralProvider, PowerUser {
    private @Nullable SmelterBlockEntity core;

    public SmelterPort(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SMELTER_PORT.get(), pos, state);
    }

    /** Der Kern meldet sich hier an (oder mit null wieder ab); Leitungen sehen dann gleich nach. */
    void link(@Nullable SmelterBlockEntity c) {
        if (core == c) return;
        core = c;
        if (level instanceof ServerLevel sl) {
            sl.invalidateCapabilities(worldPosition);
            WiredNetworks.invalidate();
            sl.updateNeighborsAt(worldPosition, getBlockState().getBlock());
        }
    }

    /** Abmelden, falls der Anschluss nicht längst zu einem anderen Ofen gehört. */
    void release(SmelterBlockEntity c) {
        if (core == c) link(null);
    }

    public @Nullable SmelterBlockEntity core() {
        return core != null && !core.isRemoved() && core.formed() && getBlockState().getValue(SmelterBlock.CELL) != 0 ? core : null;
    }

    @Override
    public @Nullable Peripheral getPeripheral(Direction side) {
        SmelterBlockEntity c = core();
        return c == null ? null : c.peripheral;
    }

    @Override
    public boolean powerOn() {
        SmelterBlockEntity c = core();
        return c != null && c.using() > 0;
    }

    @Override
    public double powerUse() {
        SmelterBlockEntity c = core();
        return c == null ? 0 : c.using();
    }
}
