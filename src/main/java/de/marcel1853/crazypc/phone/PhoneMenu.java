package de.marcel1853.crazypc.phone;

import de.marcel1853.crazypc.core.init.ModMenus;
import de.marcel1853.crazypc.music.VoiceBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;

/** Fenster des Telefons: ohne Plätze, der Server schickt den Stand (PhoneStatePayload). */
public class PhoneMenu extends de.marcel1853.crazypc.port.PortMenu {
    final BlockPos pos;   // auf dem Client unbekannt, dort zählt nur die Fensternummer
    private final @Nullable ServerPlayer player;   // nur auf dem Server
    private int tick;
    /** Pegel: untere vier Bits der eigene, darüber der andere. */
    private final DataSlot levels = addDataSlot(DataSlot.standalone());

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

    /** Wie laut ich (oder der andere) gerade spreche, 0 bis 15. */
    public int level(boolean me) {
        return me ? levels.get() & 15 : levels.get() >> 4 & 15;
    }

    private int measure() {
        if (player == null || !(player.level().getBlockEntity(pos) instanceof Phone be) || be.state() != Phone.TALKING || !player.getUUID().equals(be.user())) return 0;
        Call c = be.call();
        return c == null ? 0 : VoiceBridge.level(player.getUUID()) | VoiceBridge.level(c.other(be).user()) << 4;
    }

    @Override
    public void broadcastChanges() {
        if (player != null) levels.set(measure());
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
