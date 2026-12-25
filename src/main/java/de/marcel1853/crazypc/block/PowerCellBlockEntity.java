package de.marcel1853.crazypc.block;

import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.tablet.TabletBattery;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;

import java.util.List;

/**
 * Powercell: Stromspeicher, der mit Nachbarzellen zu einer großen Batterie verschmilzt. Jeder Block hält seinen
 * Anteil; der erste Block der Gruppe verteilt die Ladung gleichmäßig. Die Fenster der Blöcke leuchten von unten nach
 * oben, so weit die Batterie geladen ist.
 */
public class PowerCellBlockEntity extends StorageBlockEntity {
    public static final int CAPACITY = 500_000, RATE = 10_000;

    /** Inhalt dieses Blocks; das Tempo begrenzt erst {@link #battery}. */
    public final SimpleEnergyHandler energy = new SimpleEnergyHandler(CAPACITY, CAPACITY, CAPACITY) {
        @Override
        protected void onEnergyChanged(int previous) {
            setChanged();
        }
    };

    /** Die ganze Batterie, für Leitungen und andere Mods. */
    public final StorageEnergy battery = new StorageEnergy(this, RATE);

    /** Ladeplatz für ein Tablet. */
    public final SimpleContainer charger = new SimpleContainer(1) {
        @Override
        public void setChanged() {
            super.setChanged();
            PowerCellBlockEntity.this.setChanged();
        }
    };

    public PowerCellBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.POWER_CELL.get(), pos, state);
    }

    /** Der Ladeplatz der Batterie: der Block, in dem schon ein Tablet liegt, sonst dieser. */
    public PowerCellBlockEntity chargingCell() {
        for (PowerCellBlockEntity c : members(group(), PowerCellBlockEntity.class)) if (!c.charger.isEmpty()) return c;
        return this;
    }

    @Override
    protected void everyTick() {
        ItemStack s = charger.getItem(0);
        if (s.isEmpty()) return;
        int n = Math.min(TabletBattery.CHARGE, Math.min(TabletBattery.CAPACITY - TabletBattery.get(s), energy.getAmountAsInt()));
        if (n <= 0) return;
        energy.set(energy.getAmountAsInt() - n);
        TabletBattery.set(s, TabletBattery.get(s) + n);
        charger.setChanged();
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level != null) Containers.dropContents(level, pos, charger);
    }

    @Override
    protected void settle(Group g) {
        List<PowerCellBlockEntity> cells = members(g, PowerCellBlockEntity.class);
        if (cells.isEmpty()) return;
        long total = 0;
        for (PowerCellBlockEntity c : cells) total += c.energy.getAmountAsInt();
        int each = (int) (total / cells.size());
        long rest = total - (long) each * cells.size();
        double fill = (double) total / ((long) CAPACITY * cells.size());
        int height = g.maxY() - g.minY() + 1;
        for (PowerCellBlockEntity c : cells) {
            int amount = each + (rest > 0 ? 1 : 0);
            if (rest > 0) rest--;
            if (c.energy.getAmountAsInt() != amount) c.energy.set(amount);
            // Lage von unten (0 … 1): leuchtet, wenn die Ladung bis hierher reicht
            double layer = (c.worldPosition.getY() - g.minY() + 0.5) / height;
            c.setLook(fill > 0 && layer <= fill + 0.5 / height ? 1 : 0);
        }
    }

    @Override
    protected SimpleEnergyHandler energy() {
        return energy;
    }

    @Override
    protected int amount() {
        return energy.getAmountAsInt();
    }

    @Override
    protected int capacityEach() {
        return CAPACITY;
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        energy.serialize(out.child("Energy"));
        if (!charger.isEmpty()) out.store("Tablet", ItemStack.CODEC, charger.getItem(0));
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        in.child("Energy").ifPresent(energy::deserialize);
        charger.setItem(0, in.read("Tablet", ItemStack.CODEC).orElse(ItemStack.EMPTY));
    }
}
