package de.marcel1853.crazypc.machine;

import de.marcel1853.crazypc.conduit.PowerUser;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import de.marcel1853.crazypc.port.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import de.marcel1853.crazypc.port.ValueInput;
import de.marcel1853.crazypc.port.ValueOutput;
import de.marcel1853.crazypc.port.SimpleEnergyHandler;
import org.jspecify.annotations.Nullable;

import java.util.stream.IntStream;

/**
 * Gemeinsame Technik der Maschinen: eine oder mehrere Reihen ({@link MachineLane}), Strompuffer und Upgrades.
 * Nach dem passenden Rezept wird nur gesucht, wenn sich der Inhalt geändert hat. Fehlt Strom, bleibt der Fortschritt stehen.
 */
public class MachineBlockEntity extends de.marcel1853.crazypc.port.PortContainerBlockEntity implements WorldlyContainer, PowerUser {
    public static final int CAPACITY = 20_000, INPUT = 1_000;

    public final SimpleEnergyHandler energy = new SimpleEnergyHandler(CAPACITY, INPUT, 0) {
        @Override
        protected void onEnergyChanged(int previous) {
            if (level != null) level.blockEntityChanged(worldPosition);
        }
    };
    private NonNullList<ItemStack> items;
    private final MachineLane[] lanes;
    /** Inhalt hat sich geändert: Upgrades zählen, verteilen und Rezepte neu suchen. */
    private boolean changed = true;
    /** Eingänge gleichmäßig auf die Reihen verteilen. */
    private boolean split = true;
    private int speed, factory, eco;
    /** Verbrauch in FE je Tick im Augenblick und ob einer Reihe der Strom fehlt. */
    private int using;
    private boolean starved;
    /** So viele Ticks leuchtet und bewegt sie sich noch, wenn nur der Strom knapp ist; sonst flackert sie. */
    private static final int HOLD = 40;
    private int hold;
    /** Was gerade läuft; geht nur beim Start und bei Rezeptwechsel an den Client, der die Bewegung selbst weiterrechnet. */
    private @Nullable MachineLane shown;
    private @Nullable MachineRecipe shownRecipe;
    private int shownSpeed;
    public ItemStack showInput = ItemStack.EMPTY, showResult = ItemStack.EMPTY;
    private int showTime;
    private long showStart;

    /** Für das Fenster: Fortschritt je Reihe, Strom/10, Verbrauch, Strommangel und Verteilen. */
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            if (i < MachineMenu.LANES) return i < lanes.length ? lanes[i].shown() : -1;
            return switch (i - MachineMenu.LANES) {
                case 0 -> energy.getAmountAsInt() / 10;
                case 1 -> using;
                case 2 -> starved ? 1 : 0;
                default -> split ? 1 : 0;
            };
        }

        @Override
        public void set(int i, int value) {
        }

        @Override
        public int getCount() {
            return MachineMenu.DATA_COUNT;
        }
    };

    public MachineBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MACHINE.get(), pos, state);
        items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        lanes = new MachineLane[kind().maxLanes()];
        for (int i = 0; i < lanes.length; i++) lanes[i] = new MachineLane(kind(), i);
    }

    public MachineKind kind() {
        return ((MachineBlock) getBlockState().getBlock()).kind;
    }

    private int count(MachineUpgrade u) {
        if (!kind().upgrades.contains(u)) return 0;
        ItemStack s = items.get(kind().upgradeSlot(u));
        return u.is(s) ? Math.min(u.max(kind()), s.getCount()) : 0;
    }

    /** So viele Reihen sind gerade nutzbar. */
    private int laneCount() {
        return 1 + count(MachineUpgrade.FACTORY);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, MachineBlockEntity be) {
        if (!(level instanceof ServerLevel sl)) return;
        if (be.changed) be.refresh(sl);
        int cost = be.kind().usage(be.speed, be.factory, be.eco), using = 0;
        boolean run = false, ready = false, starved = false;
        MachineLane first = null;
        for (int i = 0, n = be.laneCount(); i < n; i++) {
            MachineLane lane = be.lanes[i];
            if (!lane.ready()) continue;
            ready = true;
            if (first == null) first = lane;
            using += cost;
            if (be.energy.getAmountAsInt() < cost) {
                starved = true;
                continue;
            }
            run = true;
            be.energy.set(be.energy.getAmountAsInt() - cost);
            if (lane.advance(be.items, be.speed)) be.setChanged();
        }
        be.using = ready ? using : cost;
        be.starved = starved;
        be.hold = run ? HOLD : ready ? Math.max(0, be.hold - 1) : 0;
        boolean on = be.hold > 0;
        BlockState now = state.setValue(MachineBlock.ON, on).setValue(MachineBlock.SPEED, be.speed > 0)
                .setValue(MachineBlock.FACTORY, be.factory > 0).setValue(MachineBlock.ECO, be.eco > 0);
        if (now != state) sl.setBlock(pos, now, Block.UPDATE_ALL);
        be.show(sl, on ? first : null);
    }

    /** Dem Client sagen, was sich bewegt. Gezeigt wird die erste Reihe, die arbeitet. */
    private void show(ServerLevel level, @Nullable MachineLane lane) {
        MachineRecipe r = lane == null ? null : lane.recipe;
        if (r == shownRecipe && lane == shown && shownSpeed == speed) return;
        shown = lane;
        shownRecipe = r;
        shownSpeed = speed;
        if (r != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    private void refresh(ServerLevel level) {
        changed = false;
        speed = count(MachineUpgrade.SPEED);
        factory = count(MachineUpgrade.FACTORY);
        eco = count(MachineUpgrade.ECO);
        int n = laneCount();
        for (int i = n; i < lanes.length; i++) empty(level, i);
        if (split && n > 1) {
            ItemStack[] in = new ItemStack[n], out = new ItemStack[n];
            for (int i = 0; i < n; i++) {
                in[i] = items.get(i * 2);
                out[i] = items.get(i * 2 + 1);
            }
            if (MachineSplit.spread(in, out, i -> lanes[i].work > 0, s -> MachineRecipes.unit(level, kind(), s), s -> MachineRecipes.result(level, kind(), s))) {
                for (int i = 0; i < n; i++) items.set(i * 2, in[i]);
                super.setChanged();
            }
        }
        for (int i = 0; i < n; i++) lanes[i].find(level, items);
    }

    /** Reihe fällt weg, weil ein Fabrik-Upgrade fehlt: Ihr Inhalt geht an den Spieler am Fenster, sonst fällt er heraus. */
    private void empty(ServerLevel level, int lane) {
        lanes[lane].clear();
        for (int slot = lane * 2; slot < lane * 2 + 2; slot++) {
            ItemStack s = items.get(slot);
            if (s.isEmpty()) continue;
            items.set(slot, ItemStack.EMPTY);
            super.setChanged();
            ServerPlayer player = level.players().stream().filter(p -> p.containerMenu instanceof MachineMenu m && m.belongsTo(this)).findFirst().orElse(null);
            if (player == null || !player.addItem(s)) Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1, worldPosition.getZ() + 0.5, s);
        }
    }

    void toggleSplit() {
        split = !split;
        setChanged();
    }

    /** Dauer eines Durchgangs in Ticks mit den eingesetzten Tempo-Upgrades. */
    private int duration(MachineRecipe r) {
        return Math.ceilDiv(r.time() * 2, 2 + speed);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        MachineRecipe r = shownRecipe;
        if (shown == null || r == null) return tag;
        var ops = registries.createSerializationContext(NbtOps.INSTANCE);
        ItemStack in = shown.inputs(items).stream().filter(s -> !s.isEmpty()).findFirst().orElse(ItemStack.EMPTY);
        if (!in.isEmpty()) de.marcel1853.crazypc.port.PortUtil.store(tag, "ShowInput", ItemStack.CODEC, ops, in.copyWithCount(1));
        de.marcel1853.crazypc.port.PortUtil.store(tag, "ShowResult", ItemStack.CODEC, ops, r.result().create().copyWithCount(1));
        tag.putInt("ShowTime", duration(r));
        tag.putInt("Progress", shown.work / (2 + speed));
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** Client: Fortschritt 0 bis 1 für die Bewegung; läuft ohne weitere Pakete von Durchgang zu Durchgang. */
    public float motion(float partialTicks) {
        if (level == null || showTime <= 0) return 0;
        return (Math.floorMod(level.getGameTime() - showStart, showTime) + partialTicks) / showTime;
    }

    /** Client: Dauer eines Durchgangs in Ticks. */
    public int motionTime() {
        return Math.max(1, showTime);
    }

    @Override
    public boolean powerOn() {
        return getBlockState().getValue(MachineBlock.ON);
    }

    @Override
    public double powerUse() {
        return using > 0 ? using : kind().usage;
    }

    /** Fortschritt der ersten Reihe in Ticks ohne Upgrades. */
    public int progress() {
        return lanes[0].work / 2;
    }

    @Override
    public void setChanged() {
        changed = true;
        super.setChanged();
    }

    public void openMenu(ServerPlayer player) {
        player.openMenu(this, buf -> buf.writeEnum(kind()));
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new MachineMenu(id, inventory, this, data, kind());
    }

    @Override
    protected Component getDefaultName() {
        return getBlockState().getBlock().getName();
    }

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
        return kind().size();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        boolean input = kind().hasLanes() ? slot < laneCount() * 2 && slot % 2 == 0 : slot < kind().inputs;
        return input && level != null && MachineRecipes.accepts(level, kind(), stack);
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return IntStream.range(0, kind().slots(laneCount())).toArray();
    }

    /** Komparator: nur die nutzbaren Plätze, ohne Upgrades. */
    int signal() {
        return AbstractContainerMenu.getRedstoneSignalFromContainer(new SimpleContainer(items.subList(0, kind().slots(laneCount())).toArray(ItemStack[]::new)));
    }

    /** In den Montageautomaten legen Trichter und Leitungen jede Zutat nur in einen Platz, damit für die anderen Platz bleibt. */
    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        if (!canPlaceItem(slot, stack)) return false;
        if (kind().hasLanes()) return true;
        for (int i = 0; i < kind().inputs; i++) {
            if (i != slot && ItemStack.isSameItemSameComponents(items.get(i), stack)) return false;
        }
        return true;
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return kind().hasLanes() ? slot % 2 == 1 && slot < laneCount() * 2 : slot == kind().inputs;
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        energy.serialize(out.child("Energy"));
        out.putInt("Split", split ? 1 : 0);
        for (int i = 0; i < lanes.length; i++) {
            if (lanes[i].work > 0) out.putInt("Work" + i, lanes[i].work);
        }
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(in, items);
        in.child("Energy").ifPresent(energy::deserialize);
        int progress = in.getIntOr("Progress", 0);                // bis 0.2.0 der gespeicherte Fortschritt, sonst vom Server für die Bewegung
        for (int i = 0; i < lanes.length; i++) {
            lanes[i].work = in.getIntOr("Work" + i, i == 0 ? progress * 2 : 0);
        }
        split = in.getIntOr("Split", 1) == 1;
        changed = true;
        showTime = in.getIntOr("ShowTime", 0);
        if (showTime > 0) {
            showInput = in.read("ShowInput", ItemStack.CODEC).orElse(ItemStack.EMPTY);
            showResult = in.read("ShowResult", ItemStack.CODEC).orElse(ItemStack.EMPTY);
            showStart = (level == null ? 0 : level.getGameTime()) - progress;
        }
    }
}
