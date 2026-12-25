package de.marcel1853.crazypc.port;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

/** Truhe, Maschine oder Inventar als Behälter für Übertragungen. */
public class VanillaContainerWrapper implements ResourceHandler<ItemResource> {
    protected final Container box;
    private final SnapshotJournal<ItemStack[]> journal = new SnapshotJournal<>() {
        @Override
        protected ItemStack[] createSnapshot() {
            ItemStack[] all = new ItemStack[box.getContainerSize()];
            for (int i = 0; i < all.length; i++) all[i] = box.getItem(i).copy();
            return all;
        }

        @Override
        protected void revertToSnapshot(ItemStack[] all) {
            for (int i = 0; i < all.length; i++) if (!ItemStack.matches(all[i], box.getItem(i))) box.setItem(i, all[i]);
        }

        @Override
        protected void onRootCommit(ItemStack[] before) {
            box.setChanged();
        }
    };

    protected VanillaContainerWrapper(Container box) {
        this.box = box;
    }

    public static ResourceHandler<ItemResource> of(Container box) {
        return new VanillaContainerWrapper(box);
    }

    @Override
    public int size() {
        return box.getContainerSize();
    }

    @Override
    public ItemResource getResource(int index) {
        return ItemResource.of(box.getItem(index));
    }

    @Override
    public long getAmountAsLong(int index) {
        return box.getItem(index).getCount();
    }

    @Override
    public long getCapacityAsLong(int index, ItemResource r) {
        return r.isEmpty() ? box.getMaxStackSize() : Math.min(box.getMaxStackSize(), r.getMaxStackSize());
    }

    @Override
    public boolean isValid(int index, ItemResource r) {
        return box.canPlaceItem(index, r.toStack());
    }

    @Override
    public int insert(int index, ItemResource r, int amount, TransactionContext tx) {
        ItemStack s = box.getItem(index);
        int n = Math.min(amount, (int) getCapacityAsLong(index, r) - s.getCount());
        if (r.isEmpty() || n <= 0 || !s.isEmpty() && !r.matches(s) || !isValid(index, r)) return 0;
        journal.updateSnapshots(tx);
        box.setItem(index, r.toStack(s.getCount() + n));
        return n;
    }

    @Override
    public int extract(int index, ItemResource r, int amount, TransactionContext tx) {
        ItemStack s = box.getItem(index);
        int n = Math.min(amount, s.getCount());
        if (n <= 0 || !r.matches(s)) return 0;
        journal.updateSnapshots(tx);
        box.setItem(index, n == s.getCount() ? ItemStack.EMPTY : s.copyWithCount(s.getCount() - n));
        return n;
    }
}
