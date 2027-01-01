package de.marcel1853.crazypc.block;

import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.menu.GeneratorMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import de.marcel1853.crazypc.port.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import de.marcel1853.crazypc.port.ValueInput;
import de.marcel1853.crazypc.port.ValueOutput;
import net.minecraft.world.phys.Vec3;
import de.marcel1853.crazypc.port.Capabilities;
import de.marcel1853.crazypc.port.EnergyHandler;
import de.marcel1853.crazypc.port.SimpleEnergyHandler;
import de.marcel1853.crazypc.port.Transaction;

import java.util.Optional;

/**
 * Kohlegenerator: verbrennt alles, was im Ofen brennt (gleiche Brenndauer), und erzeugt {@link #RATE} FE/t.
 * Ist der Puffer voll, pausiert er, ohne Brennstoff zu verschwenden. Gibt Strom an alle Nachbarn ab und lässt
 * sich vom Stromkabel anzapfen.
 */
public class GeneratorBlockEntity extends de.marcel1853.crazypc.port.PortContainerBlockEntity implements WorldlyContainer {
    public static final int RATE = 40, CAPACITY = 50_000, OUTPUT = 1_000;
    /** So viele Ticks bleibt er bei vollem Puffer noch an. Sonst flackert er, wenn ein Gerät daneben ständig ein wenig Strom zieht. */
    public static final int HOLD = 60;
    private static final int[] SLOTS = {0};

    public final SimpleEnergyHandler energy = new SimpleEnergyHandler(CAPACITY, 0, OUTPUT) {
        @Override
        protected void onEnergyChanged(int previous) {
            setChanged();
        }
    };
    private NonNullList<ItemStack> items = NonNullList.withSize(1, ItemStack.EMPTY);
    private int burn, burnTotal, hold;

    /** Für das Fenster: Restbrenndauer, Gesamtdauer, Strom/10, Puffer/10, läuft. */
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return switch (i) {
                case 0 -> burn;
                case 1 -> burnTotal;
                case 2 -> energy.getAmountAsInt() / 10;
                case 3 -> CAPACITY / 10;
                default -> hold > 0 ? 1 : 0;
            };
        }

        @Override
        public void set(int i, int value) {
        }

        @Override
        public int getCount() {
            return GeneratorMenu.DATA_COUNT;
        }
    };

    public GeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GENERATOR.get(), pos, state);
    }

    public static boolean isFuel(ItemStack stack) {
        return stack.getBurnTime(RecipeType.SMELTING) > 0;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, GeneratorBlockEntity be) {
        if (!(level instanceof ServerLevel sl)) return;
        boolean room = be.energy.getAmountAsInt() + RATE <= CAPACITY;
        if (room && be.burn <= 0) be.ignite(sl);
        boolean lit = room && be.burn > 0;
        if (lit) {
            be.burn--;
            be.energy.set(be.energy.getAmountAsInt() + RATE);
        }
        be.hold = lit ? HOLD : room ? 0 : Math.max(0, be.hold - 1);   // ohne Brennstoff geht er sofort aus
        be.push(sl);
        boolean on = be.hold > 0;
        if (state.getValue(GeneratorBlock.ON) != on) {
            sl.setBlock(pos, state.setValue(GeneratorBlock.ON, on), Block.UPDATE_ALL);
        }
    }

    /** Nächstes Stück Brennstoff anzünden (wie der Ofen, inkl. Rückgabe z. B. leerer Eimer). */
    private void ignite(ServerLevel level) {
        ItemStack fuel = items.get(0);
        if (fuel.isEmpty()) return;
        int duration = fuel.getBurnTime(RecipeType.SMELTING);
        if (duration <= 0) return;
        burn = burnTotal = duration;
        ItemStack remainder = fuel.getCraftingRemainingItem();
        fuel.shrink(1);
        if (!remainder.isEmpty()) {
            if (fuel.isEmpty()) items.set(0, remainder);
            else Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY() + 1, worldPosition.getZ(), remainder);
        }
        setChanged();
    }

    /** Strom an angrenzende Geräte abgeben (höchstens {@link #OUTPUT} FE/t insgesamt). */
    private void push(ServerLevel level) {
        int left = Math.min(OUTPUT, energy.getAmountAsInt());
        for (Direction d : Direction.values()) {
            if (left <= 0) break;
            EnergyHandler target = Capabilities.find(level, Capabilities.Energy.BLOCK, worldPosition.relative(d), d.getOpposite());
            if (target == null || target == energy) continue;
            try (Transaction tx = Transaction.openRoot()) {
                int put = target.insert(left, tx);
                if (put > 0) {
                    tx.commit();
                    left -= put;
                    energy.set(energy.getAmountAsInt() - put);
                }
            }
        }
    }

    public boolean isBurning() {
        return burn > 0;
    }

    public void openMenu(ServerPlayer player) {
        player.openMenu(this, buf -> buf.writeBlockPos(worldPosition));
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new GeneratorMenu(id, inventory, this, data, worldPosition);
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block.crazypc.generator");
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
        return 1;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return isFuel(stack);
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        return isFuel(stack);
    }

    /** Trichter darunter holen nur Reste heraus (z. B. leere Eimer), keinen Brennstoff. */
    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return !isFuel(stack);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        energy.serialize(out.child("Energy"));
        out.putInt("Burn", burn);
        out.putInt("BurnTotal", burnTotal);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(in, items);
        in.child("Energy").ifPresent(energy::deserialize);
        burn = in.getIntOr("Burn", 0);
        burnTotal = in.getIntOr("BurnTotal", 0);
    }
}
