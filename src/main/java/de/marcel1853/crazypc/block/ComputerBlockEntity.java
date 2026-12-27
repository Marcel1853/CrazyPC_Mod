package de.marcel1853.crazypc.block;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.PartKind;
import de.marcel1853.crazypc.conduit.CoolingLoops;
import de.marcel1853.crazypc.conduit.WiredNetworks;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.security.NetOwner;
import de.marcel1853.crazypc.menu.ComputerMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;
import org.jspecify.annotations.Nullable;

/** Der Computerblock: ein Gehäuse mit genau einer {@link ComputerUnit}, eigenem Strompuffer und Bildschirm. */
public class ComputerBlockEntity extends BlockEntity implements MenuProvider, ComputerUnit.Owner,
        WiredNetworks.ComputerContainer, CoolingLoops.WaterCooled {
    public static final int SLOT_CPU = ComputerUnit.SLOT_CPU, SLOT_RAM1 = ComputerUnit.SLOT_RAM1, SLOT_RAM2 = ComputerUnit.SLOT_RAM2,
            SLOT_STORAGE = ComputerUnit.SLOT_STORAGE, SLOT_COOL1 = ComputerUnit.SLOT_COOL1, SLOT_COOL2 = ComputerUnit.SLOT_COOL2,
            SLOT_GPU = ComputerUnit.SLOT_GPU;
    public static final int SLOTS = ComputerUnit.COMPUTER_SLOTS;
    public static final int ENERGY_CAPACITY = 50_000;

    /** Strompuffer; beim Roboter wächst er mit Akku-Modulen. */
    public final class Buffer extends SimpleEnergyHandler {
        Buffer(int capacity) {
            super(capacity, 2_000, 0);
        }

        @Override
        protected void onEnergyChanged(int previousAmount) {
            setChanged();
        }

        public void resize(int size) {
            capacity = size;
            if (energy > size) set(size);
        }
    }

    public final Buffer energy;
    private ComputerUnit unit = new ComputerUnit(this, -1, SLOTS);
    private final NetOwner netOwner = new NetOwner(this::setChanged);

    @Override
    public NetOwner ownership() {
        return netOwner;
    }

    public ComputerBlockEntity(BlockPos pos, BlockState state) {
        this(ModBlockEntities.COMPUTER.get(), pos, state, ENERGY_CAPACITY);
    }

    protected ComputerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int capacity) {
        super(type, pos, state);
        energy = new Buffer(capacity);
    }

    /** Übernimmt Computer, Strom und Besitzer eines Blocks, der gleich verschwindet. Der alte bleibt leer zurück. */
    protected void takeOver(ComputerBlockEntity old) {
        unit = old.unit;
        old.unit = new ComputerUnit(old, -1, SLOTS);
        netOwner.takeOver(old.netOwner);
        energy.resize(old.energyCapacity());
        energy.set(old.energy.getAmountAsInt());
        old.energy.set(0);
        unit.moveTo(this);
    }

    public ComputerUnit unit() {
        return unit;
    }

    public Computer getComputer() {
        return unit.getComputer();
    }

    public SimpleContainer getParts() {
        return unit.getParts();
    }

    public int getComputerId() {
        return unit.getComputerId();
    }

    public @Nullable String getLabel() {
        return unit.getLabel();
    }

    public double getTemperature() {
        return unit.getTemperature();
    }

    public int getEnergyStored() {
        return unit.getEnergyStored();
    }

    public double getEnergyUsage() {
        return unit.getEnergyUsage();
    }

    public Direction getFacing() {
        BlockState s = getBlockState();
        return s.hasProperty(ComputerBlock.FACING) ? s.getValue(ComputerBlock.FACING) : Direction.NORTH;
    }

    public static boolean isValidPart(int slot, ItemStack stack) {
        return PartSlots.isValidPart(slot, SLOTS, stack);
    }

    public void openTerminal(ServerPlayer player) {
        unit.openTerminal(player);
    }

    public void openTyping(ServerPlayer player) {
        unit.openTyping(player);
    }

    public int getRedstoneOutput(Direction towards) {
        return unit.getRedstoneOutput(towards);
    }

    // ==================================================================
    // ComputerUnit.Owner
    // ==================================================================

    @Override
    public @Nullable Level ownerLevel() {
        return level;
    }

    @Override
    public BlockPos ownerPos() {
        return worldPosition;
    }

    @Override
    public Direction ownerFacing() {
        return getFacing();
    }

    @Override
    public SimpleEnergyHandler energy() {
        return energy;
    }

    @Override
    public int energyCapacity() {
        return (int) energy.getCapacityAsLong();
    }

    @Override
    public void markDirty() {
        setChanged();
    }

    @Override
    public void onRunningChanged(ComputerUnit u, boolean on) {
        BlockState bs = getBlockState();
        if (level != null && bs.hasProperty(ComputerBlock.ON) && bs.getValue(ComputerBlock.ON) != on) {
            level.setBlock(worldPosition, bs.setValue(ComputerBlock.ON, on), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public void notifyRedstone() {
        if (level == null) return;
        Block block = getBlockState().getBlock();
        level.updateNeighborsAt(worldPosition, block, null);
        for (Direction d : Direction.values()) level.updateNeighborsAt(worldPosition.relative(d), block, null);
    }

    @Override
    public boolean hasSides() {
        return true;
    }

    @Override
    public java.util.List<Computer> networkComputers() {
        return java.util.List.of(unit.getComputer());
    }

    @Override
    public boolean creative() {
        return getBlockState().getBlock() instanceof ComputerBlock b && b.kind == ComputerBlock.Kind.CREATIVE;
    }

    /** Frisch gesetzter Kreativ-Computer: alle Teile, alle Oberflächen, voller Strompuffer. */
    private void equip() {
        PartKind[] kinds = {PartKind.CREATIVE_CPU, PartKind.CREATIVE_RAM, PartKind.CREATIVE_RAM, PartKind.CREATIVE_STORAGE,
                PartKind.CREATIVE_COOLER, PartKind.CREATIVE_COOLER, PartKind.CREATIVE_GPU, PartKind.CREATIVE_SOUND_CARD};
        for (PartKind k : kinds)
            for (int slot = 0; slot < SLOTS; slot++) {
                ItemStack part = new ItemStack(de.marcel1853.crazypc.core.init.ModItems.PARTS.get(k).get());
                if (!getParts().getItem(slot).isEmpty() || !isValidPart(slot, part)) continue;
                getParts().setItem(slot, part);
                break;
            }
        unit.interfaces = de.marcel1853.crazypc.computer.Interfaces.ALL;
        energy.set(ENERGY_CAPACITY);
        setChanged();
    }

    @Override
    public int waterBlocks() {
        return unit.waterBlocks();
    }

    // ==================================================================
    // Tick und Lebenszyklus
    // ==================================================================

    public static void serverTick(Level level, BlockPos pos, BlockState state, ComputerBlockEntity be) {
        if (be.creative() && be.unit.getComputerId() < 0) be.equip();
        be.netOwner.tick((ServerLevel) level, pos);
        be.unit.tick((ServerLevel) level);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        unit.unload();
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        unit.shutdownForRemoval();
        // Vom Kreativ-Computer bleibt nur der Speicher mit den Dateien übrig
        if (creative()) for (int i = 0; i < SLOTS; i++) if (i != SLOT_STORAGE) unit.getParts().setItem(i, ItemStack.EMPTY);
        if (level != null) Containers.dropContents(level, pos, unit.getParts());
        super.preRemoveSideEffects(pos, state);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        unit.save(out);
        netOwner.save(out);
        energy.serialize(out.child("Energy"));
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        unit.load(in);
        netOwner.load(in);
        in.child("Energy").ifPresent(energy::deserialize);
    }

    // ==================================================================
    // Menü (Teile einbauen)
    // ==================================================================

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();   // „Computer“, „Erweiterter Computer“ oder „Tower“
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new ComputerMenu(id, inv, unit.getParts(), unit.data, worldPosition, -1, null, () -> !isRemoved());
    }

    /** Daten für den Client beim Öffnen des Menüs. */
    public void openMenu(ServerPlayer player) {
        player.openMenu(this, buf -> ComputerMenu.writeOpenData(buf, worldPosition, SLOTS, -1));
    }
}
