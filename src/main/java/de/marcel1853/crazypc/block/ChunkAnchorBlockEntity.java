package de.marcel1853.crazypc.block;

import de.marcel1853.crazypc.core.PowerGate;
import de.marcel1853.crazypc.conduit.PowerUser;
import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.NetName;
import de.marcel1853.crazypc.computer.Peripheral;
import de.marcel1853.crazypc.computer.PeripheralProvider;
import de.marcel1853.crazypc.config.CrazyConfig;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.enet.EnetChunks;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaFunction;
import de.marcel1853.crazypc.lua.LuaTable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import de.marcel1853.crazypc.port.ValueInput;
import de.marcel1853.crazypc.port.ValueOutput;
import de.marcel1853.crazypc.port.SimpleEnergyHandler;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import static de.marcel1853.crazypc.lua.Args.*;

/**
 * Chunk-Anker: hält ausgewählte Chunks im Feld 7 × 7 um sich herum geladen. Braucht einen laufenden Computer (direkt
 * daneben oder am Netzwerkkabel) und je Chunk {@link #PER_CHUNK} FE/t. Einstellbar nur per Programm (Lua oder Blueprint), das Fenster zeigt nur an.
 * Nicht herstellbar – nur als seltene Beute im Datenbunker zu finden.
 */
public class ChunkAnchorBlockEntity extends de.marcel1853.crazypc.port.PortBlockEntity implements PeripheralProvider, Peripheral, PowerUser {
    public static final int PER_CHUNK = 60, CAPACITY = 200_000, RADIUS = 3, SIZE = 2 * RADIUS + 1;
    /** Nach dem Laden der Welt brauchen Computer und Kabel einen Moment, bis sie sich melden. */
    private static final int GRACE = 100;

    public enum Status {
        OFF("aus"), NO_COMPUTER("kein Computer"), NO_POWER("kein Strom"), RUNNING("läuft"), PC_OUTSIDE("läuft, Computer außerhalb");

        public final String text;

        Status(String text) {
            this.text = text;
        }
    }

    private record Link(Computer computer, String name) {
    }

    public final SimpleEnergyHandler energy = new SimpleEnergyHandler(CAPACITY, CAPACITY / 20, 0) {
        @Override
        protected void onEnergyChanged(int previous) {
            setChanged();
        }
    };
    private final NetName netName = new NetName();
    /** Angeschlossene laufende Computer (sie melden sich beim Ausschalten ab). */
    private final Set<Link> links = ConcurrentHashMap.newKeySet();
    /** Gewählte und gerade geladene Chunks, Bit = Feldnummer (siehe {@link #index}). */
    private volatile long selected = square(1);
    private long forced;
    private volatile boolean enabled = true;
    private volatile Status status = Status.NO_COMPUTER;
    private int grace;

    public ChunkAnchorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CHUNK_ANCHOR.get(), pos, state);
    }

    // ------------------------------------------------------------------ Auswahl

    /** Feldnummer eines Chunks relativ zum eigenen (dx = Osten, dz = Süden). */
    public static int index(int dx, int dz) {
        return (dz + RADIUS) * SIZE + dx + RADIUS;
    }

    /** Quadrat mit 2r + 1 Chunks Kantenlänge. */
    public static long square(int r) {
        long m = 0;
        for (int dz = -r; dz <= r; dz++) for (int dx = -r; dx <= r; dx++) m |= 1L << index(dx, dz);
        return m;
    }

    public long selected() {
        return selected;
    }

    /** Der eigene Chunk ist immer dabei. */
    public void select(long mask) {
        selected = mask & square(RADIUS) | 1L << index(0, 0);
        setChanged();
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean on) {
        enabled = on;
        setChanged();
    }

    public Status status() {
        return status;
    }

    public boolean isActive() {
        return forced != 0;
    }

    public boolean hasComputer() {
        return !links.isEmpty();
    }

    @Override
    public boolean powerOn() {
        return status == Status.RUNNING || status == Status.PC_OUTSIDE;
    }

    @Override
    public double powerUse() {
        return drain();
    }

    /** Verbrauch der aktuellen Auswahl in FE/t. */
    public int drain() {
        return Long.bitCount(selected) * PER_CHUNK;
    }

    // ------------------------------------------------------------------ Welt

    public static void serverTick(Level level, BlockPos pos, BlockState state, ChunkAnchorBlockEntity be) {
        if (!(level instanceof ServerLevel sl)) return;
        if (be.grace > 0) be.grace--;
        be.links.removeIf(l -> l.computer.isGone());   // Chunk des Computers entladen
        be.status = be.next();
        boolean on = be.status == Status.RUNNING || be.status == Status.PC_OUTSIDE;
        be.force(sl, on ? be.selected : 0);
        if (state.getValue(ChunkAnchorBlock.ON) != on) sl.setBlock(pos, state.setValue(ChunkAnchorBlock.ON, on), Block.UPDATE_ALL);
    }

    private Status next() {
        if (!enabled) return Status.OFF;
        if (links.isEmpty() && (grace == 0 || forced == 0)) return Status.NO_COMPUTER;
        if (CrazyConfig.energyEnabled() && !take(drain())) return Status.NO_POWER;
        return links.isEmpty() || computerInside() ? Status.RUNNING : Status.PC_OUTSIDE;
    }

    /** Steht ein angeschlossener Computer in einem gewählten Chunk? Sonst geht er aus, sobald kein Spieler mehr da ist. */
    private boolean computerInside() {
        for (Link l : links) {
            BlockPos p = l.computer.host.getBlockPos();
            int dx = (p.getX() >> 4) - (worldPosition.getX() >> 4), dz = (p.getZ() >> 4) - (worldPosition.getZ() >> 4);
            if (Math.max(Math.abs(dx), Math.abs(dz)) <= RADIUS && (selected & 1L << index(dx, dz)) != 0) return true;
        }
        return false;
    }

    private final PowerGate gate = new PowerGate();

    private boolean take(int amount) {
        int have = energy.getAmountAsInt();
        if (!gate.ready(have, amount, energy.getCapacityAsInt())) return false;
        energy.set(have - amount);
        return true;
    }

    /** Nur die Unterschiede zur bisherigen Auswahl laden oder freigeben. */
    private void force(ServerLevel sl, long want) {
        long diff = forced ^ want;
        if (diff == 0) return;
        int cx = worldPosition.getX() >> 4, cz = worldPosition.getZ() >> 4;
        for (int i = 0; i < SIZE * SIZE; i++) {
            if ((diff & 1L << i) == 0) continue;
            EnetChunks.TICKETS.forceChunk(sl, worldPosition, cx + i % SIZE - RADIUS, cz + i / SIZE - RADIUS, (want & 1L << i) != 0, true);
        }
        forced = want;
        setChanged();
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level instanceof ServerLevel sl) force(sl, 0);
        super.preRemoveSideEffects(pos, state);
    }

    // ------------------------------------------------------------------ Peripherie

    @Override
    public Peripheral getPeripheral(Direction side) {
        return this;
    }

    @Override
    public String getPeripheralType() {
        return "chunk_anchor";
    }

    @Override
    public String networkName() {
        return netName.get(this, "chunk_anchor");
    }

    @Override
    public void attach(Computer c, String name) {
        links.add(new Link(c, name));
    }

    @Override
    public void detach(Computer c, String name) {
        links.remove(new Link(c, name));
    }

    private static void reg(LuaTable t, String name, LuaFunction.Body body) {
        t.put(name, LuaFunction.of(name, body));
    }

    private static int cell(Object[] a, String fn) {
        int dx = checkInt(a, 0, fn), dz = checkInt(a, 1, fn);
        if (Math.max(Math.abs(dx), Math.abs(dz)) > RADIUS) throw new LuaError(fn + tr(": nur -") + RADIUS + tr(" bis ") + RADIUS + tr(" möglich"));
        return index(dx, dz);
    }

    @Override
    public LuaTable createMethods(Computer c, String name) {
        LuaTable m = new LuaTable();
        reg(m, "isActive", (s, a) -> ret(status == Status.RUNNING || status == Status.PC_OUTSIDE));
        reg(m, "getStatus", (s, a) -> ret(tr(status.text)));
        reg(m, "isEnabled", (s, a) -> ret(enabled));
        reg(m, "setEnabled", (s, a) -> {
            boolean on = checkBoolean(a, 0, "setEnabled");
            return c.callMain(() -> {
                setEnabled(on);
                return ret();
            });
        });
        reg(m, "getChunkCount", (s, a) -> ret((double) Long.bitCount(selected)));
        reg(m, "setRadius", (s, a) -> {
            int r = checkInt(a, 0, "setRadius");
            if (r < 0 || r > RADIUS) throw new LuaError(tr("setRadius: nur 0 bis ") + RADIUS + tr(" möglich"));
            return c.callMain(() -> {
                select(square(r));
                return ret((double) Long.bitCount(selected));
            });
        });
        reg(m, "getChunk", (s, a) -> ret((selected & 1L << cell(a, "getChunk")) != 0));
        reg(m, "setChunk", (s, a) -> {
            long bit = 1L << cell(a, "setChunk");
            boolean on = checkBoolean(a, 2, "setChunk");
            return c.callMain(() -> {
                select(on ? selected | bit : selected & ~bit);
                return ret((double) Long.bitCount(selected));
            });
        });
        reg(m, "getEnergy", (s, a) -> ret((double) energy.getAmountAsInt()));
        reg(m, "getEnergyCapacity", (s, a) -> ret((double) CAPACITY));
        reg(m, "getEnergyUsage", (s, a) -> ret((double) drain()));
        return m;
    }

    // ------------------------------------------------------------------ Speichern

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        energy.serialize(out.child("Energy"));
        netName.save(out);
        out.putLong("Selected", selected);
        out.putLong("Forced", forced);
        out.putBoolean("Enabled", enabled);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        in.child("Energy").ifPresent(energy::deserialize);
        netName.load(in);
        selected = in.getLongOr("Selected", square(1));
        forced = in.getLongOr("Forced", in.getBooleanOr("Loaded", false) ? square(1) : 0);   // „Loaded“: Stand bis 0.1.0
        enabled = in.getBooleanOr("Enabled", true);
        grace = GRACE;
    }
}
