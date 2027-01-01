package de.marcel1853.crazypc.world;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.api.ApiPeripheral;
import de.marcel1853.crazypc.api.BlockAccess;
import de.marcel1853.crazypc.api.BlockCommands;
import de.marcel1853.crazypc.api.CrazyPcApi;
import de.marcel1853.crazypc.block.StorageBlockEntity;
import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.Peripheral;
import de.marcel1853.crazypc.conduit.ConduitBlockEntity;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaTable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.BlockCapability;
import de.marcel1853.crazypc.port.Capabilities;
import de.marcel1853.crazypc.port.ResourceHandler;
import de.marcel1853.crazypc.port.EnergyHandler;
import de.marcel1853.crazypc.port.FluidResource;
import de.marcel1853.crazypc.port.ItemResource;
import org.jspecify.annotations.Nullable;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Beliebiger Block als Peripherie: Kisten, Öfen, Tanks, Stromspeicher, Schilder … auch aus anderen Mods, solange sie
 * die üblichen NeoForge-Schnittstellen haben. Alle Zugriffe auf die Welt laufen auf dem Server-Thread.
 */
public final class BlockPeripheral implements Peripheral, ItemPlace {
    /** Zusätzliche Typen für peripheral.find / hasType. */
    public static final String INVENTORY = "inventory", FLUID = "fluid_storage", ENERGY = "energy_storage", SIGN = "sign", BLOCK = "block";

    /** Je Block nur ein Objekt, damit Computer erkennen, dass noch dasselbe Gerät dasteht (nur Server-Thread). */
    private record Spot(BlockPos pos, Direction side) {
    }

    private static final Map<Level, Map<Spot, WeakReference<BlockPeripheral>>> KNOWN = new WeakHashMap<>();

    private final WeakReference<Level> level;
    private final BlockPos pos;
    private final Direction side;
    private final Block block;
    private final List<String> types;
    /** Eigene Befehle einer anderen Mod, sonst null. */
    private final @Nullable ApiPeripheral api;

    /** Befehle, die andere Mods für diesen Block ergänzen. */
    private final Map<String, BlockCommands> extra;

    private BlockPeripheral(Level level, BlockPos pos, Direction side, Block block, List<String> types, @Nullable ApiPeripheral api, Map<String, BlockCommands> extra) {
        this.level = new WeakReference<>(level);
        this.pos = pos;
        this.side = side;
        this.block = block;
        this.types = types;
        this.api = api;
        this.extra = extra;
    }

    /**
     * Der Block an {@code pos} als Peripherie, von {@code side} aus gesehen. Ohne {@code any} nur, wenn es etwas zu holen
     * gibt (Inventar, Tank, Strom, Schild, Komparator-Signal) – sonst wäre auch die Erde unter dem Computer ein Gerät.
     */
    public static @Nullable BlockPeripheral at(Level level, BlockPos pos, Direction side, boolean any) {
        if (!level.isLoaded(pos)) return null;
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || level.getBlockEntity(pos) instanceof ConduitBlockEntity) return null;
        List<String> types = new ArrayList<>();
        if (find(level, pos, side, Capabilities.Item.BLOCK) != null) types.add(INVENTORY);
        StorageBlockEntity own = level.getBlockEntity(pos) instanceof StorageBlockEntity s ? s : null;
        if (own != null && own.snapshot().tank() || find(level, pos, side, Capabilities.Fluid.BLOCK) != null) types.add(FLUID);
        if (own != null && !own.snapshot().tank() || find(level, pos, side, Capabilities.Energy.BLOCK) != null) types.add(ENERGY);
        if (level.getBlockEntity(pos) instanceof SignBlockEntity) types.add(SIGN);
        types.addAll(Powah.types(level.getBlockEntity(pos)));
        ApiPeripheral api = find(level, pos, side, CrazyPcApi.PERIPHERAL);
        Map<String, BlockCommands> extra = extra(state, level.getBlockEntity(pos));
        types.addAll(extra.keySet());
        if (types.isEmpty() && api == null && !any && !state.hasAnalogOutputSignal()) return null;
        types.add(BLOCK);
        if (api != null) types.addAll(api.extraTypes());
        Spot spot = new Spot(pos.immutable(), side);
        Map<Spot, WeakReference<BlockPeripheral>> map = KNOWN.computeIfAbsent(level, l -> new HashMap<>());
        if (map.size() > 256) map.values().removeIf(r -> r.get() == null);
        WeakReference<BlockPeripheral> ref = map.get(spot);
        BlockPeripheral old = ref == null ? null : ref.get();
        if (old != null && old.block == state.getBlock() && old.types.equals(types) && old.api == api) return old;
        BlockPeripheral now = new BlockPeripheral(level, spot.pos, side, state.getBlock(), types, api, extra);
        map.put(spot, new WeakReference<>(now));
        return now;
    }

    private static Map<String, BlockCommands> extra(BlockState state, @Nullable BlockEntity be) {
        Map<String, BlockCommands> out = new LinkedHashMap<>();
        CrazyPcApi.blockCommands().forEach((type, commands) -> {
            if (commands.matches(state, be)) out.put(type, commands);
        });
        return out;
    }

    /** Dieser Block für andere Mods. */
    private final class Access implements BlockAccess {
        @Override
        public Level level() {
            return BlockPeripheral.this.level();
        }

        @Override
        public BlockPos pos() {
            return pos;
        }

        @Override
        public Direction side() {
            return side;
        }
    }

    /** Erst der ganze Block (Ofen: alle drei Plätze), sonst die Seite, an der wir sitzen. */
    private static <T> @Nullable T find(Level level, BlockPos pos, Direction side, BlockCapability<T, @Nullable Direction> cap) {
        T all = level.getCapability(cap, pos, null);
        return all != null ? all : level.getCapability(cap, pos, side);
    }

    private static <T> @Nullable T find(Level level, BlockPos pos, Direction side, Capabilities.Kind<?, T> cap) {
        T all = Capabilities.find(level, cap, pos, null);
        return all != null ? all : Capabilities.find(level, cap, pos, side);
    }

    Level level() {
        Level l = level.get();
        if (l == null || !l.isLoaded(pos) || l.getBlockState(pos).getBlock() != block) throw new LuaError(tr("Der Block ist nicht mehr da"));
        return l;
    }

    BlockPos pos() {
        return pos;
    }

    boolean has(String type) {
        return types.contains(type);
    }

    @Override
    public ResourceHandler<ItemResource> items() {
        return need(find(level(), pos, side, Capabilities.Item.BLOCK), tr("kein Inventar"));
    }

    ResourceHandler<FluidResource> fluids() {
        return need(find(level(), pos, side, Capabilities.Fluid.BLOCK), tr("keinen Tank, aus dem Computer pumpen können"));
    }

    EnergyHandler energy() {
        return need(find(level(), pos, side, Capabilities.Energy.BLOCK), tr("keinen Strom"));
    }

    /** Powercell und Tank dieser Mod: Werte des ganzen Multiblocks. */
    StorageBlockEntity.@Nullable Snapshot storage() {
        return level().getBlockEntity(pos) instanceof StorageBlockEntity s ? s.snapshot() : null;
    }

    private <T> T need(@Nullable T v, String what) {
        if (v == null) throw new LuaError(getPeripheralType() + tr(" hat ") + what);
        return v;
    }

    /** Kurzname für den Netzwerknamen: "chest", bei anderen Mods mit Mod-Name ("ae2_drive"). */
    public String shortName() {
        if (api != null) return api.type().replaceAll("[^A-Za-z0-9_]", "_");
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
        String path = id.getPath().replace('/', '_');
        return id.getNamespace().equals("minecraft") ? path : id.getNamespace() + "_" + path;
    }

    @Override
    public String getPeripheralType() {
        return api != null ? api.type() : blockId();
    }

    String blockId() {
        return BuiltInRegistries.BLOCK.getKey(block).toString();
    }

    @Override
    public List<String> extraTypes() {
        return types;
    }

    @Override
    public LuaTable createMethods(Computer computer, String name) {
        LuaTable m = BlockMethods.create(this, computer);
        ApiBridge.Methods own = new ApiBridge.Methods(m, computer, new ApiBridge.Access(computer, name));
        extra.values().forEach(e -> e.methods(new Access(), own));
        if (api != null) api.methods(own);
        return m;
    }

    @Override
    public void attach(Computer computer, String name) {
        if (api != null) api.attach(new ApiBridge.Access(computer, name));
    }

    @Override
    public void detach(Computer computer, String name) {
        if (api != null) api.detach(new ApiBridge.Access(computer, name));
    }

    /** Welt geschlossen, siehe {@link de.marcel1853.crazypc.core.WorldMemory}. */
    public static void forgetAll() {
        KNOWN.clear();
    }
}
