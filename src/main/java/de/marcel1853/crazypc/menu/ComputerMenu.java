package de.marcel1853.crazypc.menu;

import de.marcel1853.crazypc.block.PartSlots;
import de.marcel1853.crazypc.core.init.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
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
import org.jspecify.annotations.Nullable;

import java.util.function.BooleanSupplier;

/** Menü zum Ein- und Ausbauen der Teile – für den Computerblock (8 Plätze) und Server-Blades (10 Plätze, 4 × RAM). */
public class ComputerMenu extends de.marcel1853.crazypc.port.PortMenu {
    public static final int DATA_COUNT = 7;
    /** Knopf „Einschub entnehmen“ (nur bei Blades). */
    public static final int BUTTON_EJECT = 0;
    /** Slot-Positionen in der GUI (x, y) beim Computer. */
    public static final int[][] SLOT_POS = {{12, 30}, {36, 30}, {54, 30}, {124, 30}, {152, 22}, {152, 40}, {78, 30}, {100, 30}};
    /** Beim Blade: RAM als 2 × 2-Feld, GPU und Soundkarte übereinander. */
    public static final int[][] BLADE_POS = {{17, 30}, {44, 21}, {62, 21}, {116, 30}, {152, 22}, {152, 40}, {89, 21}, {44, 39}, {62, 39},
            {89, 39}};

    private final ContainerData data;
    public final BlockPos pos;
    /** -1 = Computerblock, sonst Einschub im Server-Rack. */
    public final int bay;
    public final int partSlots;
    private final @Nullable Runnable eject;
    private final BooleanSupplier valid;

    public ComputerMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, buf.readBlockPos(), buf.readVarInt(), buf.readVarInt());
    }

    private ComputerMenu(int id, Inventory inv, BlockPos pos, int slots, int bay) {
        this(id, inv, new SimpleContainer(slots), new SimpleContainerData(DATA_COUNT), pos, bay, null, () -> true);
    }

    public ComputerMenu(int id, Inventory inv, Container parts, ContainerData data, BlockPos pos, int bay,
                        @Nullable Runnable eject, BooleanSupplier valid) {
        super(ModMenus.COMPUTER.get(), id);
        this.data = data;
        this.pos = pos;
        this.bay = bay;
        this.eject = eject;
        this.valid = valid;
        this.partSlots = parts.getContainerSize();
        int[][] positions = slotPositions();
        for (int i = 0; i < partSlots; i++) {
            final int slot = i;
            addSlot(new Slot(parts, i, positions[i][0], positions[i][1]) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return PartSlots.isValidPart(slot, partSlots, stack);
                }

                /** Aus dem Kreativ-Computer nimmt nur jemand im Kreativmodus Teile heraus. */
                @Override
                public boolean mayPickup(Player player) {
                    return player.getAbilities().instabuild || !(player.level().getBlockState(pos).getBlock() instanceof de.marcel1853.crazypc.block.ComputerBlock b)
                            || b.kind != de.marcel1853.crazypc.block.ComputerBlock.Kind.CREATIVE;
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        }
        addStandardInventorySlots(inv, 8, 84);
        addDataSlots(data);
    }

    public static void writeOpenData(FriendlyByteBuf buf, BlockPos pos, int slots, int bay) {
        buf.writeBlockPos(pos);
        buf.writeVarInt(slots);
        buf.writeVarInt(bay);
    }

    public boolean isBlade() {
        return bay >= 0;
    }

    public int[][] slotPositions() {
        return isBlade() ? BLADE_POS : SLOT_POS;
    }

    public double temperature() {
        return data.get(0) / 10.0;
    }

    public int energy() {
        return data.get(1) * 10;
    }

    public double energyUsage() {
        return data.get(2) / 10.0;
    }

    public double cpuUsage() {
        return data.get(3) / 10.0;
    }

    public boolean isOn() {
        return data.get(4) == 1;
    }

    public boolean heatEnabled() {
        return (data.get(5) & 1) != 0;
    }

    public boolean energyEnabled() {
        return (data.get(5) & 2) != 0;
    }

    /** Ein Wasserkühler ist eingebaut / Kühlwasser kommt an. */
    public boolean hasWaterBlock() {
        return (data.get(5) & 4) != 0;
    }

    public boolean waterFlowing() {
        return (data.get(5) & 8) != 0;
    }

    public int energyCapacity() {
        return Math.max(1, data.get(6) * 10);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == BUTTON_EJECT && eject != null) {
            player.closeContainer();
            eject.run();
            return true;
        }
        return false;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < partSlots) {
            if (!moveItemStackTo(stack, partSlots, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            boolean moved = false;
            for (int i = 0; i < partSlots && !moved; i++) {
                if (!slots.get(i).hasItem() && PartSlots.isValidPart(i, partSlots, stack)) {
                    moved = moveItemStackTo(stack, i, i + 1, false);
                }
            }
            if (!moved) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return valid.getAsBoolean() && (!(player instanceof net.minecraft.server.level.ServerPlayer sp) || de.marcel1853.crazypc.security.Security.allowed(sp, pos)) && player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(pos)) <= 64;
    }
}
