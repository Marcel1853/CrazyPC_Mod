package de.marcel1853.crazypc.smelter;

import de.marcel1853.crazypc.block.Fuel;
import de.marcel1853.crazypc.core.PowerGate;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.machine.MachineSplit;
import de.marcel1853.crazypc.machine.MachineUpgrade;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import de.marcel1853.crazypc.port.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import de.marcel1853.crazypc.port.ValueInput;
import de.marcel1853.crazypc.port.ValueOutput;
import de.marcel1853.crazypc.port.SimpleEnergyHandler;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.stream.IntStream;

/**
 * Ofenkern: setzt den Ofen zusammen, hält Inhalt, Hitze und Strom oder Brennstoff und lässt alle Reihen gleichzeitig schmelzen.
 * Stufe 1 schmilzt, solange Brennstoff da ist. Die Stufen 2 und 3 müssen erst aufheizen und kühlen bei Leerlauf langsam ab.
 */
public class SmelterBlockEntity extends de.marcel1853.crazypc.port.PortContainerBlockEntity implements WorldlyContainer {
    /** Erst unter dieser Hitze muss ein elektrischer Ofen wieder ganz aufheizen. */
    private static final double COLD = 0.8;
    /** So viele Ticks leuchtet er in kurzen Pausen weiter, sonst flackert er. */
    private static final int HOLD = 40;

    public final SimpleEnergyHandler energy = new SimpleEnergyHandler(SmelterTier.CAPACITY, SmelterTier.INPUT, 0) {
        @Override
        protected void onEnergyChanged(int previous) {
            if (level != null) level.blockEntityChanged(worldPosition);
        }
    };
    public final SmelterPeripheral peripheral = new SmelterPeripheral(this);
    private final PowerGate gate = new PowerGate();
    final SmelterFire fire = new SmelterFire();
    private final WasteHeat waste = new WasteHeat(this);
    private final SmelterRow[] rows;
    private NonNullList<ItemStack> items;
    private SmelterStatus status = SmelterStatus.INCOMPLETE;
    private RedstoneMode mode = RedstoneMode.STOP;
    private final SmelterFrame frame = new SmelterFrame(this);
    /** Inhalt hat sich geändert: Upgrades zählen, verteilen und Rezepte neu suchen. */
    private boolean changed = true;
    private boolean split = true, enabled = true, signal, hot;
    private int speed, eco, fuelSaver, insulation;
    private int using, hold, ticks;
    /** 0 = kalt, 1 = volle Hitze. */
    double heat;
    private float experience;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            if (i < SmelterTier.MAX_ROWS) return i < rows.length ? rows[i].shown() : -1;
            return switch (i - SmelterTier.MAX_ROWS) {
                case SmelterMenu.ENERGY -> energy.getAmountAsInt() / 10;
                case SmelterMenu.USING -> using;
                case SmelterMenu.HEAT -> (int) (heat * 1000);
                case SmelterMenu.BURN -> fire.shown();
                case SmelterMenu.STATUS -> status.ordinal();
                case SmelterMenu.MODE -> mode.ordinal();
                default -> (split ? 1 : 0) | (enabled ? 2 : 0);
            };
        }

        @Override
        public void set(int i, int value) {
        }

        @Override
        public int getCount() {
            return SmelterMenu.DATA_COUNT;
        }
    };

    public SmelterBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SMELTER.get(), pos, state);
        items = NonNullList.withSize(tier().size(), ItemStack.EMPTY);
        rows = new SmelterRow[tier().rows];
        for (int i = 0; i < rows.length; i++) rows[i] = new SmelterRow(tier(), i);
    }

    public SmelterTier tier() {
        return ((SmelterBlock) getBlockState().getBlock()).tier;
    }

    public boolean formed() {
        return getBlockState().getValue(SmelterBlock.CELL) != 0;
    }

    // ------------------------------------------------------------------ Betrieb

    /** Redstone wirkt am Anschluss und am Ofenkern. */
    void readSignal() {
        if (level != null) signal = level.hasNeighborSignal(worldPosition) || frame.port() != null && level.hasNeighborSignal(frame.port());
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SmelterBlockEntity be) {
        if (level instanceof ServerLevel sl) be.tick(sl);
    }

    private void tick(ServerLevel level) {
        if (ticks++ % 10 == 0 || frame.broken()) {
            frame.inspect(level, hold > 0);
            readSignal();
        }
        if (!formed()) {
            hold = 0;
            using = 0;
            show(SmelterStatus.INCOMPLETE);
            cool(1.0 / tier().cool);
            return;
        }
        if (changed) refresh(level);
        int ready = 0;
        boolean full = false, ran = false;
        for (SmelterRow r : rows) {
            if (r.ready()) ready++;
            full |= r.blocked();
        }
        using = 0;
        if (!enabled) show(SmelterStatus.OFF);
        else if (!mode.allows(signal)) show(SmelterStatus.REDSTONE);
        else if (ready == 0) show(full ? SmelterStatus.FULL : SmelterStatus.IDLE);
        else ran = tier().burns() ? burn(level, ready) : heat(ready);
        if (!ran) cool(1.0 / (tier().cool * (1 + insulation)));
        boolean pause = enabled && mode.allows(signal) && status != SmelterStatus.NO_FUEL;
        hold = ran ? HOLD : pause ? Math.max(0, hold - 1) : 0;
        if (hold > 0 != getBlockState().getValue(SmelterBlock.ON)) frame.light(level, hold > 0);
        if (ticks % 100 == 0) level.blockEntityChanged(worldPosition);
    }

    /** Stufe 1: schmilzt sofort, solange das Feuer brennt. */
    private boolean burn(ServerLevel level, int ready) {
        boolean lit = fire.burn(level, this, ready, speed, fuelSaver);
        show(lit ? SmelterStatus.WORKING : SmelterStatus.NO_FUEL);
        if (!lit) return false;
        heat = Math.min(1, heat + 1.0 / tier().warm);
        smelt();
        return true;
    }

    /** Stufen 2 und 3: erst aufheizen, dann arbeiten; fehlt ein wenig Hitze, heizt er nebenbei nach. */
    private boolean heat(int ready) {
        int cost = (heat < 1 ? tier().heating(eco) : 0) + (hot ? ready * tier().rowUse(speed, eco) : 0);
        using = cost;
        if (!gate.ready(energy.getAmountAsInt(), cost, SmelterTier.CAPACITY)) {
            show(SmelterStatus.NO_POWER);
            return false;
        }
        energy.set(energy.getAmountAsInt() - cost);
        boolean was = hot;
        heat = Math.min(1, heat + (1 + insulation / 2.0) / tier().warm);
        if (heat >= 1) hot = true;
        show(was ? SmelterStatus.WORKING : SmelterStatus.HEATING);
        if (was) smelt();
        return true;
    }

    private void smelt() {
        boolean done = false;
        for (SmelterRow r : rows) {
            if (!r.ready() || !r.advance(items, speed)) continue;
            experience += r.experience();
            done = true;
        }
        if (done) setChanged();
    }

    void cool(double by) {
        heat = Math.max(0, heat - by);
        if (heat < COLD) hot = false;
    }

    /** Ein Wärmegenerator nebenan möchte so viel FE aus der Hitze; liefert, was er bekommt. */
    public int drawHeat(long now, int want) {
        return waste.draw(now, want);
    }

    /** So viel FE je Tick gibt er gerade an Wärmegeneratoren her. */
    public int wasteHeat() {
        return waste.rate();
    }

    private void show(SmelterStatus s) {
        if (s == status) return;
        status = s;
        peripheral.event(s);
    }

    private void refresh(ServerLevel level) {
        changed = false;
        speed = count(MachineUpgrade.SPEED);
        eco = count(MachineUpgrade.ECO);
        fuelSaver = count(MachineUpgrade.FUEL);
        insulation = count(MachineUpgrade.INSULATION);
        if (split) {
            ItemStack[] in = new ItemStack[rows.length], out = new ItemStack[rows.length];
            for (int i = 0; i < in.length; i++) {
                in[i] = items.get(i * 2);
                out[i] = items.get(i * 2 + 1);
            }
            if (MachineSplit.spread(in, out, i -> rows[i].work > 0, s -> 1, s -> SmelterRecipes.result(level, tier(), s))) {
                for (int i = 0; i < in.length; i++) items.set(i * 2, in[i]);
                super.setChanged();
            }
        }
        for (SmelterRow r : rows) r.find(level, items);
    }

    int count(MachineUpgrade u) {
        if (!tier().upgrades.contains(u)) return 0;
        ItemStack s = items.get(tier().upgradeSlot(u));
        return u.is(s) ? Math.min(MachineUpgrade.MAX, s.getCount()) : 0;
    }

    @Override
    public void setChanged() {
        changed = true;
        super.setChanged();
        BlockPos port = frame.port();
        if (level != null && port != null) level.updateNeighbourForOutputSignal(port, level.getBlockState(port).getBlock());
    }

    // ------------------------------------------------------------------ Bedienung und Abfragen

    void press(int button) {
        switch (button) {
            case SmelterMenu.SPLIT -> split = !split;
            case SmelterMenu.POWER -> enabled = !enabled;
            default -> mode = RedstoneMode.values()[(mode.ordinal() + 1) % RedstoneMode.values().length];
        }
        setChanged();
    }

    void setEnabled(boolean on) {
        enabled = on;
        setChanged();
    }

    void setMode(RedstoneMode m) {
        mode = m;
        setChanged();
    }

    boolean enabled() { return enabled; }

    RedstoneMode mode() { return mode; }

    public SmelterStatus status() { return status; }

    public int using() { return using; }

    public int temperature() { return tier().temperature(heat); }

    double progress(int row) { return rows[row].progress(); }

    /** So viele Ticks brennt das Feuer noch, wenn eine Reihe ohne Upgrades läuft. */
    int burning() {
        return fire.ticks();
    }

    /** Nur für Tests: sofort auf voller Hitze. */
    public void setHot() {
        heat = 1;
        hot = true;
    }

    int comparator() {
        return AbstractContainerMenu.getRedstoneSignalFromContainer(new SimpleContainer(items.subList(0, rows.length * 2).toArray(ItemStack[]::new)));
    }

    /** Erfahrung für alles, was seit dem letzten Mal fertig wurde. */
    void payExperience(ServerLevel level, double x, double y, double z) {
        int whole = (int) experience;
        if (level.getRandom().nextFloat() < experience - whole) whole++;
        experience = 0;
        if (whole > 0) ExperienceOrb.award(level, new net.minecraft.world.phys.Vec3(x, y, z), whole);
    }

    public void openMenu(ServerPlayer player) {
        player.openMenu(this, buf -> buf.writeEnum(tier()));
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new SmelterMenu(id, inventory, this, data, tier());
    }

    @Override
    public boolean stillValid(Player player) {
        return super.stillValid(player) && formed();
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("container.crazypc.smelter", tier().number());
    }

    // ------------------------------------------------------------------ Plätze

    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    public int getContainerSize() {
        return tier().size();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == tier().fuelSlot()) return Fuel.is(stack);
        return slot < rows.length * 2 && slot % 2 == 0 && level != null && SmelterRecipes.accepts(level, tier(), stack);
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return formed() ? IntStream.range(0, tier().firstUpgrade()).toArray() : new int[0];
    }

    /** Was sich schmelzen lässt, kommt aus Leitungen nie in den Brennstoffplatz (Baumstämme werden Holzkohle). */
    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return canPlaceItem(slot, stack) && (slot != tier().fuelSlot() || level == null || !SmelterRecipes.accepts(level, tier(), stack));
    }

    /** Fertiges und leere Eimer aus dem Brennstoffplatz. */
    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot == tier().fuelSlot() ? !Fuel.is(stack) : slot < rows.length * 2 && slot % 2 == 1;
    }

    // ------------------------------------------------------------------ Speichern

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        energy.serialize(out.child("Energy"));
        peripheral.save(out);
        out.putDouble("Heat", heat);
        out.putInt("Hot", hot ? 1 : 0);
        fire.save(out);
        out.putDouble("Experience", experience);
        out.putInt("Mode", mode.ordinal());
        out.putInt("Switches", (split ? 1 : 0) | (enabled ? 2 : 0));
        out.putIntArray("Work", Arrays.stream(rows).mapToInt(r -> r.work).toArray());
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items = NonNullList.withSize(tier().size(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(in, items);
        in.child("Energy").ifPresent(energy::deserialize);
        peripheral.load(in);
        heat = in.getDoubleOr("Heat", 0);
        hot = in.getIntOr("Hot", 0) == 1;
        fire.load(in);
        experience = (float) in.getDoubleOr("Experience", 0);
        mode = RedstoneMode.values()[Math.clamp(in.getIntOr("Mode", 0), 0, RedstoneMode.values().length - 1)];
        int switches = in.getIntOr("Switches", 3);
        split = (switches & 1) != 0;
        enabled = (switches & 2) != 0;
        int[] work = in.getIntArray("Work").orElse(new int[0]);
        for (int i = 0; i < Math.min(work.length, rows.length); i++) rows[i].work = work[i];
        changed = true;
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        peripheral.clear();
    }
}
