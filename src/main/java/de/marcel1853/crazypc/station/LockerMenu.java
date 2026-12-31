package de.marcel1853.crazypc.station;

import de.marcel1853.crazypc.core.init.ModMenus;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Fenster des Spieler-Lagers: die Ablage und der Schalter, mit dem der Besitzer sein Inventar freigibt. */
public class LockerMenu extends de.marcel1853.crazypc.port.PortMenu {
    public static final int BOX_Y = 48, INV_Y = 116, TOGGLE = 0;

    private final Container box;
    private final ContainerData data;
    private final @Nullable PlayerLocker locker;   // nur auf dem Server

    public LockerMenu(int id, Inventory inv) {
        this(id, inv, null, new SimpleContainer(PlayerLocker.SIZE), new SimpleContainerData(1));
    }

    private LockerMenu(int id, Inventory inv, @Nullable PlayerLocker locker, Container box, ContainerData data) {
        super(ModMenus.LOCKER.get(), id);
        this.locker = locker;
        this.box = box;
        this.data = data;
        for (int i = 0; i < PlayerLocker.SIZE; i++) addSlot(new Slot(box, i, 8 + i % 9 * 18, BOX_Y + i / 9 * 18));
        addStandardInventorySlots(inv, 8, INV_Y);
        addDataSlots(data);
    }

    public static void open(ServerPlayer player, PlayerLocker l) {
        boolean mine = l.owner().is(player.getUUID());
        ContainerData data = new ContainerData() {
            @Override
            public int get(int i) {
                return (l.released() ? 1 : 0) | (mine ? 2 : 0) | (l.reachable() != null ? 4 : 0);
            }

            @Override
            public void set(int i, int value) {
            }

            @Override
            public int getCount() {
                return 1;
            }
        };
        player.openMenu(new SimpleMenuProvider((id, inv, p) -> new LockerMenu(id, inv, l, l.box, data), l.getBlockState().getBlock().getName()));
    }

    public boolean released() {
        return (data.get(0) & 1) != 0;
    }

    public boolean mine() {
        return (data.get(0) & 2) != 0;
    }

    public boolean reachable() {
        return (data.get(0) & 4) != 0;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        return id == TOGGLE && locker != null && locker.toggle(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), copy = stack.copy();
        boolean moved = index < PlayerLocker.SIZE ? moveItemStackTo(stack, PlayerLocker.SIZE, slots.size(), true) : moveItemStackTo(stack, 0, PlayerLocker.SIZE, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return box.stillValid(player);
    }
}
