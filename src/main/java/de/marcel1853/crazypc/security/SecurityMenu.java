package de.marcel1853.crazypc.security;

import de.marcel1853.crazypc.core.init.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;

/** Fenster des Sicherheitsblocks mit einem Fach, das Sicherheitskarten einzieht; der Server schickt jede Sekunde den Stand (SecurityListPayload). */
public class SecurityMenu extends AbstractContainerMenu {
    public static final int CARD_X = 186, CARD_Y = 166, INV_X = 9, INV_Y = 154;
    public final BlockPos pos;
    private final SimpleContainer card = new SimpleContainer(1);
    private final @Nullable ServerPlayer player;   // nur auf dem Server
    private int tick;

    public SecurityMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, buf.readBlockPos(), null);
    }

    public SecurityMenu(int id, Inventory inv, BlockPos pos, @Nullable ServerPlayer player) {
        super(ModMenus.SECURITY.get(), id);
        this.pos = pos;
        this.player = player;
        addSlot(new Slot(card, 0, CARD_X, CARD_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return SecurityCardItem.isBound(stack);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        addStandardInventorySlots(inv, INV_X, INV_Y);
    }

    static void open(ServerPlayer player, BlockPos pos) {
        player.openMenu(new SimpleMenuProvider((id, inv, p) -> new SecurityMenu(id, inv, pos, player),
                Component.translatable("block.crazypc.security_block")), buf -> buf.writeBlockPos(pos));
    }

    /** Beim nächsten Tick sofort neu senden. */
    void refresh() {
        tick = 0;
    }

    @Override
    public void broadcastChanges() {
        takeCard();
        super.broadcastChanges();
        if (player != null && tick++ % 20 == 0 && player.level().getBlockEntity(pos) instanceof SecurityBlockEntity be) {
            PacketDistributor.sendToPlayer(player, SecurityListPayload.of(player, be));
        }
    }

    /** Karte aus dem Fach in die Liste übernehmen; passt sie nicht, geht sie zurück. */
    public void takeCard() {
        ItemStack stack = card.getItem(0);
        if (player == null || stack.isEmpty() || !stillValid(player) || !(player.level().getBlockEntity(pos) instanceof SecurityBlockEntity be)) return;
        SecurityBlock.say(player, stack, be);
        card.setItem(0, ItemStack.EMPTY);
        if (!stack.isEmpty()) player.getInventory().placeItemBackInInventory(stack, net.minecraft.util.Prediction.SERVER_ONLY);
        refresh();
    }

    @Override
    public void removed(Player p) {
        super.removed(p);
        if (player != null) clearContainer(p, card);
    }

    @Override
    public ItemStack quickMoveStack(Player p, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), copy = stack.copy();
        if (index == 0 ? !moveItemStackTo(stack, 1, slots.size(), true) : !SecurityCardItem.isBound(stack) || !moveItemStackTo(stack, 0, 1, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player p) {
        return !(p instanceof ServerPlayer sp) || sp.level().getBlockEntity(pos) instanceof SecurityBlockEntity be && be.mayManage(sp)
                && p.distanceToSqr(Vec3.atCenterOf(pos)) <= 64;
    }
}
