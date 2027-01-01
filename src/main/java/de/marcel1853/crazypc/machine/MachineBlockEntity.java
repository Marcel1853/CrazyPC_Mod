package de.marcel1853.crazypc.machine;

import de.marcel1853.crazypc.conduit.PowerUser;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.core.init.ModRecipes;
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
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import de.marcel1853.crazypc.port.ValueInput;
import de.marcel1853.crazypc.port.ValueOutput;
import de.marcel1853.crazypc.port.SimpleEnergyHandler;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.stream.IntStream;

/**
 * Gemeinsame Technik der Maschinen: Eingangsplätze, ein Ausgang, Strompuffer und Fortschritt.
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
    private @Nullable MachineRecipe recipe;
    private boolean search = true;
    private int progress;
    /** So viele Ticks leuchtet und bewegt sie sich noch, wenn nur der Strom knapp ist; sonst flackert sie. */
    private static final int HOLD = 40;
    private int hold;
    /** Was gerade läuft; geht nur beim Start und bei Rezeptwechsel an den Client, der die Bewegung selbst weiterrechnet. */
    private @Nullable MachineRecipe shown;
    public ItemStack showInput = ItemStack.EMPTY, showResult = ItemStack.EMPTY;
    private int showTime;
    private long showStart;

    /** Für das Fenster: Fortschritt, Dauer, Strom/10. */
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return switch (i) {
                case 0 -> progress;
                case 1 -> recipe == null ? 0 : recipe.time();
                default -> energy.getAmountAsInt() / 10;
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
    }

    public MachineKind kind() {
        return ((MachineBlock) getBlockState().getBlock()).kind;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, MachineBlockEntity be) {
        if (!(level instanceof ServerLevel sl)) return;
        be.find(sl);
        boolean ready = be.recipe != null && be.fits(be.recipe), run = ready && be.energy.getAmountAsInt() >= be.kind().usage;
        if (run) {
            be.energy.set(be.energy.getAmountAsInt() - be.kind().usage);
            if (++be.progress >= be.recipe.time()) be.finish(be.recipe);
        }
        be.hold = run ? HOLD : ready ? Math.max(0, be.hold - 1) : 0;
        boolean on = be.hold > 0;
        if (state.getValue(MachineBlock.ON) != on) sl.setBlock(pos, state.setValue(MachineBlock.ON, on), Block.UPDATE_ALL);
        MachineRecipe now = on ? be.recipe : null;
        if (now != be.shown) {
            be.shown = now;
            if (now != null) sl.sendBlockUpdated(pos, be.getBlockState(), be.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        if (shown == null) return tag;
        var ops = registries.createSerializationContext(NbtOps.INSTANCE);
        ItemStack in = inputs().stream().filter(s -> !s.isEmpty()).findFirst().orElse(ItemStack.EMPTY);
        if (!in.isEmpty()) de.marcel1853.crazypc.port.PortUtil.store(tag, "ShowInput", ItemStack.CODEC, ops, in.copyWithCount(1));
        de.marcel1853.crazypc.port.PortUtil.store(tag, "ShowResult", ItemStack.CODEC, ops, shown.result().create().copyWithCount(1));
        tag.putInt("ShowTime", shown.time());
        tag.putInt("Progress", progress);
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

    private void find(ServerLevel level) {
        if (!search) return;
        search = false;
        MachineRecipe old = recipe;
        recipe = isInputEmpty() ? null : level.getRecipeManager()
                .getRecipeFor(ModRecipes.TYPES.get(kind()).get(), new MachineInput(inputs()), level).map(RecipeHolder::value).orElse(null);
        // Nach dem Laden der Welt ist old leer, der gespeicherte Fortschritt gilt dann weiter
        if (recipe == null || old != null && old != recipe) progress = 0;
    }

    private List<ItemStack> inputs() {
        return items.subList(0, kind().inputs);
    }

    private boolean isInputEmpty() {
        for (ItemStack s : inputs()) if (!s.isEmpty()) return false;
        return true;
    }

    private boolean fits(MachineRecipe r) {
        ItemStack out = items.get(kind().inputs), add = r.result().create();
        return out.isEmpty() || ItemStack.isSameItemSameComponents(out, add) && out.getCount() + add.getCount() <= out.getMaxStackSize();
    }

    private void finish(MachineRecipe r) {
        r.consume(inputs());
        int slot = kind().inputs;
        ItemStack add = r.result().create();
        if (items.get(slot).isEmpty()) items.set(slot, add);
        else items.get(slot).grow(add.getCount());
        progress = 0;
        setChanged();
    }

    @Override
    public boolean powerOn() {
        return getBlockState().getValue(MachineBlock.ON);
    }

    @Override
    public double powerUse() {
        return kind().usage;
    }

    public int progress() {
        return progress;
    }

    @Override
    public void setChanged() {
        search = true;
        super.setChanged();
    }

    public void openMenu(ServerPlayer player) {
        player.openMenu(this, buf -> buf.writeEnum(kind()));
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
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
        return kind().inputs + 1;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot < kind().inputs && level != null && MachineRecipes.accepts(level, kind(), stack);
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return IntStream.range(0, getContainerSize()).toArray();
    }

    /** Trichter und Leitungen legen jede Zutat nur in einen Platz, damit für die anderen Zutaten Platz bleibt. */
    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        if (!canPlaceItem(slot, stack)) return false;
        for (int i = 0; i < kind().inputs; i++) {
            if (i != slot && ItemStack.isSameItemSameComponents(items.get(i), stack)) return false;
        }
        return true;
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot == kind().inputs;
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        energy.serialize(out.child("Energy"));
        out.putInt("Progress", progress);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(in, items);
        in.child("Energy").ifPresent(energy::deserialize);
        progress = in.getIntOr("Progress", 0);
        search = true;
        showTime = in.getIntOr("ShowTime", 0);
        if (showTime > 0) {
            showInput = in.read("ShowInput", ItemStack.CODEC).orElse(ItemStack.EMPTY);
            showResult = in.read("ShowResult", ItemStack.CODEC).orElse(ItemStack.EMPTY);
            showStart = (level == null ? 0 : level.getGameTime()) - progress;
        }
    }
}
