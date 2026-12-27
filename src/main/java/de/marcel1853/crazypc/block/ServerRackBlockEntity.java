package de.marcel1853.crazypc.block;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.Interfaces;
import de.marcel1853.crazypc.conduit.CoolingLoops;
import de.marcel1853.crazypc.conduit.WiredNetworks;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.security.NetOwner;
import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.core.init.ModItems;
import de.marcel1853.crazypc.menu.ComputerMenu;
import de.marcel1853.crazypc.netdev.NetDevice;
import de.marcel1853.crazypc.netdev.NetDeviceMenu;
import de.marcel1853.crazypc.netdev.RackDevices;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import de.marcel1853.crazypc.port.ValueInput;
import de.marcel1853.crazypc.port.ValueOutput;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import de.marcel1853.crazypc.port.SimpleEnergyHandler;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Server-Rack: vier Einschübe (Blades), jeder ein eigener Computer ohne Bildschirm. Alle teilen sich einen großen
 * Strompuffer; Netzwerkkabel und Wasserleitungen am Rack erreichen alle Einschübe. Mehrere Racks bilden eine
 * {@link ServerWall}: Strom, Netz und Wasser gelten dann für die ganze Wand.
 */
public class ServerRackBlockEntity extends de.marcel1853.crazypc.port.PortBlockEntity implements ComputerUnit.Owner, WiredNetworks.ComputerContainer,
        CoolingLoops.WaterCooled, WiredNetworks.NetDeviceHolder {
    public static final int BAYS = 4;
    public static final int ENERGY_CAPACITY = 200_000;

    public final SimpleEnergyHandler energy = new SimpleEnergyHandler(ENERGY_CAPACITY, 8_000, 0) {
        @Override
        protected void onEnergyChanged(int previousAmount) {
            setChanged();
        }
    };

    /** Sichtbare Teile je Einschub (siehe {@link RackLook}) – für das Blockmodell. */
    public static final ModelProperty<int[]> LOOK = new ModelProperty<>();

    private final @Nullable ComputerUnit[] units = new ComputerUnit[BAYS];
    /** Netzwerkgeräte (Switch, Router …) in den übrigen Einschüben. */
    private final RackDevices devices = new RackDevices(BAYS, this);
    /** Zuletzt an die Clients geschickter (Server) bzw. empfangener (Client) Anblick. */
    private int[] look = new int[BAYS];
    private final NetOwner netOwner = new NetOwner(this::setChanged);

    @Override
    public NetOwner ownership() {
        return netOwner;
    }

    /** Während des Abbaus keine Blockzustände mehr setzen. */
    private boolean removing;

    public ServerRackBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SERVER_RACK.get(), pos, state);
    }

    public @Nullable ComputerUnit unit(int bay) {
        return bay >= 0 && bay < BAYS ? units[bay] : null;
    }

    public @Nullable NetDevice device(int bay) {
        return devices.get(bay);
    }

    public boolean isFree(int bay) {
        return unit(bay) == null && device(bay) == null;
    }

    public int firstFreeBay() {
        for (int i = 0; i < BAYS; i++) if (isFree(i)) return i;
        return -1;
    }

    // ------------------------------------------------------------------ Einschübe einsetzen und herausnehmen

    /** Setzt einen Einschub (Teile, ID und Name aus dem Item) oder ein Netzwerkgerät ein. */
    public boolean insert(int bay, ItemStack blade) {
        if (bay < 0 || bay >= BAYS || !isFree(bay)) return false;
        if (devices.insert(bay, blade)) {
            bayChanged(bay);
            return true;
        }
        ComputerUnit u = new ComputerUnit(this, bay, ComputerUnit.BLADE_SLOTS);
        NonNullList<ItemStack> list = NonNullList.withSize(ComputerUnit.BLADE_SLOTS, ItemStack.EMPTY);
        blade.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(list);
        for (int i = 0; i < list.size(); i++) u.getParts().setItem(i, list.get(i));
        Integer id = blade.get(ModComponents.BLADE_ID.get());
        if (id != null) u.setComputerId(id);
        u.interfaces = blade.getOrDefault(ModComponents.INTERFACES.get(), id == null ? 0 : Interfaces.ALL);   // Einschübe von früher: alle
        String label = blade.get(ModComponents.BLADE_LABEL.get());
        if (label != null) u.setLabel(label);
        units[bay] = u;
        bayChanged(bay);
        return true;
    }

    private void bayChanged(int bay) {
        updateBayState(bay);
        refreshLook();
        WiredNetworks.invalidate();
        setChanged();
    }

    /** Nimmt einen Einschub heraus (fährt ihn herunter) und liefert ihn als Item. */
    public ItemStack extract(int bay) {
        ItemStack net = devices.extract(bay);
        if (!net.isEmpty()) {
            bayChanged(bay);
            return net;
        }
        ComputerUnit u = unit(bay);
        if (u == null) return ItemStack.EMPTY;
        u.shutdownForRemoval();
        units[bay] = null;
        refreshLook();
        ItemStack stack = new ItemStack(ModItems.SERVER_BLADE.get());
        List<ItemStack> parts = new ArrayList<>();
        for (int i = 0; i < u.getParts().getContainerSize(); i++) parts.add(u.getParts().getItem(i).copy());
        stack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(parts));
        if (u.getComputerId() >= 0) {
            stack.set(ModComponents.BLADE_ID.get(), u.getComputerId());
            stack.set(ModComponents.INTERFACES.get(), u.interfaces);
        }
        if (u.getLabel() != null) stack.set(ModComponents.BLADE_LABEL.get(), u.getLabel());
        bayChanged(bay);
        return stack;
    }

    private void updateBayState(int bay) {
        if (level == null || level.isClientSide() || removing || isRemoved()) return;
        BlockState s = level.getBlockState(worldPosition);
        if (!s.hasProperty(ServerRackBlock.BAYS[bay])) return;
        ComputerUnit u = units[bay];
        NetDevice d = device(bay);
        BladeState want = isFree(bay) ? BladeState.EMPTY : (d != null ? d.working() : u.isOn()) ? BladeState.ON : BladeState.OFF;
        if (s.getValue(ServerRackBlock.BAYS[bay]) != want) level.setBlock(worldPosition, s.setValue(ServerRackBlock.BAYS[bay], want), Block.UPDATE_CLIENTS);
    }

    /** Teile-Menü eines Einschubs bzw. Fenster des Netzwerkgeräts öffnen (mit Knopf zum Herausnehmen). */
    public void openParts(ServerPlayer player, int bay) {
        NetDevice d = device(bay);
        if (d != null) {
            NetDeviceMenu.open(player, d, worldPosition, bay, () -> !isRemoved() && device(bay) == d, () -> ejectToPlayer(player, bay));
            return;
        }
        ComputerUnit u = unit(bay);
        if (u == null) return;
        Component title = Component.translatable("container.crazypc.server_blade", bay + 1);
        player.openMenu(new SimpleMenuProvider((id, inv, p) -> new ComputerMenu(id, inv, u.getParts(), u.data, worldPosition, bay,
                () -> ejectToPlayer(player, bay), () -> !isRemoved() && units[bay] == u), title),
                buf -> ComputerMenu.writeOpenData(buf, worldPosition, ComputerUnit.BLADE_SLOTS, bay));
    }

    private void ejectToPlayer(ServerPlayer player, int bay) {
        ItemStack stack = extract(bay);
        if (stack.isEmpty()) return;
        if (!player.getInventory().add(stack) && level != null) Block.popResource(level, worldPosition, stack);
    }

    // ------------------------------------------------------------------ ComputerUnit.Owner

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
        BlockState s = getBlockState();
        return s.hasProperty(ServerRackBlock.FACING) ? s.getValue(ServerRackBlock.FACING) : Direction.NORTH;
    }

    @Override
    public SimpleEnergyHandler energy() {
        return energy;
    }

    @Override
    public int energyCapacity() {
        return ENERGY_CAPACITY;
    }

    @Override
    public void markDirty() {
        setChanged();
        refreshLook();
    }

    // ------------------------------------------------------------------ Anblick (eingebaute Teile) an die Clients

    private int[] computeLook() {
        int[] out = new int[BAYS];
        for (int i = 0; i < BAYS; i++) out[i] = device(i) != null ? RackLook.of(device(i)) : RackLook.of(units[i]);
        return out;
    }

    /** Schickt den Anblick neu, wenn sich die eingebauten Teile geändert haben. */
    private void refreshLook() {
        if (level == null || level.isClientSide() || removing || isRemoved()) return;
        int[] now = computeLook();
        if (Arrays.equals(now, look)) return;
        look = now;
        BlockState s = getBlockState();
        level.sendBlockUpdated(worldPosition, s, s, Block.UPDATE_CLIENTS);
    }

    @Override
    public ModelData getModelData() {
        return ModelData.of(LOOK, look);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        look = computeLook();
        tag.putIntArray("Look", look);
        return tag;
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onRunningChanged(ComputerUnit unit, boolean on) {
        updateBayState(unit.slot);
    }

    @Override
    public void notifyRedstone() {
    }

    @Override
    public boolean hasSides() {
        return false;
    }

    @Override
    public int totalWaterBlocks(ComputerUnit unit) {
        return waterBlocks();
    }

    /** Wasserkühler in diesem Rack allein. */
    public int ownWaterBlocks() {
        int n = 0;
        for (ComputerUnit u : units) if (u != null) n += u.waterBlocks();
        return n;
    }

    /** Wasserkühler der ganzen Wand (die Wand zählt im Kreislauf als ein Gerät). */
    @Override
    public int waterBlocks() {
        if (level == null) return ownWaterBlocks();
        int n = 0;
        for (ServerRackBlockEntity r : ServerWall.racks(level, worldPosition)) n += r.ownWaterBlocks();
        return n;
    }

    @Override
    public List<BlockPos> coolingPositions(BlockPos self) {
        return level == null ? List.of(self) : ServerWall.members(level, self);
    }

    @Override
    public Object coolingKey(BlockPos self) {
        return coolingPositions(self).get(0);
    }

    @Override
    public List<BlockPos> connectors(BlockPos self) {
        return coolingPositions(self);
    }

    /** Einschübe der ganzen Wand – sie sind über die gemeinsame Rückwand verbunden. */
    @Override
    public List<Computer> networkComputers() {
        if (level == null) return ownComputers();
        List<Computer> out = new ArrayList<>();
        for (ServerRackBlockEntity r : ServerWall.racks(level, worldPosition)) out.addAll(r.ownComputers());
        return out;
    }

    /** Netzwerkgeräte der ganzen Wand. */
    @Override
    public List<NetDevice> netDevices() {
        if (level == null) return devices.all();
        List<NetDevice> out = new ArrayList<>();
        for (ServerRackBlockEntity r : ServerWall.racks(level, worldPosition)) out.addAll(r.devices.all());
        return out;
    }

    private List<Computer> ownComputers() {
        List<Computer> out = new ArrayList<>();
        for (ComputerUnit u : units) if (u != null) out.add(u.getComputer());
        return out;
    }

    // ------------------------------------------------------------------ Tick, Lebenszyklus, Speichern

    public static void serverTick(Level level, BlockPos pos, BlockState state, ServerRackBlockEntity be) {
        be.netOwner.tick((ServerLevel) level, pos);
        for (ComputerUnit u : be.units) if (u != null) u.tick((ServerLevel) level);
        for (int i = 0; i < BAYS; i++) if (be.device(i) != null) be.device(i).tick();
        if (level.getGameTime() % 20 == 0) for (int i = 0; i < BAYS; i++) if (be.device(i) != null) be.updateBayState(i);
        if (level.getGameTime() % 10 == 0 && ServerWall.members(level, pos).get(0).equals(pos)) ServerWall.balance(level, pos);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        ServerWall.invalidate();
        devices.start();
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        ServerWall.invalidate();
        for (ComputerUnit u : units) if (u != null) u.unload();
        devices.stop();
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        removing = true;
        if (level != null) {
            for (int i = 0; i < BAYS; i++) {
                ItemStack blade = extract(i);
                if (!blade.isEmpty()) Block.popResource(level, pos, blade);
            }
        }
        super.preRemoveSideEffects(pos, state);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        energy.serialize(out.child("Energy"));
        devices.save(out);
        netOwner.save(out);
        for (int i = 0; i < BAYS; i++) {
            if (units[i] != null) units[i].save(out.child("Bay" + i));
        }
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        int[] seen = in.getIntArray("Look").orElse(null);
        if (seen != null && seen.length == BAYS) {               // vom Server geschickter Anblick (nur Client)
            boolean changed = !Arrays.equals(seen, look);
            look = seen;
            if (changed && level != null && level.isClientSide()) {
                requestModelDataUpdate();
                BlockState s = getBlockState();
                level.sendBlockUpdated(worldPosition, s, s, Block.UPDATE_CLIENTS);
            }
            return;
        }
        in.child("Energy").ifPresent(energy::deserialize);
        devices.load(in);
        netOwner.load(in);
        for (int i = 0; i < BAYS; i++) {
            final int bay = i;
            units[i] = null;
            in.child("Bay" + i).ifPresent(c -> {
                ComputerUnit u = new ComputerUnit(this, bay, ComputerUnit.BLADE_SLOTS);
                u.load(c);
                units[bay] = u;
            });
        }
    }
}
