package de.marcel1853.crazypc.enet;

import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.core.init.ModMenus;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Fenster des Ender-Senders: Zustand, Strom, Weiterleiten an/aus und die Zielwelt mit ihrem Treibstoff. Ein Item im
 * Einfüllplatz wandert sofort in den Sender, eine andere Sorte kommt dafür zurück. Passwort und Protokolle stellt weiter ein Computer ein.
 */
public class EnderMenu extends AbstractContainerMenu {
    public static final int RELAY = 0, TAKE = 1, NETWORK = 2;
    public static final int FUEL_X = 152, FUEL_Y = 104, INV_Y = 170, SHOWN_X = 13, SHOWN_Y = 107;
    /** Statt der übrigen Nachrichten: Ziel ist die Welt, in der der Sender steht. */
    public static final int SAME_WORLD = -2;
    private static final int DATA = 10;

    private final ContainerData data;
    private final @Nullable RadioBlockEntity radio;   // nur auf dem Server
    private final Player player;
    private final SimpleContainer input = new SimpleContainer(1);
    /** Zeigt dem Client die eingelegte Sorte; ihre Zielwelt steht immer als Eigenschaft dabei. */
    private final SimpleContainer shown = new SimpleContainer(1);

    public EnderMenu(int id, Inventory inv) {
        this(id, inv, null);
    }

    public EnderMenu(int id, Inventory inv, @Nullable RadioBlockEntity radio) {
        super(ModMenus.ENDER.get(), id);
        this.radio = radio;
        player = inv.player;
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
                return EnetFuel.kind(stack) != null;
            }
        });
        addStandardInventorySlots(inv, 8, INV_Y);
        addSlot(new Slot(shown, 0, SHOWN_X, SHOWN_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public boolean mayPickup(Player player) {
                return false;
            }
        });
        addDataSlots(data);
        show();
    }

    static void open(ServerPlayer player, RadioBlockEntity r) {
        player.openMenu(new SimpleMenuProvider((id, inv, p) -> new EnderMenu(id, inv, r), r.getBlockState().getBlock().getName()));
    }

    private static int value(RadioBlockEntity r, int i) {
        return switch (i) {
            case 0 -> r.energy.getAmountAsInt() / 10;   // Datenfelder fassen nur 16 Bit
            case 1 -> r.energy.getCapacityAsInt() / 10;
            case 2 -> r.drain();
            case 3 -> (r.isActive() ? 1 : 0) | (r.relay ? 2 : 0) | (r.isChunkLoaded() ? 4 : 0) | (r.password != null ? 8 : 0) | (r.secured() ? 16 : 0) | (r.net().isEmpty() ? 32 : 0);
            case 4 -> r.mailCount();
            case 5 -> EnetNetwork.otherEnders(r);
            case 6 -> r.computers().size();
            case 7 -> r.protocols == null ? -1 : r.protocols.size();
            case 8 -> r.target() == r.dimension() ? SAME_WORLD : Math.min(Short.MAX_VALUE, r.tank.messagesLeft());
            default -> r.tank.count();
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

    /** Offenes Netz ohne eigene Netz-ID? */
    public boolean openNet() {
        return (data.get(3) & 32) != 0;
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

    /** So viele Nachrichten gehen noch in die Zielwelt; −1 = unbegrenzt, {@link #SAME_WORLD} = eigene Welt. */
    public int messages() {
        return data.get(8);
    }

    public int fuelCount() {
        return data.get(9);
    }

    /** Eingelegte Sorte oder leer. */
    public ItemStack fuelItem() {
        return shown.getItem(0);
    }

    public @Nullable ResourceKey<Level> target() {
        return shown.getItem(0).get(ModComponents.DIMENSION.get());
    }

    private void show() {
        if (radio == null) return;
        EnetFuel.Kind k = radio.tank.kind();
        ResourceKey<Level> to = radio.target();
        ItemStack s = k == null || to == null ? ItemStack.EMPTY : k.stack(1);
        if (!s.isEmpty()) s.set(ModComponents.DIMENSION.get(), to);
        if (!ItemStack.matches(s, shown.getItem(0))) shown.setItem(0, s);
    }

    @Override
    public void broadcastChanges() {
        ItemStack stack = input.getItem(0);
        if (radio != null && !stack.isEmpty()) {
            List<ItemStack> back = new ArrayList<>();
            stack.shrink(radio.addFuel(stack, back));
            give(back);
        }
        show();
        super.broadcastChanges();
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (radio == null) return false;
        if (id == RELAY) {
            radio.relay = !radio.relay;
            radio.setChanged();
        } else if (id == TAKE) {
            give(radio.takeAllFuel());
        } else if (id == NETWORK && player instanceof ServerPlayer sp) {
            de.marcel1853.crazypc.station.DeviceMenu.open(sp, radio);
        } else {
            return false;
        }
        return true;
    }

    private void give(List<ItemStack> stacks) {
        for (ItemStack s : stacks) player.getInventory().placeItemBackInInventory(s, net.minecraft.util.Prediction.SERVER_ONLY);
    }

    /** Umschalt-Klick: Treibstoff aus dem Inventar in den Einfüllplatz oder zurück. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), before = stack.copy();
        if (index == 0 ? !moveItemStackTo(stack, 1, 37, true) : !moveItemStackTo(stack, 0, 1, false)) return ItemStack.EMPTY;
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
