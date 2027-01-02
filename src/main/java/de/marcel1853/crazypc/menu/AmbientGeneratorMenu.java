package de.marcel1853.crazypc.menu;

import de.marcel1853.crazypc.core.init.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

/** Fenster von Wärmegenerator und Leere-Generator: nur Anzeige, keine Plätze. */
public class AmbientGeneratorMenu extends de.marcel1853.crazypc.port.PortMenu {
    public static final int DATA_COUNT = 4;

    private final ContainerData data;
    private final BlockPos pos;
    public final boolean heat;

    public AmbientGeneratorMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, new SimpleContainerData(DATA_COUNT), buf.readBlockPos(), buf.readBoolean());
    }

    public AmbientGeneratorMenu(int id, ContainerData data, BlockPos pos, boolean heat) {
        super(ModMenus.AMBIENT_GENERATOR.get(), id);
        this.data = data;
        this.pos = pos;
        this.heat = heat;
        addDataSlots(data);
    }

    /** Temperatur in °C oder offene Leere in Prozent. */
    public int value() {
        return data.get(0);
    }

    public int rate() {
        return data.get(1);
    }

    public int energy() {
        return data.get(2) * 10;
    }

    /** Davon kommt so viel aus Schmelzöfen nebenan. */
    public int waste() {
        return data.get(3);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64
                && player.level().getBlockState(pos).getBlock() instanceof de.marcel1853.crazypc.block.AmbientGeneratorBlock;
    }
}
