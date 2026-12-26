package de.marcel1853.crazypc.menu;

import de.marcel1853.crazypc.core.init.ModMenus;
import de.marcel1853.crazypc.item.MediaItem;
import de.marcel1853.crazypc.music.MusicRadioBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Radio-Fenster: ein Platz für Schallplatte oder USB-Stick, Knöpfe über clickMenuButton. */
public class RadioMenu extends de.marcel1853.crazypc.port.PortMenu {
    public static final int DATA_COUNT = 10, SLOT_X = 18, SLOT_Y = 54;
    public static final int PLAY = 0, STOP = 1, PREV = 2, NEXT = 3, MODE = 4, FREQ_DOWN = 5, FREQ_UP = 6, FREQ_DOWN10 = 7, FREQ_UP10 = 8, PC = 9;
    /** Lautstärke: Knopfnummer VOLUME + 0 bis 20, je 5 %. */
    public static final int VOLUME = 100, VOLUME_STEPS = 20;

    private final Container container;
    private final ContainerData data;
    public final BlockPos pos;
    private final @Nullable MusicRadioBlockEntity be;   // nur auf dem Server

    public RadioMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, new SimpleContainer(1), new SimpleContainerData(DATA_COUNT), buf.readBlockPos(), null);
    }

    public RadioMenu(int id, Inventory inv, Container container, ContainerData data, BlockPos pos, @Nullable MusicRadioBlockEntity be) {
        super(ModMenus.RADIO.get(), id);
        this.container = container;
        this.data = data;
        this.pos = pos;
        this.be = be;
        addSlot(new Slot(container, 0, SLOT_X, SLOT_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return accepts(stack);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        addStandardInventorySlots(inv, 8, 108);
        addDataSlots(data);
    }

    public static boolean accepts(ItemStack s) {
        return s.has(DataComponents.JUKEBOX_PLAYABLE) || s.getItem() instanceof MediaItem m && m.media.name().startsWith("USB");
    }

    public int frequency() { return data.get(0); }

    public boolean receiving() { return data.get(1) == MusicRadioBlockEntity.RECEIVE; }

    public boolean playing() { return data.get(2) != 0; }

    /** 0 = Musikordner, 1 = Schallplatte, 2 = USB-Stick, 3 = PC eines Spielers. */
    public int source() { return data.get(3); }

    /** Kann das Radio Lieder vom PC der Spieler holen (nur mit Simple Voice Chat) und ist der Platz leer? */
    public boolean pcButton() { return data.get(8) != 0 && !receiving() && container.getItem(0).isEmpty(); }

    public int index() { return data.get(4); }

    public int count() { return data.get(5); }

    public boolean wantPlay() { return data.get(6) != 0; }

    /** Lautstärke 0–100. */
    public int volume() { return data.get(9); }

    /** Strom im Puffer, −1 = Strom ist in der Konfiguration ausgeschaltet. */
    public int energy() { return data.get(7); }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (be == null) return false;
        if (id >= VOLUME && id <= VOLUME + VOLUME_STEPS) {
            be.setVolume((id - VOLUME) * 100 / VOLUME_STEPS);
            return true;
        }
        switch (id) {
            case PLAY -> be.play();
            case STOP -> be.stop();
            case PREV -> be.skip(-1);
            case NEXT -> be.skip(1);
            case PC -> be.togglePc(player.getUUID());
            case MODE -> be.setMode(receiving() ? MusicRadioBlockEntity.SOURCE : MusicRadioBlockEntity.RECEIVE);
            case FREQ_DOWN, FREQ_UP, FREQ_DOWN10, FREQ_UP10 -> be.setFrequency(frequency() + switch (id) {
                case FREQ_DOWN -> -1;
                case FREQ_UP -> 1;
                case FREQ_DOWN10 -> -10;
                default -> 10;
            });
            default -> {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index == 0) {
            if (!moveItemStackTo(stack, 1, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!accepts(stack) || !moveItemStackTo(stack, 0, 1, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return be == null || !be.isRemoved() && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64;
    }
}
