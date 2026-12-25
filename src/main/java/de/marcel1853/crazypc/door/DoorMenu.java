package de.marcel1853.crazypc.door;

import de.marcel1853.crazypc.core.init.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;

/** Fenster von Kartenleser und Nummernpad: ohne Plätze, der Server schickt den Stand (DoorStatePayload). */
public class DoorMenu extends de.marcel1853.crazypc.port.PortMenu {
    final BlockPos pos;   // auf dem Client unbekannt, dort zählt nur die Fensternummer
    private final @Nullable ServerPlayer player;   // nur auf dem Server
    private int tick;
    /** Code eingegeben: Geht die Tür auf, schließt sich das Fenster. */
    boolean typed;

    public DoorMenu(int id, Inventory inv) {
        this(id, BlockPos.ZERO, null);
    }

    private DoorMenu(int id, BlockPos pos, @Nullable ServerPlayer player) {
        super(ModMenus.DOOR.get(), id);
        this.pos = pos;
        this.player = player;
    }

    static void open(ServerPlayer player, DoorLock lock) {
        player.openMenu(new SimpleMenuProvider((id, inv, p) -> new DoorMenu(id, lock.getBlockPos(), player),
                lock.getBlockState().getBlock().getName()));
    }

    void refresh() {
        tick = 0;
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (typed && player != null && player.level().getBlockEntity(pos) instanceof DoorLock be && be.isOpen()) {
            player.closeContainer();
            return;
        }
        if (player != null && tick++ % 10 == 0 && player.level().getBlockEntity(pos) instanceof DoorLock be && player.connection.hasChannel(DoorStatePayload.TYPE)) {
            PacketDistributor.sendToPlayer(player, DoorStatePayload.of(player, be, containerId));
        }
    }

    @Override
    public ItemStack quickMoveStack(Player p, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player p) {
        return !(p instanceof ServerPlayer sp) || sp.level().getBlockEntity(pos) instanceof DoorLock && p.distanceToSqr(Vec3.atCenterOf(pos)) <= 64;
    }
}
