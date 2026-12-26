package de.marcel1853.crazypc.station;

import de.marcel1853.crazypc.core.init.ModMenus;
import de.marcel1853.crazypc.security.Security;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Fenster eines Geräts ohne Plätze, siehe {@link DevicePanel}. */
public class DeviceMenu extends de.marcel1853.crazypc.port.PortMenu {
    final BlockPos pos;   // auf dem Client unbekannt, dort zählt nur die Fensternummer
    private final @Nullable ServerPlayer player;   // nur auf dem Server
    private int tick;
    /** Eingaben, die nur dieses Fenster betreffen (z. B. der Text zum Verschlüsseln). */
    public final Map<Integer, String> memory = new HashMap<>();

    public DeviceMenu(int id, Inventory inv) {
        this(id, BlockPos.ZERO, null);
    }

    private DeviceMenu(int id, BlockPos pos, @Nullable ServerPlayer player) {
        super(ModMenus.DEVICE.get(), id);
        this.pos = pos;
        this.player = player;
    }

    public static void open(ServerPlayer player, BlockEntity be) {
        player.openMenu(new SimpleMenuProvider((id, inv, p) -> new DeviceMenu(id, be.getBlockPos(), player), be.getBlockState().getBlock().getName()));
    }

    void refresh() {
        tick = 0;
    }

    /** Darf der Spieler vor diesem Fenster das Gerät einstellen? */
    boolean mayEdit(StationBlockEntity be) {
        return player != null && (be.owner().isNone() || be.owner().is(player.getUUID()) || Security.bypass(player));
    }

    public List<DevicePanel.Row> build(DevicePanel p) {
        DevicePanel.Rows r = new DevicePanel.Rows(!(p instanceof StationBlockEntity s) || mayEdit(s));
        p.rows(r, this);
        return r.list;
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (player != null && tick++ % 10 == 0 && player.level().getBlockEntity(pos) instanceof DevicePanel p && player.connection.hasChannel(DevicePanel.State.TYPE)) {
            PacketDistributor.sendToPlayer(player, new DevicePanel.State(containerId, p.wikiPage(), build(p)));
        }
    }

    @Override
    public ItemStack quickMoveStack(Player p, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player p) {
        return !(p instanceof ServerPlayer sp) || sp.level().getBlockEntity(pos) instanceof DevicePanel && p.distanceToSqr(Vec3.atCenterOf(pos)) <= 64;
    }
}
