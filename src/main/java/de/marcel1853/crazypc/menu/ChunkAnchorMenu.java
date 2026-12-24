package de.marcel1853.crazypc.menu;

import de.marcel1853.crazypc.block.ChunkAnchorBlockEntity;
import de.marcel1853.crazypc.block.ChunkAnchorBlockEntity.Status;
import de.marcel1853.crazypc.core.init.ModMenus;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Fenster des Chunk-Ankers: Chunks auswählen, an und aus. Bedienbar nur mit angeschlossenem Computer. */
public class ChunkAnchorMenu extends AbstractContainerMenu {
    /** Knöpfe: 0–48 einzelner Chunk, ab SQUARE die Quadrate mit Radius 0–3, TOGGLE = an/aus. */
    public static final int SQUARE = 50, TOGGLE = 60;
    private static final int DATA = 7, BITS = 13;

    private final ContainerData data;
    private final @Nullable ChunkAnchorBlockEntity anchor;   // nur auf dem Server

    public ChunkAnchorMenu(int id, Inventory inv) {
        this(id, (ChunkAnchorBlockEntity) null);
    }

    private ChunkAnchorMenu(int id, @Nullable ChunkAnchorBlockEntity anchor) {
        super(ModMenus.CHUNK_ANCHOR.get(), id);
        this.anchor = anchor;
        data = anchor == null ? new SimpleContainerData(DATA) : new ContainerData() {
            @Override
            public int get(int i) {
                return switch (i) {
                    case 0, 1, 2, 3 -> (int) (anchor.selected() >>> i * BITS) & (1 << BITS) - 1;   // Datenfelder fassen nur 16 Bit
                    case 4 -> anchor.status().ordinal();
                    case 5 -> anchor.energy.getAmountAsInt() / 10;
                    default -> (anchor.isEnabled() ? 1 : 0) | (anchor.hasComputer() ? 2 : 0);
                };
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

    public static void open(ServerPlayer player, ChunkAnchorBlockEntity be) {
        player.openMenu(new SimpleMenuProvider((id, inv, p) -> new ChunkAnchorMenu(id, be), be.getBlockState().getBlock().getName()));
    }

    public long selected() {
        long m = 0;
        for (int i = 0; i < 4; i++) m |= (long) (data.get(i) & (1 << BITS) - 1) << i * BITS;
        return m;
    }

    public Status status() {
        return Status.values()[Math.max(0, Math.min(Status.values().length - 1, data.get(4)))];
    }

    public int energy() {
        return data.get(5) * 10;
    }

    public boolean enabled() {
        return (data.get(6) & 1) != 0;
    }

    public boolean hasComputer() {
        return (data.get(6) & 2) != 0;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (anchor == null || !anchor.hasComputer()) return false;
        if (id >= 0 && id < ChunkAnchorBlockEntity.SIZE * ChunkAnchorBlockEntity.SIZE) anchor.select(anchor.selected() ^ 1L << id);
        else if (id >= SQUARE && id <= SQUARE + ChunkAnchorBlockEntity.RADIUS) anchor.select(ChunkAnchorBlockEntity.square(id - SQUARE));
        else if (id == TOGGLE) anchor.setEnabled(!anchor.isEnabled());
        else return false;
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return anchor == null || !anchor.isRemoved() && player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(anchor.getBlockPos())) <= 64;
    }
}
