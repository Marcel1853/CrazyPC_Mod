package de.marcel1853.crazypc.menu;

import de.marcel1853.crazypc.block.RemoteConsoles;
import de.marcel1853.crazypc.block.ServerConsoleBlockEntity;
import de.marcel1853.crazypc.block.ServerList;
import de.marcel1853.crazypc.core.init.ModMenus;
import de.marcel1853.crazypc.network.ConsoleListPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;

/** Fenster der Server-Konsole: ohne Plätze; der Server schickt jede Sekunde die Liste (ConsoleListPayload). */
public class ServerConsoleMenu extends de.marcel1853.crazypc.port.PortMenu {
    public final BlockPos pos;
    public final boolean advanced;   // Holo-Steuertisch
    private final @Nullable ServerPlayer player;   // nur auf dem Server
    private int tick;

    public ServerConsoleMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, buf.readBlockPos(), buf.readBoolean(), null);
    }

    public ServerConsoleMenu(int id, BlockPos pos, boolean advanced, @Nullable ServerPlayer player) {
        super(ModMenus.SERVER_CONSOLE.get(), id);
        this.pos = pos;
        this.advanced = advanced;
        this.player = player;
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (player != null && tick++ % 20 == 0 && player.level().getBlockEntity(pos) instanceof ServerConsoleBlockEntity be) {
            PacketDistributor.sendToPlayer(player, ConsoleListPayload.of(pos, ServerList.entries(player.level(), pos),
                    ServerList.all(player.level(), pos).size(), be.isPowered(), be.usage()));
        }
    }

    @Override
    public ItemStack quickMoveStack(Player p, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player p) {
        return !(p instanceof ServerPlayer sp) || RemoteConsoles.nearConsole(sp, pos);
    }
}
