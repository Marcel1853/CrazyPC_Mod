package de.marcel1853.crazypc.block;

import de.marcel1853.crazypc.conduit.PowerUser;
import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.NetName;
import de.marcel1853.crazypc.computer.Peripheral;
import de.marcel1853.crazypc.computer.PeripheralProvider;
import de.marcel1853.crazypc.conduit.WiredNetworks;
import de.marcel1853.crazypc.config.CrazyConfig;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.lua.LuaFunction;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.web.WebTrust;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import de.marcel1853.crazypc.port.ValueInput;
import de.marcel1853.crazypc.port.ValueOutput;
import de.marcel1853.crazypc.port.SimpleEnergyHandler;
import org.jspecify.annotations.Nullable;

import static de.marcel1853.crazypc.lua.Args.*;

/**
 * Server-Konsole bzw. Holo-Steuertisch: Peripherie "server_console" mit der Liste aller Computer im Netz und Befehlen
 * zum Starten, Stoppen, Neustarten und Programmstarten. Das Fenster (Rechtsklick) zeigt dieselbe Liste.
 * Holo-Steuertisch zusätzlich: startAll, stopAll, runAll (Programm auf alle laufenden Server verteilen).
 * Ohne Strom ist die Liste leer und Befehle bewirken nichts; die Server selbst laufen weiter.
 */
public class ServerConsoleBlockEntity extends de.marcel1853.crazypc.port.PortBlockEntity implements PeripheralProvider, Peripheral, PowerUser {
    /** Grundverbrauch in FE/t; dazu 1 FE/t je verbundenem Server. */
    public static final int BASE_BASIC = 10, BASE_HOLO = 30, CAPACITY = 20_000;

    public final SimpleEnergyHandler energy = new SimpleEnergyHandler(CAPACITY, CAPACITY / 4, 0) {
        @Override
        protected void onEnergyChanged(int previous) {
            setChanged();
        }
    };
    private final NetName netName = new NetName();
    private volatile boolean powered;
    private volatile int usage;
    private int tick;

    public ServerConsoleBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SERVER_CONSOLE.get(), pos, state);
    }

    // ------------------------------------------------------------------ Strom

    public boolean isPowered() {
        return powered;
    }

    @Override
    public boolean powerOn() {
        return powered;
    }

    @Override
    public double powerUse() {
        return usage;
    }

    /** Verbrauch in FE/t (auch wenn gerade Strom fehlt). */
    public int usage() {
        return usage;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ServerConsoleBlockEntity be) {
        if (be.tick++ % 20 == 0) {
            be.usage = (ServerList.advanced(level, pos) ? BASE_HOLO : BASE_BASIC) + ServerList.connected(level, pos).size();
        }
        if (!CrazyConfig.energyEnabled()) {
            be.powered = true;
            return;
        }
        int have = be.energy.getAmountAsInt();
        // Nach einem Stromausfall erst mit Vorrat für eine Sekunde wieder an, sonst flackert das Fenster
        be.powered = have >= (be.powered ? be.usage : Math.min(CAPACITY, be.usage * 20));
        if (be.powered) be.energy.set(have - be.usage);
    }

    /** Neu gesetzt, geladen oder entfernt: Nachbarn hängen auch ohne Kabel am Netz. */
    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide()) WiredNetworks.invalidate();
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null && !level.isClientSide()) WiredNetworks.invalidate();
    }

    // ------------------------------------------------------------------ Peripherie

    @Override
    public @Nullable Peripheral getPeripheral(Direction side) {
        return this;
    }

    @Override
    public String getPeripheralType() {
        return "server_console";
    }

    @Override
    public String networkName() {
        return netName.get(this, "server_console");
    }

    @Override
    public LuaTable createMethods(Computer c, String side) {
        LuaTable m = new LuaTable();
        m.put("list", LuaFunction.of("list", (s, a) -> c.callMain(() -> {
            LuaTable list = new LuaTable();
            int i = 1;
            if (level != null) {
                for (ServerList.Entry e : ServerList.entries(level, worldPosition)) {
                    LuaTable t = new LuaTable();
                    t.put("id", (double) e.id());
                    t.put("label", e.label());
                    t.put("on", e.state() == 1);
                    t.put("state", e.state() == 0 ? "off" : e.state() == 1 ? "running" : "crashed");
                    t.put("cpu", e.cpu() / 10.0);
                    t.put("temperature", e.temp() / 10.0);
                    t.put("water", e.water() == 0 ? "none" : e.water() == 1 ? "dry" : "flowing");
                    t.put("blade", e.blade());
                    list.set(i++, t);
                }
            }
            return ret(list);
        })));
        m.put("isPowered", LuaFunction.of("isPowered", (s, a) -> ret(powered)));
        m.put("getEnergy", LuaFunction.of("getEnergy", (s, a) -> ret((double) energy.getAmountAsInt())));
        m.put("getEnergyCapacity", LuaFunction.of("getEnergyCapacity", (s, a) -> ret((double) CAPACITY)));
        m.put("getEnergyUsage", LuaFunction.of("getEnergyUsage", (s, a) -> ret((double) usage)));
        action(m, c, "start", ServerList.START);
        action(m, c, "stop", ServerList.STOP);
        action(m, c, "reboot", ServerList.REBOOT);
        m.put("run", LuaFunction.of("run", (s, a) -> {
            int id = checkInt(a, 0, "run");
            String cmd = checkString(a, 1, "run");
            return c.callMain(() -> {
                Computer t = level == null ? null : ServerList.find(level, worldPosition, id);
                if (t == null || !t.isOn() || cmd.isBlank()) return ret(false);
                WebTrust.pass(c, t);
                t.queueEvent("crazyos_run", cmd.length() > 256 ? cmd.substring(0, 256) : cmd);
                return ret(true);
            });
        }));
        if (getBlockState().getBlock() instanceof ServerConsoleBlock b && b.advanced) {
            all(m, c, "startAll", ServerList.START);
            all(m, c, "stopAll", ServerList.STOP);
            m.put("runAll", LuaFunction.of("runAll", (s, a) -> {
                String cmd = checkString(a, 0, "runAll");
                return c.callMain(() -> {
                    int n = 0;
                    if (level != null && !cmd.isBlank()) {
                        for (Computer t : ServerList.computers(level, worldPosition)) {
                            if (t == c || !t.isOn()) continue;
                            WebTrust.pass(c, t);
                            t.queueEvent("crazyos_run", cmd.length() > 256 ? cmd.substring(0, 256) : cmd);
                            n++;
                        }
                    }
                    return ret((double) n);
                });
            }));
        }
        return m;
    }

    /** Sammelbefehl (nur Holo): auf alle Computer außer dem aufrufenden; liefert die Anzahl. */
    private void all(LuaTable m, Computer c, String name, int action) {
        m.put(name, LuaFunction.of(name, (s, a) -> c.callMain(() -> {
            int n = 0;
            if (level != null) for (Computer t : ServerList.computers(level, worldPosition)) if (t != c && ServerList.act(t, action)) n++;
            return ret((double) n);
        })));
    }

    private void action(LuaTable m, Computer c, String name, int action) {
        m.put(name, LuaFunction.of(name, (s, a) -> {
            int id = checkInt(a, 0, name);
            return c.callMain(() -> {
                Computer t = level == null ? null : ServerList.find(level, worldPosition, id);
                return ret(t != null && t != c && ServerList.act(t, action));
            });
        }));
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        netName.save(out);
        energy.serialize(out.child("Energy"));
        out.putBoolean("Powered", powered);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        netName.load(in);
        in.child("Energy").ifPresent(energy::deserialize);
        powered = in.getBooleanOr("Powered", false);
    }
}
