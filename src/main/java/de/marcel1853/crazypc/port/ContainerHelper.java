package de.marcel1853.crazypc.port;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;

public final class ContainerHelper {
    private ContainerHelper() {
    }

    public static void saveAllItems(ValueOutput out, NonNullList<ItemStack> items) {
        net.minecraft.world.ContainerHelper.saveAllItems(out.tag(), items, out.lookup());
    }

    public static void loadAllItems(ValueInput in, NonNullList<ItemStack> items) {
        net.minecraft.world.ContainerHelper.loadAllItems(in.tag(), items, in.lookup());
    }

    public static ItemStack removeItem(java.util.List<ItemStack> items, int slot, int amount) {
        return net.minecraft.world.ContainerHelper.removeItem(items, slot, amount);
    }

    public static ItemStack takeItem(java.util.List<ItemStack> items, int slot) {
        return net.minecraft.world.ContainerHelper.takeItem(items, slot);
    }
}
