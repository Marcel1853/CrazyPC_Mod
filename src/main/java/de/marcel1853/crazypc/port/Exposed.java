package de.marcel1853.crazypc.port;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;

/** Eigene Behälter in der Form, die andere Mods unter 1.21.1 erwarten. */
public final class Exposed {
    private Exposed() {
    }

    static IEnergyStorage energy(EnergyHandler h) {
        return new Energy(h);
    }

    static IItemHandler items(ResourceHandler<ItemResource> h) {
        return new Items(h);
    }

    public static IFluidHandler fluids(ResourceHandler<FluidResource> h) {
        return new Fluids(h);
    }

    private interface Move {
        int run(Transaction tx);
    }

    private static int move(boolean simulate, Move m) {
        try (Transaction tx = Transaction.openHere()) {
            int n = m.run(tx);
            if (!simulate) tx.commit();
            return n;
        }
    }

    record Energy(EnergyHandler h) implements IEnergyStorage {
        @Override
        public int receiveEnergy(int max, boolean simulate) {
            return max <= 0 ? 0 : move(simulate, tx -> h.insert(max, tx));
        }

        @Override
        public int extractEnergy(int max, boolean simulate) {
            return max <= 0 ? 0 : move(simulate, tx -> h.extract(max, tx));
        }

        @Override
        public int getEnergyStored() {
            return h.getAmountAsInt();
        }

        @Override
        public int getMaxEnergyStored() {
            return h.getCapacityAsInt();
        }

        @Override
        public boolean canExtract() {
            return !(h instanceof SimpleEnergyHandler s) || s.maxExtract > 0;
        }

        @Override
        public boolean canReceive() {
            return !(h instanceof SimpleEnergyHandler s) || s.maxInsert > 0;
        }
    }

    record Items(ResourceHandler<ItemResource> h) implements IItemHandler {
        @Override
        public int getSlots() {
            return h.size();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return h.getResource(slot).toStack(h.getAmountAsInt(slot));
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (stack.isEmpty()) return ItemStack.EMPTY;
            int n = move(simulate, tx -> h.insert(slot, ItemResource.of(stack), stack.getCount(), tx));
            return n == 0 ? stack : stack.copyWithCount(stack.getCount() - n);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            ItemResource r = h.getResource(slot);
            if (r.isEmpty() || amount <= 0) return ItemStack.EMPTY;
            return r.toStack(move(simulate, tx -> h.extract(slot, r, Math.min(amount, r.getMaxStackSize()), tx)));
        }

        @Override
        public int getSlotLimit(int slot) {
            return h.getCapacityAsInt(slot, ItemResource.EMPTY);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return h.isValid(slot, ItemResource.of(stack));
        }
    }

    record Fluids(ResourceHandler<FluidResource> h) implements IFluidHandler {
        @Override
        public int getTanks() {
            return h.size();
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return h.getResource(tank).toStack(h.getAmountAsInt(tank));
        }

        @Override
        public int getTankCapacity(int tank) {
            return h.getCapacityAsInt(tank, h.getResource(tank));
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return h.isValid(tank, FluidResource.of(stack));
        }

        @Override
        public int fill(FluidStack what, FluidAction action) {
            return what.isEmpty() ? 0 : move(action.simulate(), tx -> h.insert(FluidResource.of(what), what.getAmount(), tx));
        }

        @Override
        public FluidStack drain(FluidStack what, FluidAction action) {
            if (what.isEmpty()) return FluidStack.EMPTY;
            return what.copyWithAmount(move(action.simulate(), tx -> h.extract(FluidResource.of(what), what.getAmount(), tx)));
        }

        @Override
        public FluidStack drain(int max, FluidAction action) {
            for (int i = 0; i < h.size(); i++) {
                if (max <= 0 || h.getAmountAsLong(i) <= 0) continue;
                FluidStack out = drain(h.getResource(i).toStack(max), action);
                if (!out.isEmpty()) return out;
            }
            return FluidStack.EMPTY;
        }
    }
}
