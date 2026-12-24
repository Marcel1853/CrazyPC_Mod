package de.marcel1853.crazypc.enet;

import de.marcel1853.crazypc.core.init.ModMenus;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Fenster des Ender-Senders: Zustand, Strom, Weiterleiten an/aus und der Treibstoff je Zieldimension. Treibstoff im
 * Einfüllplatz wandert sofort in den Sender. Passwort und Protokolle stellt weiter ein Computer ein.
 */
public class EnderMenu extends AbstractContainerMenu {
    public static final int RELAY = 0, TAKE = 1;
    public static final int FUEL_X = 152, FUEL_Y = 104, INV_Y = 170;
    /** Zieldimensionen im Fenster; die letzte steht für die Oberwelt und alle übrigen. */
    public static final List<ResourceKey<Level>> DIMS = List.of(Level.NETHER, Level.END, Level.OVERWORLD);
    private static final int DATA = 14, ITEM = 8, LEFT = 11;

    private final ContainerData data;
    private final @Nullable RadioBlockEntity radio;   // nur auf dem Server
    private final SimpleContainer input = new SimpleContainer(1);

    public EnderMenu(int id, Inventory inv) {
        this(id, inv, null);
    }

    public EnderMenu(int id, Inventory inv, @Nullable RadioBlockEntity radio) {
        super(ModMenus.ENDER.get(), id);
        this.radio = radio;
        data = radio == null ? new SimpleContainerData(DATA) : new ContainerData() {
            @Override
            public int get(int i) {
                return value(radio, i);
            }

            @Override
            public void set(int i, int value) {
            }

            @Override
            public int getCount() {
                return DATA;
            }
        };
        addSlot(new Slot(input, 0, FUEL_X, FUEL_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return EnetFuel.isFuel(stack.getItem());
            }
        });
        addStandardInventorySlots(inv, 8, INV_Y);
        addDataSlots(data);
    }

    static void open(ServerPlayer player, RadioBlockEntity r) {
        player.openMenu(new SimpleMenuProvider((id, inv, p) -> new EnderMenu(id, inv, r), r.getBlockState().getBlock().getName()));
    }

    private static int value(RadioBlockEntity r, int i) {
        return switch (i) {
            case 0 -> r.energy.getAmountAsInt() / 10;   // Datenfelder fassen nur 16 Bit
            case 1 -> r.energy.getCapacityAsInt() / 10;
            case 2 -> r.drain();
            case 3 -> (r.isActive() ? 1 : 0) | (r.relay ? 2 : 0) | (r.isChunkLoaded() ? 4 : 0) | (r.password != null ? 8 : 0) | (r.secured() ? 16 : 0);
            case 4 -> r.mailCount();
            case 5 -> EnetNetwork.otherEnders(r);
            case 6 -> r.computers().size();
            case 7 -> r.protocols == null ? -1 : r.protocols.size();
            case 8, 9, 10 -> BuiltInRegistries.ITEM.getId(EnetFuel.rule(DIMS.get(i - ITEM)).item());
            default -> DIMS.get(i - LEFT) == r.dimension() ? -1 : Math.min(Short.MAX_VALUE, r.messagesLeft(DIMS.get(i - LEFT)));
        };
    }

    public int energy() {
        return data.get(0) * 10;
    }

    public int capacity() {
        return Math.max(1, data.get(1) * 10);
    }

    public int drain() {
        return data.get(2);
    }

    public boolean active() {
        return (data.get(3) & 1) != 0;
    }

    public boolean relay() {
        return (data.get(3) & 2) != 0;
    }

    public boolean chunkLoaded() {
        return (data.get(3) & 4) != 0;
    }

    public boolean password() {
        return (data.get(3) & 8) != 0;
    }

    /** Schützt ein Sicherheitsblock dieses Netz? Dann sind seine Nachrichten verschlüsselt. */
    public boolean secured() {
        return (data.get(3) & 16) != 0;
    }

    public int mail() {
        return data.get(4);
    }

    /** Andere laufende Ender-Sender in allen Dimensionen. */
    public int others() {
        return data.get(5);
    }

    public int computers() {
        return data.get(6);
    }

    /** Anzahl erlaubter Protokolle, −1 = alle. */
    public int protocols() {
        return data.get(7);
    }

    public Item fuelItem(int dim) {
        return BuiltInRegistries.ITEM.byId(data.get(ITEM + dim));
    }

    /** So viele Nachrichten gehen noch in diese Dimension; −1 = kostenlos. */
    public int messages(int dim) {
        return data.get(LEFT + dim);
    }

    @Override
    public void broadcastChanges() {
        ItemStack stack = input.getItem(0);
        if (radio != null && !stack.isEmpty()) stack.shrink(radio.addFuel(stack));
        super.broadcastChanges();
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (radio == null) return false;
        if (id == RELAY) {
            radio.relay = !radio.relay;
            radio.setChanged();
        } else if (id == TAKE) {
            for (ItemStack s : radio.takeAllFuel()) player.getInventory().placeItemBackInInventory(s, net.minecraft.util.Prediction.SERVER_ONLY);
        } else {
            return false;
        }
        return true;
    }

    /** Umschalt-Klick: Treibstoff aus dem Inventar in den Einfüllplatz oder zurück. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), before = stack.copy();
        if (index == 0 ? !moveItemStackTo(stack, 1, slots.size(), true) : !moveItemStackTo(stack, 0, 1, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return before;
    }

    /** Was nicht mehr hineinpasste, geht zurück an den Spieler. */
    @Override
    public void removed(Player player) {
        super.removed(player);
        clearContainer(player, input);
    }

    @Override
    public boolean stillValid(Player player) {
        return radio == null || !radio.isRemoved() && player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(radio.getBlockPos())) <= 64;
    }
}
