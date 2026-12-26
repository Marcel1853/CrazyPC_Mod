package de.marcel1853.crazypc.expansion;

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

/** Fenster des Erweiterungsblocks: sieben Kartenplätze und der Computer, zu dem er gehört. */
public class ExpansionMenu extends de.marcel1853.crazypc.port.PortMenu {
    public static final int CARD_Y = 48, INV_Y = 88, NEXT = 0;
    public static final int[] CARD_X = {12, 30, 56, 82, 100, 126, 152};

    private final Container cards;
    private final ContainerData data;
    private final @Nullable ExpansionUnit unit;   // nur auf dem Server

    public ExpansionMenu(int id, Inventory inv) {
        this(id, inv, null, new SimpleContainer(ExpansionUnit.SIZE), new SimpleContainerData(3));
    }

    private ExpansionMenu(int id, Inventory inv, @Nullable ExpansionUnit unit, Container cards, ContainerData data) {
        super(ModMenus.EXPANSION.get(), id);
        this.unit = unit;
        this.cards = cards;
        this.data = data;
        for (int i = 0; i < ExpansionUnit.SIZE; i++) {
            addSlot(new Slot(cards, i, CARD_X[i], CARD_Y) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return ExpansionUnit.fits(getContainerSlot(), stack);
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        }
        addStandardInventorySlots(inv, 8, INV_Y);
        addDataSlots(data);
    }

    static void open(ServerPlayer player, ExpansionUnit u) {
        ContainerData data = new ContainerData() {
            @Override
            public int get(int i) {   // Nummern können größer sein als die 16 Bit eines Werts
                return i == 0 ? u.state() : i == 1 ? u.bound() & 0x7FFF : u.bound() >> 15 & 0x7FFF;
            }

            @Override
            public void set(int i, int value) {
            }

            @Override
            public int getCount() {
                return 3;
            }
        };
        player.openMenu(new SimpleMenuProvider((id, inv, p) -> new ExpansionMenu(id, inv, u, u.cards, data), u.getBlockState().getBlock().getName()));
    }

    public int state() {
        return data.get(0);
    }

    public int computer() {
        return data.get(1) | data.get(2) << 15;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id != NEXT || unit == null) return false;
        unit.next();
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), copy = stack.copy();
        boolean moved = false;
        if (index < ExpansionUnit.SIZE) moved = moveItemStackTo(stack, ExpansionUnit.SIZE, slots.size(), true);
        else for (int i = 0; i < ExpansionUnit.SIZE && !moved; i++) {
            if (!slots.get(i).hasItem() && ExpansionUnit.fits(i, stack)) moved = moveItemStackTo(stack, i, i + 1, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return cards.stillValid(player);
    }
}
