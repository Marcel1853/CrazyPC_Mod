package de.marcel1853.crazypc.block;

import de.marcel1853.crazypc.menu.StorageMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import de.marcel1853.crazypc.port.ValueInput;
import de.marcel1853.crazypc.port.ValueOutput;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Gemeinsame Grundlage für Tank, Powercell und Solarpanel: Gleiche Blöcke, die sich berühren, bilden einen großen Speicher.
 * Die Gruppe wird einmal gesucht und zwischengespeichert, bis irgendwo ein Speicherblock dazukommt oder wegfällt.
 * Nur der erste Block der Gruppe rechnet (alle 10 Ticks): er verteilt den Inhalt und setzt das Aussehen jedes Blocks.
 */
public abstract class StorageBlockEntity extends de.marcel1853.crazypc.port.PortBlockEntity {
    /** Für das Modell: Aussehen (Tank: Füllhöhe 0–16, Bit 32 Kühlflüssigkeit, ab Bit 8 Nummer der Flüssigkeit, 0 = Wasser; Powercell: 1 = Fenster leuchten). */
    public static final ModelProperty<Integer> LOOK = new ModelProperty<>();

    public record Group(List<BlockPos> members, int minY, int maxY) {
    }

    /** Für das Fenster: Inhalt und Maße der ganzen Gruppe; flow = Änderung je Tick. */
    public record Snapshot(long amount, long capacity, int flow, int blocks, int dx, int dy, int dz, boolean tank, boolean coolant,
                           boolean solar, int production, int lit, int fluid) {
    }

    private static long version = 1, cacheVersion;
    private static final Map<Level, Map<BlockPos, Group>> CACHE = new WeakHashMap<>();

    private int look;
    private int tick;
    private int flow;
    private long lastTotal = -1;   // nur der erste Block: Summe beim letzten Rechnen

    protected StorageBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public static void invalidate() {
        version++;
    }

    /** Die Gruppe dieses Blocks (Server-Thread). */
    public Group group() {
        if (cacheVersion != version) {
            CACHE.clear();
            cacheVersion = version;
        }
        Map<BlockPos, Group> byPos = CACHE.computeIfAbsent(level, l -> new HashMap<>());
        Group g = byPos.get(worldPosition);
        if (g != null) return g;
        Block block = getBlockState().getBlock();
        List<BlockPos> members = Multiblock.group(level, worldPosition, (a, b) -> b.getBlock() == block);
        int minY = Integer.MAX_VALUE, maxY = Integer.MIN_VALUE;
        for (BlockPos p : members) {
            minY = Math.min(minY, p.getY());
            maxY = Math.max(maxY, p.getY());
        }
        g = new Group(List.copyOf(members), minY, maxY);
        for (BlockPos p : members) byPos.put(p, g);
        return g;
    }

    /** Alle Blockentities der Gruppe (geladene). */
    @SuppressWarnings("unchecked")
    protected <T extends StorageBlockEntity> List<T> members(Group g, Class<T> type) {
        List<T> out = new ArrayList<>(g.members().size());
        for (BlockPos p : g.members()) {
            if (level.isLoaded(p) && type.isInstance(level.getBlockEntity(p))) out.add((T) level.getBlockEntity(p));
        }
        return out;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, StorageBlockEntity be) {
        be.everyTick();
        if (be.tick++ % 10 != 0) return;
        Group g = be.group();
        if (!g.members().get(0).equals(pos)) return;
        be.settle(g);
        List<StorageBlockEntity> all = be.members(g, StorageBlockEntity.class);
        long total = 0;
        for (StorageBlockEntity m : all) total += m.amount();
        int f = be.lastTotal < 0 ? 0 : (int) ((total - be.lastTotal) / 10);
        be.lastTotal = total;
        for (StorageBlockEntity m : all) m.flow = f;
    }

    protected void everyTick() {
    }

    /** Stromspeicher dieses Blocks (beim Tank keiner). */
    protected de.marcel1853.crazypc.port.SimpleEnergyHandler energy() {
        throw new UnsupportedOperationException();
    }

    /** Nur auf dem ersten Block der Gruppe: Inhalt verteilen und Aussehen setzen. */
    protected abstract void settle(Group g);

    /** Inhalt und Fassungsvermögen dieses einen Blocks (FE bzw. Millieimer). */
    protected abstract int amount();

    protected abstract int capacityEach();

    /** Solarpanel: Erzeugung des Verbunds in FE/t und Panels mit Sonne. */
    protected int production() {
        return 0;
    }

    protected int lit() {
        return 0;
    }

    /** Tank: Flüssigkeit darin. */
    protected net.minecraft.world.level.material.Fluid fluid() {
        return net.minecraft.world.level.material.Fluids.EMPTY;
    }

    protected boolean coolant() {
        return false;
    }

    public Snapshot snapshot() {
        Group g = group();
        long amount = 0, cap = 0;
        for (StorageBlockEntity m : members(g, StorageBlockEntity.class)) {
            amount += m.amount();
            cap += m.capacityEach();
        }
        int x0 = Integer.MAX_VALUE, z0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, z1 = Integer.MIN_VALUE;
        for (BlockPos p : g.members()) {
            x0 = Math.min(x0, p.getX()); x1 = Math.max(x1, p.getX());
            z0 = Math.min(z0, p.getZ()); z1 = Math.max(z1, p.getZ());
        }
        return new Snapshot(amount, cap, flow, g.members().size(), x1 - x0 + 1, g.maxY() - g.minY() + 1, z1 - z0 + 1,
                this instanceof TankBlockEntity, coolant(),
                this instanceof SolarPanelBlockEntity, production(), lit(), net.minecraft.core.registries.BuiltInRegistries.FLUID.getId(fluid()));
    }

    /** Werte fürs Fenster, je Tick einmal berechnet. */
    public ContainerData menuData() {
        return new ContainerData() {
            private long at = Long.MIN_VALUE;
            private Snapshot snap;

            @Override
            public int get(int index) {
                if (snap == null || level.getGameTime() != at) {
                    at = level.getGameTime();
                    snap = snapshot();
                }
                return StorageMenu.encode(snap, index);
            }

            @Override
            public void set(int index, int value) {
            }

            @Override
            public int getCount() {
                return StorageMenu.DATA_COUNT;
            }
        };
    }

    protected void setLook(int value) {
        if (value == look || level == null) return;
        look = value;
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    public int look() {
        return look;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        invalidate();
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        invalidate();
    }

    @Override
    public ModelData getModelData() {
        return ModelData.of(LOOK, look);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("Look", look);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        int old = look;
        look = in.getIntOr("Look", 0);
        if (level != null && level.isClientSide() && old != look) {
            requestModelDataUpdate();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Look", look);
        return tag;
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
