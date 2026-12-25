package de.marcel1853.crazypc.machine;

import de.marcel1853.crazypc.core.init.ModMenus;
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
import net.minecraft.world.level.Level;

/** Fenster der Maschinen: ein oder sechs Eingangsplätze, ein Ausgang, Fortschritt und Strom. */
public class MachineMenu extends de.marcel1853.crazypc.port.PortMenu {
    public static final int DATA_COUNT = 3;
    public static final int OUT_X = 134, OUT_Y = 35;

    private final Container container;
    private final ContainerData data;
    private final Level level;
    public final MachineKind kind;

    public MachineMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, buf.readEnum(MachineKind.class));
    }

    private MachineMenu(int id, Inventory inv, MachineKind kind) {
        this(id, inv, new SimpleContainer(kind.inputs + 1), new SimpleContainerData(DATA_COUNT), kind);
    }

    public MachineMenu(int id, Inventory inv, Container container, ContainerData data, MachineKind kind) {
        super(ModMenus.MACHINE.get(), id);
        this.container = container;
        this.data = data;
        this.kind = kind;
        this.level = inv.player.level();
        for (int i = 0; i < kind.inputs; i++) {
            addSlot(new Slot(container, i, inputX(kind, i), inputY(kind, i)) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return MachineRecipes.accepts(level, kind, stack);
                }
            });
        }
        addSlot(new Slot(container, kind.inputs, OUT_X, OUT_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
        addStandardInventorySlots(inv, 8, 84);
        addDataSlots(data);
    }

    public static int inputX(MachineKind kind, int i) {
        return kind.inputs == 1 ? 62 : 36 + i % 3 * 18;
    }

    public static int inputY(MachineKind kind, int i) {
        return kind.inputs == 1 ? OUT_Y : 26 + i / 3 * 18;
    }

    /** Fortschritt 0–1. */
    public double progress() {
        int total = data.get(1);
        return total <= 0 ? 0 : Math.min(1, data.get(0) / (double) total);
    }

    public boolean hasRecipe() {
        return data.get(1) > 0;
    }

    public int energy() {
        return data.get(2) * 10;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), copy = stack.copy();
        int own = kind.inputs + 1;
        if (index < own) {
            if (!moveItemStackTo(stack, own, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, kind.inputs, false)) {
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
