package de.marcel1853.crazypc.print;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.core.init.ModItems;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.station.StationBlockEntity;
import de.marcel1853.crazypc.world.ItemPlace;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Drucker und Faxgerät: druckt Seiten aus Papier und Tinte, kopiert vorhandene Ausdrucke und tauscht sie mit anderen
 * Druckern aus ({@link Fax}). Aufträge warten in einer Schlange, bis Papier, Tinte und Platz da sind.
 */
public class Printer extends StationBlockEntity implements ItemPlace {
    public static final int PAPER = 0, INK = 1, SCAN = 2, OUT = 3, SIZE = 9;
    public static final int MAX_JOBS = 8, MAX_COPIES = 16, PAGES_PER_INK = 8;
    private static final int PRINT_TICKS = 40;
    /** Zustand für Fenster und Lua. */
    public static final int IDLE = 0, PRINTING = 1, NO_PAPER = 2, NO_INK = 3, FULL = 4;
    static final String[] STATES = {"idle", "printing", "no_paper", "no_ink", "full"};

    /** Pipes füllen Papier und Tinte nach und holen nur fertige Ausdrucke. */
    public final class Box extends SimpleContainer implements WorldlyContainer {
        private static final int[] ALL = IntStream.range(0, SIZE).toArray();

        Box() {
            super(SIZE);
        }

        @Override
        public void setChanged() {
            super.setChanged();
            Printer.this.setChanged();
        }

        @Override
        public boolean stillValid(Player player) {
            return !isRemoved() && player.distanceToSqr(Vec3.atCenterOf(worldPosition)) <= 64;
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack s) {
            return fits(slot, s);
        }

        @Override
        public int[] getSlotsForFace(Direction side) {
            return ALL;
        }

        @Override
        public boolean canPlaceItemThroughFace(int slot, ItemStack s, Direction side) {
            return slot != SCAN && fits(slot, s);
        }

        @Override
        public boolean canTakeItemThroughFace(int slot, ItemStack s, Direction side) {
            return slot >= OUT;
        }
    }

    public final Box box = new Box();
    private final ResourceHandler<ItemResource> items = new WorldlyContainerWrapper(box, Direction.DOWN);
    /** Wartende Ausdrucke; die Stückzahl ist die Zahl der Kopien. */
    private final List<ItemStack> jobs = new ArrayList<>();
    private int ink, progress, number = -1;
    private boolean faxes = true;
    /** Ergebnis der letzten Aktion im Fenster (siehe Fax). */
    int message;

    public Printer(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PRINTER.get(), "printer", pos, state);
    }

    static boolean fits(int slot, ItemStack s) {
        return switch (slot) {
            case PAPER -> s.is(Items.PAPER);
            case INK -> s.is(Tags.Items.DYES) || s.is(Items.INK_SAC) || s.is(Items.GLOW_INK_SAC);
            case SCAN -> s.is(ModItems.PRINTOUT.get());
            default -> false;
        };
    }

    @Override
    public ResourceHandler<ItemResource> items() {
        return items;
    }

    // ------------------------------------------------------------------ Zustand

    public int number() {
        return number;
    }

    public int ink() {
        return ink;
    }

    public boolean faxes() {
        return faxes;
    }

    void setFaxes(boolean on) {
        faxes = on;
        setChanged();
    }

    public int paper() {
        return box.getItem(PAPER).getCount();
    }

    /** Seiten, die noch gedruckt werden. */
    public int waiting() {
        int n = 0;
        for (ItemStack j : jobs) n += j.getCount();
        return n;
    }

    public int state() {
        if (progress > 0) return PRINTING;
        if (jobs.isEmpty()) return IDLE;
        if (box.getItem(PAPER).isEmpty()) return NO_PAPER;
        if (ink == 0 && box.getItem(INK).isEmpty()) return NO_INK;
        return target(jobs.getFirst()) < 0 ? FULL : PRINTING;
    }

    boolean hasRoom(int pages) {
        return jobs.size() + pages <= MAX_JOBS;
    }

    /** Reiht einen Ausdruck ein; false = Schlange voll. */
    boolean add(ItemStack page, int copies) {
        if (!hasRoom(1)) return false;
        jobs.add(page.copyWithCount(Math.clamp(copies, 1, MAX_COPIES)));
        setChanged();
        return true;
    }

    /** Ein Fax ist da: einreihen und melden. */
    void receive(ItemStack page, int from) {
        add(page, 1);
        level.playSound(null, worldPosition, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 0.6f, 1.6f);
        event("fax", (double) from, page.getHoverName().getString());
    }

    // ------------------------------------------------------------------ Drucken

    @Override
    protected void tick() {
        ServerLevel level = server();
        if (number < 0 || level.getGameTime() % 20 == 0) number = Fax.PRINTERS.register(this, number);
        if (progress > 0) {
            if (progress % 8 == 0) level.playSound(null, worldPosition, SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.BLOCKS, 0.3f, 1.4f + progress % 16 * 0.02f);
            if (--progress == 0) finish();
            return;
        }
        boolean go = !jobs.isEmpty() && state() == PRINTING;
        setLamp(go);
        if (!go) return;
        if (ink == 0) {
            box.removeItem(INK, 1);
            ink = PAGES_PER_INK;
        }
        ink--;
        box.removeItem(PAPER, 1);
        progress = PRINT_TICKS;
        setChanged();
    }

    private void finish() {
        if (jobs.isEmpty()) return;
        ItemStack job = jobs.getFirst();
        int slot = target(job);
        if (slot < 0) {   // inzwischen ist kein Platz mehr: das Blatt fällt heraus
            Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1, worldPosition.getZ() + 0.5, job.copyWithCount(1));
        } else if (box.getItem(slot).isEmpty()) {
            box.setItem(slot, job.copyWithCount(1));
        } else {
            box.getItem(slot).grow(1);
        }
        job.shrink(1);
        if (job.isEmpty()) jobs.removeFirst();
        box.setChanged();
        if (jobs.isEmpty()) event("printed");
    }

    private int target(ItemStack page) {
        int free = -1;
        for (int i = OUT; i < SIZE; i++) {
            ItemStack s = box.getItem(i);
            if (s.isEmpty()) free = free < 0 ? i : free;
            else if (ItemStack.isSameItemSameComponents(s, page) && s.getCount() < s.getMaxStackSize()) return i;
        }
        return free;
    }

    // ------------------------------------------------------------------ Anschlüsse

    @Override
    protected void use(ServerPlayer player) {
        message = 0;
        PrinterMenu.open(player, this);
    }

    @Override
    public LuaTable createMethods(Computer c, String side) {
        return PrinterMethods.create(this, c);
    }

    ServerLevel world() {
        return server();
    }

    @Override
    public double busPower() {
        return progress > 0 ? 8 : 1;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null) Containers.dropContents(level, pos, box);
        super.preRemoveSideEffects(pos, state);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, box.getItems());
        out.store("Jobs", ItemStack.CODEC.listOf(), List.copyOf(jobs));
        out.putInt("Ink", ink);
        out.putInt("Progress", progress);
        out.putInt("Number", number);
        out.putBoolean("Faxes", faxes);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        box.getItems().clear();
        ContainerHelper.loadAllItems(in, box.getItems());
        jobs.clear();
        in.read("Jobs", ItemStack.CODEC.listOf()).ifPresent(jobs::addAll);
        ink = in.getIntOr("Ink", 0);
        progress = in.getIntOr("Progress", 0);
        number = in.getIntOr("Number", -1);
        faxes = in.getBooleanOr("Faxes", true);
    }
}
