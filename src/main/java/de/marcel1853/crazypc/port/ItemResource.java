package de.marcel1853.crazypc.port;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/** Ein Item mit seinen Eigenschaften, ohne Anzahl. */
public final class ItemResource {
    public static final ItemResource EMPTY = new ItemResource(ItemStack.EMPTY);
    private final ItemStack one;

    private ItemResource(ItemStack one) {
        this.one = one;
    }

    public static ItemResource of(ItemStack s) {
        return s.isEmpty() ? EMPTY : new ItemResource(s.copyWithCount(1));
    }

    public static ItemResource of(ItemLike i) {
        return of(new ItemStack(i));
    }

    public Item getItem() {
        return one.getItem();
    }

    public boolean isEmpty() {
        return one.isEmpty();
    }

    public boolean is(ItemLike i) {
        return one.is(i.asItem());
    }

    public boolean matches(ItemStack s) {
        return ItemStack.isSameItemSameComponents(one, s);
    }

    public ItemStack toStack(int n) {
        return isEmpty() ? ItemStack.EMPTY : one.copyWithCount(n);
    }

    public ItemStack toStack() {
        return toStack(1);
    }

    public int getMaxStackSize() {
        return one.getMaxStackSize();
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof ItemResource r && matches(r.one);
    }

    @Override
    public int hashCode() {
        return ItemStack.hashItemAndComponents(one);
    }

    @Override
    public String toString() {
        return one.getItem().toString();
    }
}
