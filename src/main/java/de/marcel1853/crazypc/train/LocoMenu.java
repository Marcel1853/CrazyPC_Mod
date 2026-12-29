package de.marcel1853.crazypc.train;

import de.marcel1853.crazypc.core.init.ModMenus;
import de.marcel1853.crazypc.item.Media;
import de.marcel1853.crazypc.robot.LogMenu;
import de.marcel1853.crazypc.robot.RobotLog;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Programmfenster der Automatik-Lok: Speichermedium, Start und Logs. Bleibt offen, während sie fährt. */
public class LocoMenu extends LogMenu {
    public static final int MEDIUM_X = 9, MEDIUM_Y = 45, INV_Y = 80;

    private final @Nullable LocoComputer host;   // nur auf dem Server
    private final DataSlot on = addDataSlot(DataSlot.standalone()), charge = addDataSlot(DataSlot.standalone());

    public LocoMenu(int id, Inventory inv) {
        this(id, inv, null, new SimpleContainer(1));
    }

    private LocoMenu(int id, Inventory inv, @Nullable LocoComputer host, Container medium) {
        super(ModMenus.LOCOMOTIVE.get(), id, inv);
        this.host = host;
        addSlot(new Place(medium, 0, MEDIUM_X, MEDIUM_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return Media.of(stack) != Media.NONE;
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        addInventory(inv, INV_Y);
    }

    static void open(ServerPlayer player, Locomotive l) {
        player.openMenu(new SimpleMenuProvider((id, inv, p) -> new LocoMenu(id, inv, l.computer, l.computer.medium), l.getDisplayName()));
    }

    /** Akku in Promille. */
    public int charge() {
        return charge.get();
    }

    @Override
    public boolean isOn() {
        return on.get() != 0;
    }

    @Override
    protected @Nullable RobotLog output() {
        return host == null ? null : host.log;
    }

    @Override
    protected void run(ServerPlayer p) {
        if (host.isOn()) host.stop();
        else host.start(p.clientInformation().language());
    }

    @Override
    public void broadcastChanges() {
        if (host != null) {
            on.set(host.isOn() ? 1 : 0);
            charge.set((int) (host.loco.energy() * 1000L / Locomotive.CAPACITY));
        }
        super.broadcastChanges();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), copy = stack.copy();
        if (index == 0 ? !moveItemStackTo(stack, 1, slots.size(), true) : slots.getFirst().hasItem() || Media.of(stack) == Media.NONE || !moveItemStackTo(stack, 0, 1, false))
            return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return host == null || host.loco.isAlive() && host.loco.level() == player.level() && player.distanceToSqr(host.loco) <= 64 * 64
                && (!(player instanceof ServerPlayer sp) || host.loco.mayEdit(sp));
    }
}
