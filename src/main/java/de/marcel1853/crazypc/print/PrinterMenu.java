package de.marcel1853.crazypc.print;

import de.marcel1853.crazypc.core.init.ModMenus;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Fenster des Druckers: Papier, Tinte, Scanner, fertige Seiten; Knöpfe zum Kopieren und Faxen. */
public class PrinterMenu extends de.marcel1853.crazypc.port.PortMenu {
    public static final int COPY = 0, FAXES = 1, SEND = 1000;
    public static final int INV_Y = 122, OUT_X = 62, OUT_Y = 26;
    private static final int STATE = 0, MISSING = 1, NUMBER = 2, FLAGS = 3, WAITING = 4, MESSAGE = 5, INKS = 6, DATA = INKS + PrintInk.COLORS;

    private final Container box;
    private final ContainerData data;
    private final @Nullable Printer printer;   // nur auf dem Server

    public PrinterMenu(int id, Inventory inv) {
        this(id, inv, null, new SimpleContainer(Printer.SIZE), new SimpleContainerData(DATA));
    }

    private PrinterMenu(int id, Inventory inv, @Nullable Printer printer, Container box, ContainerData data) {
        super(ModMenus.PRINTER.get(), id);
        this.printer = printer;
        this.box = box;
        this.data = data;
        addSlot(place(Printer.PAPER, 8, 26));
        addSlot(place(Printer.INK, 8, 48));
        addSlot(place(Printer.SCAN, 8, 80));
        for (int i = Printer.OUT; i < Printer.SIZE; i++) addSlot(place(i, OUT_X + (i - Printer.OUT) * 18, OUT_Y));
        addStandardInventorySlots(inv, 8, INV_Y);
        addDataSlots(data);
    }

    private Slot place(int index, int x, int y) {
        return new Slot(box, index, x, y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                if (printer != null) return printer.fits(index, stack);
                return switch (index) {   // Client: grobe Vorauswahl, der Server entscheidet
                    case Printer.PAPER -> Printer.isPaper(stack);
                    case Printer.INK -> PrintInk.color(stack) != null && PrintInk.color(stack) != net.minecraft.world.item.DyeColor.WHITE;
                    case Printer.SCAN -> stack.is(de.marcel1853.crazypc.core.init.ModItems.PRINTOUT.get());
                    default -> false;
                };
            }
        };
    }

    static void open(ServerPlayer player, Printer p) {
        boolean mine = p.owner().is(player.getUUID());
        ContainerData data = new ContainerData() {
            @Override
            public int get(int i) {
                return switch (i) {
                    case STATE -> p.state();
                    case MISSING -> p.missing();
                    case NUMBER -> p.number();
                    case FLAGS -> (p.faxes() ? 1 : 0) | (mine ? 2 : 0) | (p.plan() ? 4 : 0);
                    case WAITING -> p.waiting();
                    case MESSAGE -> p.message;
                    default -> p.ink.level[i - INKS];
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
        player.openMenu(new SimpleMenuProvider((id, inv, pl) -> new PrinterMenu(id, inv, p, p.box, data), p.getBlockState().getBlock().getName()));
    }

    public int state() {
        return data.get(STATE);
    }

    /** Fehlende Farbe oder −1. */
    public int missing() {
        return data.get(MISSING);
    }

    /** Seiten, für die der Tank dieser Farbe reicht. */
    public int ink(int color) {
        return data.get(INKS + color);
    }

    public int number() {
        return data.get(NUMBER);
    }

    public boolean faxes() {
        return (data.get(FLAGS) & 1) != 0;
    }

    /** Wartet als Nächstes ein Bauplan? */
    public boolean plan() {
        return (data.get(FLAGS) & 4) != 0;
    }

    public boolean mine() {
        return (data.get(FLAGS) & 2) != 0;
    }

    public int waiting() {
        return data.get(WAITING);
    }

    public int message() {
        return data.get(MESSAGE);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (printer == null) return false;
        if (id == FAXES) {
            if (!printer.owner().is(player.getUUID())) return false;
            printer.setFaxes(!printer.faxes());
            return true;
        }
        ItemStack page = box.getItem(Printer.SCAN);
        if (page.isEmpty()) return false;
        if (id == COPY) printer.message = printer.add(page, 1) ? Fax.COPIED : Fax.BUSY;
        else if (id >= SEND) printer.message = Fax.send(printer, id - SEND, page.copyWithCount(1));
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), copy = stack.copy();
        boolean moved = index < Printer.SIZE ? moveItemStackTo(stack, Printer.SIZE, slots.size(), true) : moveItemStackTo(stack, 0, Printer.OUT, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return box.stillValid(player);
    }
}
