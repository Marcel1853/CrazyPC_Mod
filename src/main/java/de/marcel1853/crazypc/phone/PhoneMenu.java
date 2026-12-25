package de.marcel1853.crazypc.phone;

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

/** Fenster des Telefons: ohne Plätze, der Server schickt den Stand (PhoneStatePayload). */
public class PhoneMenu extends de.marcel1853.crazypc.port.PortMenu {
    final BlockPos pos;   // auf dem Client unbekannt, dort zählt nur die Fensternummer
    private final @Nullable ServerPlayer player;   // nur auf dem Server
    private int tick;

    public PhoneMenu(int id, Inventory inv) {
        this(id, BlockPos.ZERO, null);
    }

    private PhoneMenu(int id, BlockPos pos, @Nullable ServerPlayer player) {
        super(ModMenus.PHONE.get(), id);
        this.pos = pos;
        this.player = player;
    }

    static void open(ServerPlayer player, Phone phone) {
        player.openMenu(new SimpleMenuProvider((id, inv, p) -> new PhoneMenu(id, phone.getBlockPos(), player), phone.getBlockState().getBlock().getName()));
    }

    void refresh() {
        tick = 0;
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (player != null && tick++ % 5 == 0 && player.level().getBlockEntity(pos) instanceof Phone be && player.connection.hasChannel(PhoneStatePayload.TYPE)) {
            PacketDistributor.sendToPlayer(player, PhoneStatePayload.of(player, be, containerId));
        }
    }

    @Override
    public ItemStack quickMoveStack(Player p, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player p) {
        return !(p instanceof ServerPlayer sp) || sp.level().getBlockEntity(pos) instanceof Phone && p.distanceToSqr(Vec3.atCenterOf(pos)) <= 64;
    }
}
