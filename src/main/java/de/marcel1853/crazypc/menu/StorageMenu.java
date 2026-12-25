package de.marcel1853.crazypc.menu;

import de.marcel1853.crazypc.block.StorageBlockEntity;
import de.marcel1853.crazypc.core.init.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Fenster für Powercell, Tank und Solarpanel: zeigt den ganzen Multiblock. Ohne Plätze, nur Werte. Große Zahlen gehen als
 * zwei 16-Bit-Hälften, weil Fensterwerte nur als short übertragen werden.
 */
public class StorageMenu extends de.marcel1853.crazypc.port.PortMenu {
    public static final int DATA_COUNT = 14;   // Inhalt, Fassung, Fluss (je 2), Blöcke, Maße x/y/z, Merker, Erzeugung, Panels mit Sonne, Flüssigkeit

    private final ContainerData data;
    public final BlockPos pos;
    private final @Nullable StorageBlockEntity be;   // nur auf dem Server

    public StorageMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, new SimpleContainerData(DATA_COUNT), buf.readBlockPos(), null);
    }

    public StorageMenu(int id, Inventory inv, ContainerData data, BlockPos pos, @Nullable StorageBlockEntity be) {
        super(ModMenus.STORAGE.get(), id);
        this.data = data;
        this.pos = pos;
        this.be = be;
        addDataSlots(data);
    }

    public static int encode(StorageBlockEntity.Snapshot s, int index) {
        return switch (index) {
            case 0, 1 -> half(s.amount(), index);
            case 2, 3 -> half(s.capacity(), index - 2);
            case 4, 5 -> half(s.flow(), index - 4);
            case 6 -> s.blocks();
            case 7 -> s.dx();
            case 8 -> s.dy();
            case 9 -> s.dz();
            case 10 -> (s.tank() ? 1 : 0) | (s.coolant() ? 2 : 0) | (s.solar() ? 4 : 0);
            case 11 -> s.production();
            case 12 -> s.lit();
            case 13 -> s.fluid();
            default -> 0;
        };
    }

    private static int half(long v, int high) {
        return high == 0 ? (int) (v & 0xFFFF) : (int) (short) (v >> 16);
    }

    private long wide(int i) {
        return (data.get(i) & 0xFFFFL) | ((long) (short) data.get(i + 1) << 16);
    }

    public long amount() {
        return wide(0);
    }

    public long capacity() {
        return Math.max(1, wide(2));
    }

    public long flow() {
        return wide(4);
    }

    public int blocks() {
        return data.get(6);
    }

    public String size() {
        return data.get(7) + " × " + data.get(8) + " × " + data.get(9);
    }

    public boolean tank() {
        return (data.get(10) & 1) != 0;
    }

    public boolean coolant() {
        return (data.get(10) & 2) != 0;
    }

    public net.minecraft.world.level.material.Fluid fluid() {
        return net.minecraft.core.registries.BuiltInRegistries.FLUID.byId(data.get(13));
    }

    public boolean solar() {
        return (data.get(10) & 4) != 0;
    }

    /** Solarpanel: Erzeugung in FE/t und Panels mit Sonne. */
    public int production() {
        return data.get(11);
    }

    public int lit() {
        return data.get(12);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return be == null || !be.isRemoved() && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64;
    }
}
