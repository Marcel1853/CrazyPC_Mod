package de.marcel1853.crazypc.netdev;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.conduit.WiredNetworks;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaFunction;
import de.marcel1853.crazypc.lua.LuaTable;
import net.minecraft.world.item.DyeColor;

import static de.marcel1853.crazypc.lua.Args.*;

/** Lua-Methoden der Netzwerkgeräte. Alles, was Kabel oder Einstellungen berührt, läuft auf dem Server-Thread. */
final class NetDeviceLua {
    private NetDeviceLua() {
    }

    private static final String[] SIDES = {"off", "a", "b"};
    private static final String[] RULES = {"messages", "devices", "storage"};   // Reihenfolge wie die Bits in WiredNetworks

    private static void reg(LuaTable t, String name, LuaFunction.Body body) {
        t.put(name, LuaFunction.of(name, body));
    }

    static LuaTable methods(NetDevice d, Computer c) {
        LuaTable m = new LuaTable();
        reg(m, "isWorking", (s, a) -> c.callMain(() -> ret(d.working())));
        reg(m, "isPowered", (s, a) -> c.callMain(() -> ret(d.isPowered())));
        reg(m, "getEnergyUsage", (s, a) -> c.callMain(() -> ret((double) d.usage())));
        switch (d.kind) {
            case SWITCH -> {
                ports(m, d, c);
                reg(m, "setPort", (s, a) -> {
                    int color = color(checkString(a, 0, "setPort"));
                    boolean on = checkBoolean(a, 1, "setPort");
                    return change(c, d, () -> d.config().withOn(color, on));
                });
            }
            case ROUTER -> {
                ports(m, d, c);
                reg(m, "setPort", (s, a) -> {
                    int color = color(checkString(a, 0, "setPort"));
                    int side = index(SIDES, checkString(a, 1, "setPort"), tr("Seite"));
                    return change(c, d, () -> d.config().withSide(color, side));
                });
                reg(m, "getRules", (s, a) -> {
                    LuaTable t = new LuaTable();
                    for (int i = 0; i < RULES.length; i++) t.put(RULES[i], (d.config().rules() & 1 << i) != 0);
                    return ret(t);
                });
                reg(m, "setRule", (s, a) -> {
                    int rule = 1 << index(RULES, checkString(a, 0, "setRule"), tr("Regel"));
                    boolean allow = checkBoolean(a, 1, "setRule");
                    return change(c, d, () -> d.config().withRule(rule, allow));
                });
            }
            case BRIDGE -> {
                reg(m, "getCode", (s, a) -> ret((double) d.config().code()));
                reg(m, "setCode", (s, a) -> {
                    int code = checkInt(a, 0, "setCode");
                    if (code < 0 || code > NetConfig.MAX_CODE) throw new LuaError(tr("Code von 0 bis ") + NetConfig.MAX_CODE);
                    return change(c, d, () -> d.config().withCode(code));
                });
                reg(m, "getDistance", (s, a) -> c.callMain(() -> {
                    int n = d.distance();
                    return ret(n < 0 ? null : (double) n);
                }));
            }
            case STORAGE -> {
                reg(m, "getMountPath", (s, a) -> ret(d.kind.prefix + "_" + Math.max(0, d.config().id())));
                reg(m, "getFreeSpace", (s, a) -> ret((double) d.pool().freeSpace()));
                reg(m, "getCapacity", (s, a) -> ret((double) d.pool().capacity()));
            }
        }
        return m;
    }

    private static Object[] change(Computer c, NetDevice d, java.util.function.Supplier<NetConfig> to) {
        return c.callMain(() -> {
            d.setConfig(to.get());
            return ret(true);
        });
    }

    /** getPorts(): je angeschlossener Kabelfarbe an/aus (Switch) bzw. die Seite (Router). */
    private static void ports(LuaTable m, NetDevice d, Computer c) {
        reg(m, "getPorts", (s, a) -> c.callMain(() -> {
            LuaTable t = new LuaTable();
            int have = d.colors();
            for (int i = 0; i < 16; i++) {
                if ((have & 1 << i) == 0) continue;
                t.put(DyeColor.byId(i).getSerializedName(), d.kind == NetDeviceKind.SWITCH ? d.config().on(i) : SIDES[d.config().side(i)]);
            }
            return ret(t);
        }));
    }

    private static int color(String name) {
        DyeColor c = DyeColor.byName(name, null);
        if (c == null) throw new LuaError(tr("Unbekannte Farbe: ") + name + tr(" (z. B. red, blue, lime)"));
        return c.getId();
    }

    private static int index(String[] names, String name, String what) {
        for (int i = 0; i < names.length; i++) if (names[i].equals(name)) return i;
        throw new LuaError(what + tr(" unbekannt: ") + name + " (" + String.join(", ", names) + ")");
    }
}
