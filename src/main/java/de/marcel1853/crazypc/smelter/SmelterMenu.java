package de.marcel1853.crazypc.smelter;

import de.marcel1853.crazypc.block.Fuel;
import de.marcel1853.crazypc.core.init.ModMenus;
import de.marcel1853.crazypc.machine.MachineMenu;
import de.marcel1853.crazypc.machine.MachineUpgrade;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Fenster des Schmelzofens: Reihen nebeneinander, links Strom oder Brennstoff und die Hitze, rechts die Knöpfe. */
public class SmelterMenu extends de.marcel1853.crazypc.port.PortMenu {
    /** Werte hinter dem Fortschritt der Reihen. */
    static final int ENERGY = 0, USING = 1, HEAT = 2, BURN = 3, STATUS = 4, MODE = 5, SWITCHES = 6;
    public static final int DATA_COUNT = SmelterTier.MAX_ROWS + 7;
    /** Knöpfe. */
    public static final int SPLIT = 0, POWER = 1, REDSTONE = 2;
    public static final int ROW_W = 19, ROW_IN = 21, ROW_OUT = 56, FUEL_X = 9, FUEL_Y = 56;

    private final Container container;
    private final ContainerData data;
    public final SmelterTier tier;
    /** Client: Ist das Feld mit den Upgrades aufgeklappt? */
    public boolean open = true;

    public SmelterMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, buf.readEnum(SmelterTier.class));
    }

    private SmelterMenu(int id, Inventory inv, SmelterTier tier) {
        this(id, inv, new SimpleContainer(tier.size()), new SimpleContainerData(DATA_COUNT), tier);
    }

    public SmelterMenu(int id, Inventory inv, Container container, ContainerData data, SmelterTier tier) {
        super(ModMenus.SMELTER.get(), id);
        this.container = container;
        this.data = data;
        this.tier = tier;
        for (int i = 0; i < tier.rows; i++) {
            addSlot(new Slot(container, i * 2, rowX(tier, i), ROW_IN) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return SmelterRecipes.accepts(inv.player.level(), tier, stack);
                }
            });
            addSlot(new Slot(container, i * 2 + 1, rowX(tier, i), ROW_OUT) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }

                @Override
                public void onTake(Player player, ItemStack stack) {
                    if (container instanceof SmelterBlockEntity be && player.level() instanceof ServerLevel sl) be.payExperience(sl, player.getX(), player.getY(), player.getZ());
                    super.onTake(player, stack);
                }
            });
        }
        if (tier.burns()) addSlot(new Slot(container, tier.fuelSlot(), FUEL_X, FUEL_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return Fuel.is(stack);
            }
        });
        for (MachineUpgrade u : tier.upgrades) {
            addSlot(new Slot(container, tier.upgradeSlot(u), MachineMenu.UPGRADE_X, MachineMenu.UPGRADE_Y + tier.upgrades.indexOf(u) * MachineMenu.UPGRADE_H) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return u.is(stack);
                }

                @Override
                public int getMaxStackSize() {
                    return MachineUpgrade.MAX;
                }

                @Override
                public boolean isActive() {
                    return open;
                }
            });
        }
        addStandardInventorySlots(inv, 8, 84);
        addDataSlots(data);
    }

    public static int rowX(SmelterTier tier, int row) {
        return 90 - tier.rows * ROW_W / 2 + row * ROW_W + 1;
    }

    private int value(int i) {
        return data.get(SmelterTier.MAX_ROWS + i);
    }

    public int count(MachineUpgrade u) {
        return tier.upgrades.contains(u) ? Math.min(MachineUpgrade.MAX, container.getItem(tier.upgradeSlot(u)).getCount()) : 0;
    }

    /** Fortschritt einer Reihe 0–1. */
    public double progress(int row) {
        return Math.max(0, data.get(row)) / 1000.0;
    }

    public boolean blocked(int row) {
        return data.get(row) == -2;
    }

    public int energy() {
        return value(ENERGY) * 10;
    }

    public int usage() {
        return value(USING);
    }

    public double heat() {
        return value(HEAT) / 1000.0;
    }

    /** Rest des brennenden Stücks 0–1. */
    public double burning() {
        return value(BURN) / 1000.0;
    }

    public SmelterStatus status() {
        return SmelterStatus.values()[Math.clamp(value(STATUS), 0, SmelterStatus.values().length - 1)];
    }

    public RedstoneMode mode() {
        return RedstoneMode.values()[Math.clamp(value(MODE), 0, RedstoneMode.values().length - 1)];
    }

    public boolean split() {
        return (value(SWITCHES) & 1) != 0;
    }

    public boolean enabled() {
        return (value(SWITCHES) & 2) != 0;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id < SPLIT || id > REDSTONE) return false;
        if (container instanceof SmelterBlockEntity be) be.press(id);
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), copy = stack.copy();
        int own = tier.size();
        if (index < own ? !moveItemStackTo(stack, own, slots.size(), true) : !insert(stack)) return ItemStack.EMPTY;
        if (index < tier.rows * 2 && index % 2 == 1) slot.onTake(player, copy);
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    /** Erst in die Reihen, sonst zum Brennstoff. */
    private boolean insert(ItemStack stack) {
        if (MachineUpgrade.of(stack) != null) return moveItemStackTo(stack, tier.firstUpgrade(), tier.size(), false);
        boolean moved = false;
        for (int i = 0; i < tier.rows && !stack.isEmpty(); i++) moved |= moveItemStackTo(stack, i * 2, i * 2 + 1, false);
        if (!stack.isEmpty() && !moved && tier.burns()) moved = moveItemStackTo(stack, tier.fuelSlot(), tier.fuelSlot() + 1, false);
        return moved;
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }
}
