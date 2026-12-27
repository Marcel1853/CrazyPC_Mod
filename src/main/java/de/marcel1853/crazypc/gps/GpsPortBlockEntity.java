package de.marcel1853.crazypc.gps;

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
import de.marcel1853.crazypc.port.ValueInput;
import de.marcel1853.crazypc.port.ValueOutput;
import de.marcel1853.crazypc.port.SimpleEnergyHandler;
import org.jspecify.annotations.Nullable;

/** Strompuffer der Station; Computer sehen durch den Anschlussblock hindurch das Steuerpult. */
public class GpsPortBlockEntity extends de.marcel1853.crazypc.port.PortBlockEntity implements PeripheralProvider, PowerUser {
    public static final int CAPACITY = 100_000, INPUT = 5_000;

    public final SimpleEnergyHandler energy = new SimpleEnergyHandler(CAPACITY, INPUT, 0) {
        @Override
        protected void onEnergyChanged(int previous) {
            setChanged();
        }
    };
    private @Nullable GpsConsoleBlockEntity console;

    public GpsPortBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GPS_PORT.get(), pos, state);
    }

    /** Das Pult meldet sich hier an (oder mit null wieder ab). */
    void link(@Nullable GpsConsoleBlockEntity c) {
        if (console == c) return;
        console = c;
        if (level instanceof ServerLevel sl) {
            WiredNetworks.invalidate();
            sl.updateNeighborsAt(worldPosition, getBlockState().getBlock());
        }
    }

    @Nullable GpsConsoleBlockEntity console() {
        return console != null && !console.isRemoved() ? console : null;
    }

    @Override
    public @Nullable Peripheral getPeripheral(Direction side) {
        return console();
    }

    @Override
    public boolean powerOn() {
        GpsConsoleBlockEntity c = console();
        return c != null && c.powerOn();
    }

    @Override
    public double powerUse() {
        GpsConsoleBlockEntity c = console();
        return c == null ? 0 : c.powerUse();
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        energy.serialize(out.child("Energy"));
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        in.child("Energy").ifPresent(energy::deserialize);
    }
}
