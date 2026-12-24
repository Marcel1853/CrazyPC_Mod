package de.marcel1853.crazypc.world;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.NetName;
import de.marcel1853.crazypc.computer.Peripheral;
import de.marcel1853.crazypc.computer.PeripheralProvider;
import de.marcel1853.crazypc.conduit.WiredNetworks;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaFunction;
import de.marcel1853.crazypc.lua.LuaTable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicIntegerArray;

import static de.marcel1853.crazypc.lua.Args.*;

/** Adapter: Redstone an allen sechs Seiten und der Block vor dem Messkopf als eigenes Gerät im Netz. */
public class AdapterBlockEntity extends BlockEntity implements PeripheralProvider, Peripheral, WiredNetworks.MultiPeripheral {
    private final NetName netName = new NetName();
    /** Index = Direction.ordinal(). Ausgänge setzt der Lua-Thread, der Tick gibt sie weiter. */
    private final AtomicIntegerArray out = new AtomicIntegerArray(6), in = new AtomicIntegerArray(6);
    private volatile boolean dirty;
    private boolean first = true;
    /** Beim Messen schweigt der eigene Ausgang, sonst käme er über feste Blöcke als Eingang zurück. */
    private boolean measuring;
    private final Map<Computer, String> attached = new ConcurrentHashMap<>();
    private @Nullable Block front;

    public AdapterBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ADAPTER.get(), pos, state);
    }

    /** Der Block vor dem Messkopf. */
    public BlockPos frontPos() {
        return worldPosition.relative(facing());
    }

    private Direction facing() {
        return getBlockState().getValue(AdapterBlock.FACING);
    }

    public int output(Direction d) {
        return measuring ? 0 : out.get(d.ordinal());
    }

    // ------------------------------------------------------------------ Welt

    public static void serverTick(Level level, BlockPos pos, BlockState state, AdapterBlockEntity be) {
        if (be.first) {   // Adapter aus älteren Welten kennen ihre Stutzen noch nicht
            be.first = false;
            be.updateCables();
        }
        if (be.dirty) {
            be.dirty = false;
            be.setChanged();
            level.updateNeighborsAt(pos, state.getBlock(), null);
            for (Direction d : Direction.values()) level.updateNeighborsAt(pos.relative(d), state.getBlock(), null);
            be.neighborChanged();
            be.updateLamp();
        }
    }

    void neighborChanged() {
        if (level == null) return;
        updateCables();
        boolean changed = false;
        measuring = true;
        try {
            for (Direction d : Direction.values()) {
                int v = level.getSignal(worldPosition.relative(d), d);
                if (in.getAndSet(d.ordinal(), v) != v) changed = true;
            }
        } finally {
            measuring = false;
        }
        if (changed) {
            updateLamp();
            // wie am Computer selbst, dazu der Name des Adapters
            attached.forEach((c, name) -> c.queueEvent("redstone", name));
        }
        Block now = level.getBlockState(worldPosition.relative(facing())).getBlock();
        if (now != front) {
            front = now;
            WiredNetworks.invalidate();
        }
    }

    private void updateCables() {
        if (level == null || isRemoved() || !(level.getBlockState(worldPosition).getBlock() instanceof AdapterBlock)) return;
        BlockState s = getBlockState(), now = AdapterBlock.withCables(s, level, worldPosition);
        if (now != s) level.setBlock(worldPosition, now, Block.UPDATE_CLIENTS);
    }

    private void updateLamp() {
        if (level == null) return;
        boolean on = false;
        for (int i = 0; i < 6; i++) on |= out.get(i) > 0 || in.get(i) > 0;
        BlockState s = getBlockState();
        if (s.getValue(AdapterBlock.POWERED) != on) level.setBlock(worldPosition, s.setValue(AdapterBlock.POWERED, on), Block.UPDATE_CLIENTS);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        attached.clear();
        WiredNetworks.invalidate();
    }

    // ------------------------------------------------------------------ Peripherie

    @Override
    public Peripheral getPeripheral(Direction side) {
        return this;
    }

    @Override
    public String getPeripheralType() {
        return "adapter";
    }

    @Override
    public String networkName() {
        return netName.get(this, "adapter");
    }

    /** Adapter und der Block davor; der bekommt dieselbe Nummer (adapter_3 → chest_3). */
    @Override
    public Map<String, Peripheral> netPeripherals() {
        Map<String, Peripheral> all = new LinkedHashMap<>();
        all.put(networkName(), this);
        String name = frontName();
        Peripheral p = frontPeripheral();
        if (name != null && p != null) all.put(name, p);
        return all;
    }

    private @Nullable Peripheral frontPeripheral() {
        if (level == null) return null;
        BlockPos p = worldPosition.relative(facing());
        if (level.isLoaded(p) && level.getBlockEntity(p) instanceof PeripheralProvider pp) {
            return pp instanceof AdapterBlockEntity ? null : pp.getPeripheral(facing().getOpposite());
        }
        return BlockPeripheral.at(level, p, facing().getOpposite(), true);
    }

    /** Netzwerkname des Blocks vor dem Messkopf oder null. */
    public @Nullable String frontName() {
        Peripheral p = frontPeripheral();
        if (p instanceof BlockPeripheral b) return b.shortName() + networkName().substring("adapter".length());
        return p == null ? null : p.networkName();
    }

    @Override
    public void attach(Computer c, String name) {
        attached.put(c, name);
    }

    @Override
    public void detach(Computer c, String name) {
        attached.remove(c, name);
    }

    /** Seite: Himmelsrichtung, up/down oder relativ zum Messkopf front/back. */
    private Direction side(String name) {
        return switch (name) {
            case "front" -> facing();
            case "back" -> facing().getOpposite();
            case "top" -> Direction.UP;
            case "bottom" -> Direction.DOWN;
            default -> {
                Direction d = Direction.byName(name);
                if (d == null) throw new LuaError(tr("Ungültige Seite: ") + name + " (north, south, east, west, up, down, front, back)");
                yield d;
            }
        };
    }

    /** Ohne Seite: stärkstes Signal aller Seiten. */
    private int read(AtomicIntegerArray from, Object[] a, String fn) {
        String side = optString(a, 0, fn, null);
        if (side != null) return from.get(side(side).ordinal());
        int max = 0;
        for (int i = 0; i < 6; i++) max = Math.max(max, from.get(i));
        return max;
    }

    private void write(@Nullable String side, int value) {
        int v = Math.max(0, Math.min(15, value));
        for (Direction d : side == null ? Direction.values() : new Direction[]{side(side)}) {
            if (out.getAndSet(d.ordinal(), v) != v) dirty = true;
        }
    }

    /** setOutput(seite, wert) wie bei rs; ohne Seite gilt es für alle. */
    private void write(Object[] a, String fn, boolean analog) {
        boolean sided = a.length > 0 && a[0] instanceof String;
        int i = sided ? 1 : 0;
        write(sided ? (String) a[0] : null, analog ? checkInt(a, i, fn) : checkBoolean(a, i, fn) ? 15 : 0);
    }

    @Override
    public LuaTable createMethods(Computer c, String name) {
        LuaTable m = new LuaTable();
        m.put("getInput", LuaFunction.of("getInput", (s, a) -> ret(read(in, a, "getInput") > 0)));
        m.put("getAnalogInput", LuaFunction.of("getAnalogInput", (s, a) -> ret((double) read(in, a, "getAnalogInput"))));
        m.put("getOutput", LuaFunction.of("getOutput", (s, a) -> ret(read(out, a, "getOutput") > 0)));
        m.put("getAnalogOutput", LuaFunction.of("getAnalogOutput", (s, a) -> ret((double) read(out, a, "getAnalogOutput"))));
        m.put("setOutput", LuaFunction.of("setOutput", (s, a) -> {
            write(a, "setOutput", false);
            return ret();
        }));
        m.put("setAnalogOutput", LuaFunction.of("setAnalogOutput", (s, a) -> {
            write(a, "setAnalogOutput", true);
            return ret();
        }));
        m.put("getBlockName", LuaFunction.of("getBlockName", (s, a) -> c.callMain(() -> ret(frontName()))));
        return m;
    }

    // ------------------------------------------------------------------ Speichern

    @Override
    protected void saveAdditional(ValueOutput o) {
        super.saveAdditional(o);
        netName.save(o);
        int packed = 0;
        for (int i = 0; i < 6; i++) packed |= out.get(i) << 4 * i;
        o.putInt("Out", packed);
    }

    @Override
    protected void loadAdditional(ValueInput i) {
        super.loadAdditional(i);
        netName.load(i);
        int packed = i.getIntOr("Out", 0);
        for (int k = 0; k < 6; k++) out.set(k, packed >> 4 * k & 15);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        dirty = true;   // Eingänge und Lämpchen beim ersten Tick neu bestimmen
    }
}
