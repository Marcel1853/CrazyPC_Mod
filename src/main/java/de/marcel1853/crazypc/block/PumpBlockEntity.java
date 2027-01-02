package de.marcel1853.crazypc.block;

import de.marcel1853.crazypc.conduit.PowerUser;
import de.marcel1853.crazypc.config.CrazyConfig;
import de.marcel1853.crazypc.conduit.CoolingLoops;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.conduit.Transport;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/**
 * Pumpe mit zwei Aufgaben: Sie pumpt Flüssigkeiten aus der Welt (Wasser, Lava, …) in Tanks und Maschinen, direkt daneben oder
 * über Wasserleitungen. Und sie treibt den Kühlkreislauf an, wenn es dort etwas zu kühlen gibt; Kühlflüssigkeit kühlt stärker.
 */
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

    /** Alle {@link #INTERVAL} Ticks ein Eimer, also 2 Eimer pro Sekunde. */
    private static final int INTERVAL = 10, BUCKET = 1_000;

    /** Was gerade durch die Pumpe fließt; andere Mods dürfen es absaugen, aber nichts hineinfüllen. */
    public final FluidStacksResourceHandler content = new FluidStacksResourceHandler(1, 2 * BUCKET) {
        @Override
        public int insert(int index, FluidResource resource, int amount, TransactionContext tx) {
            return 0;
        }

        @Override
        protected void onContentsChanged(int index, FluidStack previous) {
            setChanged();
        }
    };
    private final PumpIntake intake = new PumpIntake();
    private boolean pumping;
    private Fluid source = Fluids.EMPTY;   // Flüssigkeit direkt daneben

    /** Nur fürs Aussehen: So lange dreht sie nach einer kurzen Pause weiter, sonst flackert sie. */
    private static final int HOLD = 40;
    private int hold;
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

    /** Treibt gerade einen Kühlkreislauf an. */
    public boolean cools() {
        return running && hasWater && hasConsumers;
    }

    /** Pumpt gerade Flüssigkeit aus der Welt. */
    public boolean isPumping() {
        return running && pumping;
    }

    /** Was gepumpt wird bzw. direkt daneben steht (EMPTY: nichts). */
    public Fluid fluid() {
        Fluid f = content.getResource(0).getFluid();
        return f != Fluids.EMPTY ? f : source;
    }

    /** Einen Schritt pumpen: erst weitergeben, dann nachholen – so geht mit der Pumpe höchstens ein Rest verloren. */
    private void pump(ServerLevel level) {
        int before = content.getAmountAsInt(0);
        boolean moved = before > 0 && Transport.push(level, worldPosition, content, BUCKET) > 0;
        int amount = content.getAmountAsInt(0);
        Fluid wanted = amount > 0 ? content.getResource(0).getFluid() : Fluids.EMPTY;
        source = PumpIntake.beside(level, worldPosition, wanted);
        if (source == Fluids.WATER && hasConsumers && amount == 0 && !intake.endless(level, worldPosition, source)) {
            // Der Kühlkreislauf braucht das Wasser nur neben sich: Ein einzelner Block verschwindet erst, wenn ein Tank es wirklich aufnimmt
            content.set(0, FluidResource.of(source), BUCKET);
            if (Transport.push(level, worldPosition, content, BUCKET) > 0 && intake.take(level, worldPosition, source)) moved = true;
            else if (content.getAmountAsInt(0) == BUCKET) content.set(0, FluidResource.EMPTY, 0);
        } else if (source != Fluids.EMPTY && amount < BUCKET && intake.take(level, worldPosition, source)) {
            content.set(0, FluidResource.of(source), amount + BUCKET);
            moved = true;
        }
        pumping = moved;
    }

    /** Läuft mit Kühlflüssigkeit aus einem Tank. */
    public boolean usesCoolant() {
        return cools() && coolant;
    }

    private void checkTank(BlockEntity be) {
        if (be instanceof TankBlockEntity t && t.fluid() == Fluids.WATER && t.total() >= TankBlockEntity.BUCKET) {   // auch Kühlflüssigkeit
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
        if (be.tick % INTERVAL == 0) {
            if (powered && level instanceof ServerLevel sl) be.pump(sl);
            else be.pumping = false;
        }
        boolean run = powered && (be.pumping || be.hasWater && be.hasConsumers);
        if (run && CrazyConfig.energyEnabled()) be.energy.set(be.energy.getAmountAsInt() - FE_PER_TICK);
        if (run != be.running) {
            be.running = run;
            be.setChanged();
        }
        be.hold = run ? HOLD : Math.max(0, be.hold - 1);
        boolean on = be.hold > 0;
        if (state.getValue(PumpBlock.RUNNING) != on) level.setBlock(pos, state.setValue(PumpBlock.RUNNING, on), Block.UPDATE_CLIENTS);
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
        content.serialize(out.child("Content"));
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        in.child("Energy").ifPresent(energy::deserialize);
        in.child("Content").ifPresent(content::deserialize);
    }
}
