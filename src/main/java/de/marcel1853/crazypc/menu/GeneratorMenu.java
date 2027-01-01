package de.marcel1853.crazypc.menu;

import de.marcel1853.crazypc.block.GeneratorBlockEntity;
import de.marcel1853.crazypc.core.init.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Fenster des Kohlegenerators: ein Brennstoffplatz, Flamme und Ladebalken. */
public class GeneratorMenu extends de.marcel1853.crazypc.port.PortMenu {
    public static final int DATA_COUNT = 5;
    public static final int FUEL_X = 44, FUEL_Y = 42;

    private final Container container;
    private final ContainerData data;
    public final BlockPos pos;

    public GeneratorMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, new SimpleContainer(1), new SimpleContainerData(DATA_COUNT), buf.readBlockPos());
    }

    public GeneratorMenu(int id, Inventory inv, Container container, ContainerData data, BlockPos pos) {
        super(ModMenus.GENERATOR.get(), id);
        this.container = container;
        this.data = data;
        this.pos = pos;
        addSlot(new Slot(container, 0, FUEL_X, FUEL_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return GeneratorBlockEntity.isFuel(stack);
            }
        });
        addStandardInventorySlots(inv, 8, 84);
        addDataSlots(data);
    }

    /** Anteil der Restbrenndauer (0–1). */
    public double flame() {
        int total = data.get(1);
        return total <= 0 ? 0 : data.get(0) / (double) total;
    }

    public boolean burning() {
        return data.get(0) > 0;
    }

    /** Erzeugt gerade Strom, kurze Pausen bei vollem Puffer zählen mit. */
    public boolean running() {
        return data.get(4) > 0;
    }

    public int energy() {
        return data.get(2) * 10;
    }

    public int capacity() {
        return Math.max(1, data.get(3) * 10);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index == 0) {
            if (!moveItemStackTo(stack, 1, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!GeneratorBlockEntity.isFuel(stack) || !moveItemStackTo(stack, 0, 1, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }
}
