package de.marcel1853.crazypc.port;

import net.minecraft.core.NonNullList;
import net.neoforged.neoforge.fluids.FluidStack;

/** Tanks mit je einer Flüssigkeit. */
public class FluidStacksResourceHandler implements ResourceHandler<FluidResource> {
    protected NonNullList<FluidStack> stacks;
    protected int capacity;
    private final SnapshotJournal<NonNullList<FluidStack>> journal = new SnapshotJournal<>() {
        @Override
        protected NonNullList<FluidStack> createSnapshot() {
            NonNullList<FluidStack> l = NonNullList.withSize(stacks.size(), FluidStack.EMPTY);
            for (int i = 0; i < l.size(); i++) l.set(i, stacks.get(i).copy());
            return l;
        }

        @Override
        protected void revertToSnapshot(NonNullList<FluidStack> l) {
            stacks = l;
        }

        @Override
        protected void onRootCommit(NonNullList<FluidStack> before) {
            for (int i = 0; i < stacks.size(); i++) if (!FluidStack.matches(before.get(i), stacks.get(i))) onContentsChanged(i, before.get(i));
        }
    };

    public FluidStacksResourceHandler(int size, int capacity) {
        stacks = NonNullList.withSize(size, FluidStack.EMPTY);
        this.capacity = capacity;
    }

    public void serialize(ValueOutput out) {
        out.store("stacks", FluidStack.OPTIONAL_CODEC.listOf(), stacks);
    }

    public void deserialize(ValueInput in) {
        in.read("stacks", FluidStack.OPTIONAL_CODEC.listOf()).ifPresent(l -> {
            for (int i = 0; i < Math.min(l.size(), stacks.size()); i++) stacks.set(i, l.get(i));
        });
    }

    protected void onContentsChanged(int index, FluidStack previous) {
    }

    public void set(int index, FluidResource resource, int amount) {
        FluidStack before = stacks.get(index);
        stacks.set(index, amount <= 0 ? FluidStack.EMPTY : resource.toStack(amount));
        onContentsChanged(index, before);
    }

    @Override
    public int size() {
        return stacks.size();
    }

    @Override
    public FluidResource getResource(int index) {
        return FluidResource.of(stacks.get(index));
    }

    @Override
    public long getAmountAsLong(int index) {
        return stacks.get(index).getAmount();
    }

    @Override
    public long getCapacityAsLong(int index, FluidResource resource) {
        return capacity;
    }

    @Override
    public boolean isValid(int index, FluidResource resource) {
        return true;
    }

    @Override
    public int insert(int index, FluidResource resource, int amount, TransactionContext tx) {
        FluidStack s = stacks.get(index);
        int n = Math.min(amount, capacity - s.getAmount());
        if (resource.isEmpty() || n <= 0 || !isValid(index, resource) || !s.isEmpty() && !resource.matches(s)) return 0;
        journal.updateSnapshots(tx);
        stacks.set(index, resource.toStack(s.getAmount() + n));
        return n;
    }

    @Override
    public int extract(int index, FluidResource resource, int amount, TransactionContext tx) {
        FluidStack s = stacks.get(index);
        int n = Math.min(amount, s.getAmount());
        if (n <= 0 || !resource.matches(s)) return 0;
        journal.updateSnapshots(tx);
        stacks.set(index, n == s.getAmount() ? FluidStack.EMPTY : resource.toStack(s.getAmount() - n));
        return n;
    }
}
