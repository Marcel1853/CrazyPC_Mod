package de.marcel1853.crazypc.port;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * Behälter anderer Mods. Die können nichts rückgängig machen, deshalb fragt eine Übertragung nur an („simulate“) und
 * bewegt erst beim Bestätigen wirklich etwas: zuerst alle Entnahmen, dann das Einlegen.
 */
final class Foreign {
    private Foreign() {
    }

    static EnergyHandler energy(IEnergyStorage s) {
        return s instanceof Exposed.Energy(EnergyHandler own) ? own : new Energy(s);
    }

    static ResourceHandler<ItemResource> items(IItemHandler i) {
        return i instanceof Exposed.Items(ResourceHandler<ItemResource> own) ? own : new Items(i);
    }

    static ResourceHandler<FluidResource> fluids(IFluidHandler f) {
        return f instanceof Exposed.Fluids(ResourceHandler<FluidResource> own) ? own : new Fluids(f);
    }

    /** Vorgemerkt: positiv = einlegen, negativ = entnehmen. */
    private record Plan(int slot, Object what, int amount) {
    }

    private abstract static class Planned extends SnapshotJournal<List<Plan>> {
        private List<Plan> plans = new ArrayList<>();

        @Override
        protected List<Plan> createSnapshot() {
            return new ArrayList<>(plans);
        }

        @Override
        protected void revertToSnapshot(List<Plan> old) {
            plans = old;
        }

        @Override
        protected void onRootCommit(List<Plan> old) {
            List<Plan> todo = plans;
            plans = new ArrayList<>();
            for (Plan p : todo) if (p.amount < 0) apply(p.slot, p.what, p.amount);
            for (Plan p : todo) if (p.amount > 0) apply(p.slot, p.what, p.amount);
        }

        abstract void apply(int slot, Object what, int amount);

        /** Schon Vorgemerktes an diesem Platz in dieselbe Richtung (immer positiv). */
        int pending(int slot, boolean in) {
            int n = 0;
            for (Plan p : plans) if (p.slot == slot && p.amount > 0 == in) n += Math.abs(p.amount);
            return n;
        }

        int add(int slot, Object what, int amount, boolean in, TransactionContext tx) {
            if (amount <= 0) return 0;
            updateSnapshots(tx);
            plans.add(new Plan(slot, what, in ? amount : -amount));
            return amount;
        }
    }

    private static final class Energy extends Planned implements EnergyHandler {
        private final IEnergyStorage s;

        Energy(IEnergyStorage s) {
            this.s = s;
        }

        @Override
        void apply(int slot, Object what, int amount) {
            if (amount > 0) s.receiveEnergy(amount, false);
            else s.extractEnergy(-amount, false);
        }

        @Override
        public long getAmountAsLong() {
            return s.getEnergyStored();
        }

        @Override
        public long getCapacityAsLong() {
            return s.getMaxEnergyStored();
        }

        @Override
        public int insert(int amount, TransactionContext tx) {
            int before = pending(0, true);
            return amount <= 0 ? 0 : add(0, this, s.receiveEnergy(before + amount, true) - before, true, tx);
        }

        @Override
        public int extract(int amount, TransactionContext tx) {
            int before = pending(0, false);
            return amount <= 0 ? 0 : add(0, this, s.extractEnergy(before + amount, true) - before, false, tx);
        }
    }

    private static final class Items extends Planned implements ResourceHandler<ItemResource> {
        private final IItemHandler h;

        Items(IItemHandler h) {
            this.h = h;
        }

        @Override
        void apply(int slot, Object what, int amount) {
            ItemResource r = (ItemResource) what;
            for (int left = Math.abs(amount); left > 0; ) {
                int n = Math.min(left, r.getMaxStackSize());
                if (amount < 0) {
                    n = h.extractItem(slot, n, false).getCount();
                    if (n == 0) return;
                } else {
                    ItemStack rest = h.insertItem(slot, r.toStack(n), false);
                    if (!rest.isEmpty()) ItemHandlerHelper.insertItemStacked(h, rest, false);
                }
                left -= n;
            }
        }

        @Override
        public int size() {
            return h.getSlots();
        }

        @Override
        public ItemResource getResource(int i) {
            return ItemResource.of(h.getStackInSlot(i));
        }

        @Override
        public long getAmountAsLong(int i) {
            return h.getStackInSlot(i).getCount();
        }

        @Override
        public long getCapacityAsLong(int i, ItemResource r) {
            return r.isEmpty() ? h.getSlotLimit(i) : Math.min(h.getSlotLimit(i), r.getMaxStackSize());
        }

        @Override
        public boolean isValid(int i, ItemResource r) {
            return h.isItemValid(i, r.toStack());
        }

        @Override
        public int insert(int i, ItemResource r, int amount, TransactionContext tx) {
            if (r.isEmpty() || amount <= 0) return 0;
            int before = pending(i, true), ask = before + Math.min(amount, r.getMaxStackSize());
            return add(i, r, ask - h.insertItem(i, r.toStack(ask), true).getCount() - before, true, tx);
        }

        @Override
        public int extract(int i, ItemResource r, int amount, TransactionContext tx) {
            if (r.isEmpty() || amount <= 0 || !r.matches(h.getStackInSlot(i))) return 0;
            int before = pending(i, false);
            ItemStack got = h.extractItem(i, before + amount, true);
            return r.matches(got) ? add(i, r, got.getCount() - before, false, tx) : 0;
        }
    }

    private static final class Fluids extends Planned implements ResourceHandler<FluidResource> {
        private final IFluidHandler h;

        Fluids(IFluidHandler h) {
            this.h = h;
        }

        @Override
        void apply(int slot, Object what, int amount) {
            FluidStack s = ((FluidResource) what).toStack(Math.abs(amount));
            if (amount > 0) h.fill(s, FluidAction.EXECUTE);
            else h.drain(s, FluidAction.EXECUTE);
        }

        @Override
        public int size() {
            return h.getTanks();
        }

        @Override
        public FluidResource getResource(int i) {
            return FluidResource.of(h.getFluidInTank(i));
        }

        @Override
        public long getAmountAsLong(int i) {
            return h.getFluidInTank(i).getAmount();
        }

        @Override
        public long getCapacityAsLong(int i, FluidResource r) {
            return h.getTankCapacity(i);
        }

        @Override
        public boolean isValid(int i, FluidResource r) {
            return h.isFluidValid(i, r.toStack(1));
        }

        // IFluidHandler kennt beim Füllen und Leeren keine Platznummern: alles läuft über Platz 0
        @Override
        public int insert(int i, FluidResource r, int amount, TransactionContext tx) {
            return i == 0 ? insert(r, amount, tx) : 0;
        }

        @Override
        public int extract(int i, FluidResource r, int amount, TransactionContext tx) {
            return r.equals(getResource(i)) ? extract(r, (int) Math.min(amount, getAmountAsLong(i)), tx) : 0;
        }

        @Override
        public int insert(FluidResource r, int amount, TransactionContext tx) {
            if (r.isEmpty() || amount <= 0) return 0;
            int before = pending(0, true);
            return add(0, r, h.fill(r.toStack(before + amount), FluidAction.SIMULATE) - before, true, tx);
        }

        @Override
        public int extract(FluidResource r, int amount, TransactionContext tx) {
            if (r.isEmpty() || amount <= 0) return 0;
            int before = pending(0, false);
            return add(0, r, h.drain(r.toStack(before + amount), FluidAction.SIMULATE).getAmount() - before, false, tx);
        }
    }
}
