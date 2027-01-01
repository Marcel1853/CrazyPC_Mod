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

/** Fenster der Maschinen: eine Reihe quer oder bis zu fünf nebeneinander, dazu drei Upgrade-Plätze im ausklappbaren Feld. */
public class MachineMenu extends de.marcel1853.crazypc.port.PortMenu {
    public static final int LANES = 5, DATA_COUNT = LANES + 4, SPLIT = 0;
    public static final int OUT_X = 134, OUT_Y = 35, LANE_W = 20, LANE_IN = 21, LANE_OUT = 56;
    public static final int UPGRADE_X = 185, UPGRADE_Y = 34, UPGRADE_H = 22;

    private final Container container;
    private final ContainerData data;
    private final Level level;
    public final MachineKind kind;
    /** Client: Ist das Feld mit den Upgrades aufgeklappt? */
    public boolean open = true;
    private int arranged = 1;

    public MachineMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, buf.readEnum(MachineKind.class));
    }

    private MachineMenu(int id, Inventory inv, MachineKind kind) {
        this(id, inv, new SimpleContainer(kind.size()), new SimpleContainerData(DATA_COUNT), kind);
    }

    public MachineMenu(int id, Inventory inv, Container container, ContainerData data, MachineKind kind) {
        super(ModMenus.MACHINE.get(), id);
        this.container = container;
        this.data = data;
        this.kind = kind;
        this.level = inv.player.level();
        for (int i = 0; i < kind.slots(kind.maxLanes()); i++) addSlot(laneSlot(i, 1));
        for (MachineUpgrade u : kind.upgrades) {
            addSlot(new Slot(container, kind.upgradeSlot(u), UPGRADE_X, UPGRADE_Y + kind.upgrades.indexOf(u) * UPGRADE_H) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return u.is(stack);
                }

                @Override
                public int getMaxStackSize() {
                    return u.max(kind);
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

    /** Platz einer Reihe; die Lage hängt davon ab, wie viele Reihen es gerade gibt. */
    private Slot laneSlot(int i, int lanes) {
        boolean out = kind.hasLanes() ? i % 2 == 1 : i == kind.inputs;
        int lane = kind.hasLanes() ? i / 2 : 0;
        int x = lanes > 1 ? laneX(lane, lanes) : out ? OUT_X : inputX(kind, i);
        int y = lanes > 1 ? out ? LANE_OUT : LANE_IN : out ? OUT_Y : inputY(kind, i);
        return new Slot(container, i, x, y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return !out && isActive() && MachineRecipes.accepts(level, kind, stack);
            }

            @Override
            public boolean isActive() {
                return lane < lanes();
            }
        };
    }

    /** Client: Plätze neu anordnen, wenn ein Fabrik-Upgrade dazukam oder fehlt. */
    public void arrange() {
        int n = lanes();
        if (n == arranged) return;
        arranged = n;
        for (int i = 0; i < kind.slots(kind.maxLanes()); i++) {
            Slot s = laneSlot(i, n);
            s.index = i;
            slots.set(i, s);
        }
    }

    public static int laneX(int lane, int lanes) {
        return 77 - lanes * LANE_W / 2 + lane * LANE_W + 1;
    }

    public static int inputX(MachineKind kind, int i) {
        return kind.hasLanes() ? 62 : 36 + i % 3 * 18;
    }

    public static int inputY(MachineKind kind, int i) {
        return kind.hasLanes() ? OUT_Y : 26 + i / 3 * 18;
    }

    public int count(MachineUpgrade u) {
        return !kind.upgrades.contains(u) ? 0 : Math.min(u.max(kind), container.getItem(kind.upgradeSlot(u)).getCount());
    }

    public int lanes() {
        return 1 + count(MachineUpgrade.FACTORY);
    }

    /** Fortschritt einer Reihe 0–1. */
    public double progress(int lane) {
        return Math.max(0, data.get(lane)) / 1000.0;
    }

    public boolean works(int lane) {
        return data.get(lane) >= 0;
    }

    public boolean blocked(int lane) {
        return data.get(lane) == -2;
    }

    public int energy() {
        return data.get(LANES) * 10;
    }

    public int usage() {
        return data.get(LANES + 1);
    }

    public boolean starved() {
        return data.get(LANES + 2) == 1;
    }

    public boolean split() {
        return data.get(LANES + 3) == 1;
    }

    boolean belongsTo(MachineBlockEntity be) {
        return container == be;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id != SPLIT || !kind.hasLanes()) return false;
        if (container instanceof MachineBlockEntity be) be.toggleSplit();
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), copy = stack.copy();
        int own = kind.size();
        if (index < own) {
            if (!moveItemStackTo(stack, own, slots.size(), true)) return ItemStack.EMPTY;
        } else if (MachineUpgrade.of(stack) != null ? !moveItemStackTo(stack, own - kind.upgrades.size(), own, false) : !insert(stack)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    private boolean insert(ItemStack stack) {
        if (!kind.hasLanes()) return moveItemStackTo(stack, 0, kind.inputs, false);
        boolean moved = false;
        for (int i = 0; i < lanes() && !stack.isEmpty(); i++) moved |= moveItemStackTo(stack, i * 2, i * 2 + 1, false);
        return moved;
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }
}
