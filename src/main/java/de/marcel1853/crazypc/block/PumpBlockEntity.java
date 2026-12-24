package de.marcel1853.crazypc.block;

import de.marcel1853.crazypc.conduit.PowerUser;
import de.marcel1853.crazypc.config.CrazyConfig;
import de.marcel1853.crazypc.conduit.CoolingLoops;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;

/** Pumpe: läuft, wenn Wasser daneben ist, Strom da ist und im Kreislauf etwas zu kühlen ist. Tank mit Kühlflüssigkeit: kühlt stärker. */
public class PumpBlockEntity extends BlockEntity implements PowerUser {
    public static final int ENERGY_CAPACITY = 20_000;
    /** Stromverbrauch im Betrieb (FE/Tick). */
    public static final int FE_PER_TICK = 8;

    public final SimpleEnergyHandler energy = new SimpleEnergyHandler(ENERGY_CAPACITY, 1_000, 0) {
        @Override
        protected void onEnergyChanged(int previousAmount) {
            setChanged();
        }
    };

    private boolean running, hasWater, hasConsumers, coolant;
    private int tick;

    public PumpBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PUMP.get(), pos, state);
    }

    public boolean isRunning() {
        return running;
    }

    @Override
    public boolean powerOn() {
        return running;
    }

    @Override
    public double powerUse() {
        return FE_PER_TICK;
    }

    /** Läuft mit Kühlflüssigkeit aus einem Tank. */
    public boolean usesCoolant() {
        return running && coolant;
    }

    private void checkTank(BlockEntity be) {
        if (be instanceof TankBlockEntity t && t.total() >= TankBlockEntity.BUCKET) {
            hasWater = true;
            if (t.coolant()) coolant = true;
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, PumpBlockEntity be) {
        if (be.tick++ % 20 == 0) {
            be.hasWater = be.coolant = false;
            for (Direction d : Direction.values()) {
                if (level.getFluidState(pos.relative(d)).is(FluidTags.WATER)) be.hasWater = true;
                be.checkTank(level.getBlockEntity(pos.relative(d)));
            }
            // oder aus einem Tank, der über Wasserleitungen am Kreislauf hängt (Kühlflüssigkeit hat Vorrang)
            if (!be.coolant) {
                for (BlockPos p : de.marcel1853.crazypc.conduit.WiredNetworks.reachable(level, pos, true)) {
                    be.checkTank(level.getBlockEntity(p));
                    if (be.coolant) break;
                }
            }
            be.hasConsumers = CoolingLoops.hasConsumers(level, pos);
        }
        boolean powered = !CrazyConfig.energyEnabled() || be.energy.getAmountAsInt() >= FE_PER_TICK;
        boolean run = be.hasWater && be.hasConsumers && powered;
        if (run && CrazyConfig.energyEnabled()) be.energy.set(be.energy.getAmountAsInt() - FE_PER_TICK);
        if (run != be.running) {
            be.running = run;
            be.setChanged();
        }
        if (state.getValue(PumpBlock.RUNNING) != run) level.setBlock(pos, state.setValue(PumpBlock.RUNNING, run), Block.UPDATE_CLIENTS);
    }

    /** Fürs Fenster: Wasser da?, etwas zu kühlen?, Kühlflüssigkeit statt Wasser? */
    public boolean hasWater() {
        return hasWater;
    }

    public boolean hasConsumers() {
        return hasConsumers;
    }

    public boolean hasCoolant() {
        return coolant;
    }

    /** Kurzer Zustandstext (für die Tests). */
    public Component describe() {
        if (!hasWater) return Component.translatable("message.crazypc.pump_no_water");
        if (CrazyConfig.energyEnabled() && energy.getAmountAsInt() < FE_PER_TICK) return Component.translatable("message.crazypc.pump_no_power");
        if (level == null) return Component.empty();
        CoolingLoops.Status s = CoolingLoops.status(level, worldPosition, 0);
        if (!hasConsumers) return Component.translatable("message.crazypc.pump_idle", s.radiators());
        return Component.translatable(s.coolant() ? "message.crazypc.pump_running_coolant" : "message.crazypc.pump_running", s.radiators(), s.waterBlocks(),
                String.format(java.util.Locale.ROOT, "%.1f", s.capacity()));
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
