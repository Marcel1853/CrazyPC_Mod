package de.marcel1853.crazypc.computer;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.conduit.CoolingLoops;
import de.marcel1853.crazypc.conduit.PowerReport;
import de.marcel1853.crazypc.conduit.WiredNetworks;
import de.marcel1853.crazypc.lua.Lua;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaFunction;
import de.marcel1853.crazypc.lua.LuaTable;
import net.minecraft.world.level.Level;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import static de.marcel1853.crazypc.lua.Args.*;

/**
 * Lua-API {@code network}: Nachrichten an andere Computer im selben Kabelnetz (gleiche Kabelfarbe).
 * Ankommende Nachrichten lösen das Ereignis {@code network_message(absenderId, nachricht, protokoll)} aus.
 * {@code network.receive} kommt aus /rom/apis/network.lua.
 */
public final class NetworkApi {
    private NetworkApi() {
    }

    /** Höchstens so viele Werte pro Nachricht (Tabellen werden mitgezählt). */
    static final int MAX_VALUES = 10_000;
    static final int MAX_DEPTH = 16;

    static void reg(LuaTable t, String name, LuaFunction.Body body) {
        t.put(name, LuaFunction.of(name, body));
    }

    static LuaTable create(Computer c) {
        LuaTable api = new LuaTable();
        reg(api, "isConnected", (s, a) -> ret(c.network().connected()));
        reg(api, "getID", (s, a) -> ret((double) c.getId()));
        reg(api, "getComputers", (s, a) -> {
            LuaTable list = new LuaTable();
            int i = 1;
            for (Computer o : c.network().computers()) {
                LuaTable e = new LuaTable();
                e.put("id", (double) o.getId());
                e.put("label", o.host.getLabel());
                e.put("on", o.isOn());
                list.set(i++, e);
            }
            return ret(list);
        });
        reg(api, "send", (s, a) -> {
            int id = checkInt(a, 0, "send");
            Object msg = copy(a.length > 1 ? a[1] : null);
            String protocol = optString(a, 2, "send", null);
            for (Computer o : c.network().computers()) {
                if (o.getId() == id && o.isOn()) {
                    o.queueEvent("network_message", (double) c.getId(), copy(msg), protocol);
                    return ret(true);
                }
            }
            return ret(false);
        });
        reg(api, "broadcast", (s, a) -> {
            Object msg = copy(a.length > 0 ? a[0] : null);
            String protocol = optString(a, 1, "broadcast", null);
            int n = 0;
            for (Computer o : c.network().computers()) {
                if (!o.isOn()) continue;
                o.queueEvent("network_message", (double) c.getId(), copy(msg), protocol);
                n++;
            }
            return ret((double) n);
        });
        reg(api, "getEnergyUsage", (s, a) -> c.callMain(() -> {
            double sum = 0;
            for (PowerReport.Entry e : power(c)) sum += e.usage();
            return ret(round(sum));
        }));
        reg(api, "getEnergyDevices", (s, a) -> c.callMain(() -> {
            LuaTable list = new LuaTable();
            int i = 1;
            for (PowerReport.Entry e : power(c)) {
                LuaTable t = new LuaTable();
                t.put("name", e.name());
                t.put("type", e.type());
                t.put("usage", round(e.usage()));
                t.put("on", e.on());
                list.set(i++, t);
            }
            return ret(list);
        }));
        reg(api, "getCooling", (s, a) -> c.callMain(() -> {
            Level level = c.host.getLevel();
            if (level == null) return ret((Object) null);
            CoolingLoops.Status st = CoolingLoops.status(level, c.host.getBlockPos(), 0);
            LuaTable t = new LuaTable();
            t.put("pumps", (double) st.pumps());
            t.put("runningPumps", (double) st.runningPumps());
            t.put("radiators", (double) st.radiators());
            t.put("capacity", Math.round(st.capacity() * 10) / 10.0);
            t.put("waterBlocks", (double) st.waterBlocks());
            t.put("coolant", st.coolant());
            return ret(t);
        }));
        return api;
    }

    private static List<PowerReport.Entry> power(Computer c) {
        Level level = c.host.getLevel();
        return level == null ? List.of() : PowerReport.of(level, c.host.getBlockPos());
    }

    private static double round(double v) {
        return Math.round(v * 10) / 10.0;
    }

    /** Kopiert eine Nachricht (Zahlen, Text, Wahrheitswerte, Tabellen); Funktionen gehen nicht übers Kabel. */
    public static Object copy(Object v) {
        int[] budget = {MAX_VALUES};
        return copy(v, new IdentityHashMap<>(), budget, 0);
    }

    private static Object copy(Object v, Map<LuaTable, LuaTable> seen, int[] budget, int depth) {
        if (v == null || v instanceof Double || v instanceof String || v instanceof Boolean) return v;
        if (v instanceof Number n) return n.doubleValue();
        if (v instanceof LuaTable t) {
            LuaTable done = seen.get(t);
            if (done != null) return done;
            if (depth >= MAX_DEPTH) throw new LuaError(tr("Nachricht ist zu tief verschachtelt"));
            LuaTable out = new LuaTable();
            seen.put(t, out);
            for (Object[] e = t.next(null); e != null; e = t.next(e[0])) {
                if (--budget[0] < 0) throw new LuaError(tr("Nachricht ist zu groß"));
                out.set(copy(e[0], seen, budget, depth + 1), copy(e[1], seen, budget, depth + 1));
            }
            return out;
        }
        throw new LuaError(tr("Kann ") + Lua.type(v) + tr(" nicht übers Netzwerk senden"));
    }
}
