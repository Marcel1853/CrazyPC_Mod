package de.marcel1853.crazypc.netdev;

import de.marcel1853.crazypc.core.init.ModMenus;
import de.marcel1853.crazypc.security.PlayerRef;
import de.marcel1853.crazypc.security.Security;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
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

import java.util.function.BooleanSupplier;

/** Fenster eines Netzwerkgeräts (Block oder Einschub). Nur der Netzwerkspeicher hat Plätze. */
public class NetDeviceMenu extends de.marcel1853.crazypc.port.PortMenu {
    /** Knöpfe: 0–15 Kabelfarbe weiterschalten, ab RULE die drei Regeln, ab CODE ±1/10/100/1000, EJECT = herausnehmen,
     *  LOCK = Funkbrücke privat/öffentlich. */
    public static final int RULE = 16, CODE = 20, EJECT = 40, LOCK = 41;
    public static final int[] STEPS = {1, 10, 100, 1000};
    public static final int DISK_X = 26, DISK_Y = 50, INV_Y = 108;
    private static final int DATA = 11;

    public final NetDeviceKind kind;
    /** Einschub im Rack oder −1 (Block). */
    public final int bay;
    private final ContainerData data;
    private final BlockPos pos;
    private final @Nullable NetDevice device;   // nur auf dem Server
    private final BooleanSupplier valid;
    private final Runnable eject;

    public NetDeviceMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, buf.readEnum(NetDeviceKind.class), buf.readBlockPos(), buf.readVarInt() - 1, null, () -> true, () -> { });
    }

    private NetDeviceMenu(int id, Inventory inv, NetDeviceKind kind, BlockPos pos, int bay, @Nullable NetDevice device,
                          BooleanSupplier valid, Runnable eject) {
        super(ModMenus.NET_DEVICE.get(), id);
        this.kind = kind;
        this.pos = pos;
        this.bay = bay;
        this.device = device;
        this.valid = valid;
        this.eject = eject;
        data = device == null ? new SimpleContainerData(DATA) : new Values(device);
        if (kind == NetDeviceKind.STORAGE) {
            Container disks = device == null ? new SimpleContainer(NetDevice.DISKS) : device.disks;
            for (int i = 0; i < NetDevice.DISKS; i++) {
                addSlot(new Slot(disks, i, DISK_X + i * 36, DISK_Y) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return NetDevice.isDisk(stack);
                    }

                    @Override
                    public int getMaxStackSize() {
                        return 1;
                    }
                });
            }
            addStandardInventorySlots(inv, 8, INV_Y);
        }
        addDataSlots(data);
    }

    public static void open(ServerPlayer player, NetDevice d, BlockPos pos, int bay, BooleanSupplier valid, Runnable eject) {
        if (!BridgeAccess.mayUse(d, player)) {
            Security.deny(player);
            return;
        }
        player.openMenu(new SimpleMenuProvider((id, inv, p) -> new NetDeviceMenu(id, inv, d.kind, pos, bay, d, valid, eject),
                Component.translatable("block.crazypc." + d.kind.type)), buf -> {
            buf.writeEnum(d.kind);
            buf.writeBlockPos(pos);
            buf.writeVarInt(bay + 1);
        });
    }

    /** Werte fürs Fenster; was eine Suche im Netz braucht, wird nur zweimal je Sekunde neu bestimmt. */
    private static final class Values implements ContainerData {
        private final NetDevice d;
        private long next;
        private int colors, distance, used, total;
        private boolean working;

        Values(NetDevice d) {
            this.d = d;
        }

        @Override
        public int get(int i) {
            long now = System.nanoTime();
            if (i == 0 && now >= next) {
                next = now + 500_000_000L;
                colors = d.colors();
                working = d.working();
                distance = d.kind == NetDeviceKind.BRIDGE ? d.distance() : 0;
                if (d.kind == NetDeviceKind.STORAGE) {
                    total = (int) (d.pool().capacity() / 1024);
                    used = total - (int) (d.pool().freeSpace() / 1024);
                }
            }
            NetConfig c = d.config();
            return switch (i) {
                case 0 -> colors;
                case 1 -> c.off();
                case 2 -> c.sideB();
                case 3 -> c.rules();
                case 4 -> c.code();
                case 5 -> working ? 1 : 0;
                case 6 -> distance;
                case 7 -> used;
                case 8 -> total;
                case 10 -> c.locked() ? 1 : 0;
                default -> d.isPowered() ? 1 : 0;
            };
        }

        @Override
        public void set(int i, int value) {
        }

        @Override
        public int getCount() {
            return DATA;
        }
    }

    public boolean connected(int color) {
        return (data.get(0) & 1 << color) != 0;
    }

    public NetConfig config() {
        return new NetConfig(data.get(1) & 0xFFFF, data.get(2) & 0xFFFF, data.get(3), data.get(4), 0, data.get(10) != 0, PlayerRef.NONE);
    }

    public boolean working() {
        return data.get(5) != 0;
    }

    public boolean powered() {
        return data.get(9) != 0;
    }

    /** Funkbrücke: Entfernung, −1 = kein Gegenstück, −2 = Code mehrfach vergeben, −3 = Gegenstück gesperrt. */
    public int distance() {
        return (short) data.get(6);
    }

    /** Netzwerkspeicher: belegt und gesamt in KB. */
    public int used() {
        return data.get(7);
    }

    public int total() {
        return data.get(8);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (device == null) return false;
        NetConfig c = device.config();
        if (id >= 0 && id < 16 && kind == NetDeviceKind.SWITCH) device.setConfig(c.withOn(id, !c.on(id)));
        else if (id >= 0 && id < 16 && kind == NetDeviceKind.ROUTER) device.setConfig(c.withSide(id, (c.side(id) + 1) % 3));
        else if (id >= RULE && id < RULE + 3 && kind == NetDeviceKind.ROUTER) device.setConfig(c.withRule(1 << id - RULE, (c.rules() & 1 << id - RULE) == 0));
        else if (id >= CODE && id < CODE + 8 && kind == NetDeviceKind.BRIDGE) {
            int step = STEPS[(id - CODE) / 2];
            device.setConfig(c.withCode(c.code() + ((id - CODE) % 2 == 0 ? step : -step)));
        } else if (id == LOCK && kind == NetDeviceKind.BRIDGE && player instanceof ServerPlayer sp) {
            BridgeAccess.toggle(device, sp);
        } else if (id == EJECT && bay >= 0) {
            player.closeContainer();
            eject.run();
        } else return false;
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < NetDevice.DISKS) {
            if (!moveItemStackTo(stack, NetDevice.DISKS, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!NetDevice.isDisk(stack) || !moveItemStackTo(stack, 0, NetDevice.DISKS, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return valid.getAsBoolean() && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64;
    }
}
