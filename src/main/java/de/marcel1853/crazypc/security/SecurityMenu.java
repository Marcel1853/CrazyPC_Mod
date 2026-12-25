package de.marcel1853.crazypc.security;

import de.marcel1853.crazypc.core.init.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;

/** Fenster des Sicherheitsblocks: ohne Plätze; der Server schickt jede Sekunde den Stand (SecurityListPayload). */
public class SecurityMenu extends de.marcel1853.crazypc.port.PortMenu {
    public final BlockPos pos;
    private final @Nullable ServerPlayer player;   // nur auf dem Server
    private int tick;

    public SecurityMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, buf.readBlockPos(), null);
    }

    private SecurityMenu(int id, BlockPos pos, @Nullable ServerPlayer player) {
        super(ModMenus.SECURITY.get(), id);
        this.pos = pos;
        this.player = player;
    }

    static void open(ServerPlayer player, BlockPos pos) {
        player.openMenu(new SimpleMenuProvider((id, inv, p) -> new SecurityMenu(id, pos, player),
                Component.translatable("block.crazypc.security_block")), buf -> buf.writeBlockPos(pos));
    }

    /** Beim nächsten Tick sofort neu senden. */
    void refresh() {
        tick = 0;
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (player != null && tick++ % 20 == 0 && player.level().getBlockEntity(pos) instanceof SecurityBlockEntity be) {
            PacketDistributor.sendToPlayer(player, SecurityListPayload.of(player, be));
        }
    }

    @Override
    public ItemStack quickMoveStack(Player p, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player p) {
        return !(p instanceof ServerPlayer sp) || sp.level().getBlockEntity(pos) instanceof SecurityBlockEntity be && be.mayManage(sp)
                && p.distanceToSqr(Vec3.atCenterOf(pos)) <= 64;
    }
}
