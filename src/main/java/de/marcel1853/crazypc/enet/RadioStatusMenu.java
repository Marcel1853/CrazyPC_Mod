package de.marcel1853.crazypc.enet;

import de.marcel1853.crazypc.core.init.ModMenus;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Fenster von Funkmodul, Funkantenne und Sendemast: Zustand, Strom, Reichweite und (außer beim Modul) Weiterleiten an/aus. */
public class RadioStatusMenu extends de.marcel1853.crazypc.port.PortMenu {
    public static final int RELAY = 0, NETWORK = 1;
    private static final int DATA = 11;
    private static final int ACTIVE = 1, RELAYS = 2, CHUNK = 4, PASSWORD = 8, SECURED = 16, COMPLETE = 32, ON_AIR = 64, OPEN = 128;

    private final ContainerData data;
    private final @Nullable RadioBlockEntity radio;   // nur auf dem Server

    public RadioStatusMenu(int id, Inventory inv) {
        this(id, (RadioBlockEntity) null);
    }

    public RadioStatusMenu(int id, @Nullable RadioBlockEntity radio) {
        super(ModMenus.RADIO_STATUS.get(), id);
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
        addDataSlots(data);
    }

    static void open(ServerPlayer player, RadioBlockEntity r) {
        player.openMenu(new SimpleMenuProvider((id, inv, p) -> new RadioStatusMenu(id, r), r.getBlockState().getBlock().getName()));
    }

    private static int value(RadioBlockEntity r, int i) {
        return switch (i) {
            case 0 -> r.kind().ordinal();
            case 1 -> r.energy.getAmountAsInt() / 10;   // Datenfelder fassen nur 16 Bit
            case 2 -> r.energy.getCapacityAsInt() / 10;
            case 3 -> r.drain();
            case 4 -> (r.isActive() ? ACTIVE : 0) | (r.relay ? RELAYS : 0) | (r.isChunkLoaded() ? CHUNK : 0) | (r.password != null ? PASSWORD : 0)
                    | (r.secured() ? SECURED : 0) | (r.isComplete() ? COMPLETE : 0) | (r.onAir() ? ON_AIR : 0) | (r.net().isEmpty() ? OPEN : 0);
            case 5 -> r.range();
            case 6 -> EnetNetwork.inRange(r);
            case 7 -> r.computers().size();
            case 8 -> r.protocols == null ? -1 : r.protocols.size();
            case 9 -> r.mailCount();
            default -> r.segments();
        };
    }

    private boolean flag(int f) {
        return (data.get(4) & f) != 0;
    }

    public RadioKind kind() {
        return RadioKind.values()[Math.floorMod(data.get(0), RadioKind.values().length)];
    }

    public int energy() {
        return data.get(1) * 10;
    }

    public int capacity() {
        return Math.max(1, data.get(2) * 10);
    }

    public int drain() {
        return data.get(3);
    }

    public boolean active() {
        return flag(ACTIVE);
    }

    public boolean relay() {
        return flag(RELAYS);
    }

    public boolean chunkLoaded() {
        return flag(CHUNK);
    }

    public boolean password() {
        return flag(PASSWORD);
    }

    public boolean secured() {
        return flag(SECURED);
    }

    /** Hat der Sendemast oben seine Spitze? */
    public boolean complete() {
        return flag(COMPLETE);
    }

    public boolean onAir() {
        return flag(ON_AIR);
    }

    /** Offenes Netz ohne eigene Netz-ID? */
    public boolean openNet() {
        return flag(OPEN);
    }

    public int range() {
        return data.get(5);
    }

    /** Andere laufende Funkgeräte in Reichweite. */
    public int others() {
        return data.get(6);
    }

    public int computers() {
        return data.get(7);
    }

    /** Anzahl erlaubter Protokolle, −1 = alle. */
    public int protocols() {
        return data.get(8);
    }

    public int mail() {
        return data.get(9);
    }

    public int segments() {
        return data.get(10);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (radio != null && id == NETWORK && player instanceof ServerPlayer sp) {
            de.marcel1853.crazypc.station.DeviceMenu.open(sp, radio);
            return true;
        }
        if (radio == null || id != RELAY || !radio.kind().relay) return false;
        radio.relay = !radio.relay;
        radio.setChanged();
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return radio == null || !radio.isRemoved() && player.distanceToSqr(Vec3.atCenterOf(radio.getBlockPos())) <= 64;
    }
}
