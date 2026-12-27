package de.marcel1853.crazypc.enet;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaFunction;
import de.marcel1853.crazypc.lua.LuaTable;
import net.minecraft.core.registries.BuiltInRegistries;

import java.util.HashSet;
import java.util.Set;

import static de.marcel1853.crazypc.lua.Args.*;

/**
 * Lua-Methoden eines Funkgeräts (peripheral.wrap). Alle Geräte: Zustand, Reichweite, Strom. Antenne, Mast und
 * Ender-Sender zusätzlich die Relais-Einstellungen (eigene Firewall), Mast den Briefkasten, Ender-Sender den Treibstoff.
 */
final class RadioPeripheral {
    private RadioPeripheral() {
    }

    private static void reg(LuaTable t, String name, LuaFunction.Body body) {
        t.put(name, LuaFunction.of(name, body));
    }

    static LuaTable create(RadioBlockEntity r, Computer c) {
        LuaTable m = new LuaTable();
        reg(m, "getKind", (s, a) -> ret(r.kind().name().toLowerCase(java.util.Locale.ROOT)));
        reg(m, "isActive", (s, a) -> ret(r.isActive()));
        reg(m, "getRange", (s, a) -> ret((double) r.range()));
        reg(m, "getEnergy", (s, a) -> ret((double) r.energy.getAmountAsInt()));
        reg(m, "getEnergyCapacity", (s, a) -> ret((double) r.energy.getCapacityAsInt()));
        reg(m, "getEnergyUsage", (s, a) -> ret((double) r.drain()));
        reg(m, "isOpenNetwork", (s, a) -> ret(r.net().isEmpty()));
        reg(m, "setNetwork", (s, a) -> {
            String id = a.length > 0 && a[0] != null ? checkString(a, 0, "setNetwork") : "";
            c.runMain(() -> r.setNet(id));
            return ret();
        });
        if (r.kind().relay) relay(m, r, c);
        if (r.kind() == RadioKind.MAST) {
            reg(m, "getSegments", (s, a) -> ret((double) r.segments()));
            reg(m, "isComplete", (s, a) -> ret(r.isComplete()));
        }
        if (r.kind().chunkLoader) {
            reg(m, "getMailCount", (s, a) -> c.callMain(() -> ret((double) r.mailCount())));
            reg(m, "isChunkLoaded", (s, a) -> ret(r.isChunkLoaded()));
        }
        if (r.kind() == RadioKind.ENDER) {
            reg(m, "getFuel", (s, a) -> c.callMain(() -> {
                LuaTable t = new LuaTable();
                r.tank.items().forEach((k, n) -> t.put(BuiltInRegistries.ITEM.getKey(k.item()).toString(), (double) n));
                return ret(t);
            }));
            reg(m, "getTarget", (s, a) -> c.callMain(() -> ret(r.target() == null ? null : r.target().identifier().toString())));
            reg(m, "getMessagesLeft", (s, a) -> c.callMain(() -> ret(r.tank.messagesLeft() < 0 ? Double.POSITIVE_INFINITY : (double) r.tank.messagesLeft())));
        }
        return m;
    }

    /** Relais: an/aus, nur bestimmte Protokolle, Passwort. */
    private static void relay(LuaTable m, RadioBlockEntity r, Computer c) {
        reg(m, "isRelay", (s, a) -> ret(r.relay));
        reg(m, "setRelay", (s, a) -> {
            boolean on = checkBoolean(a, 0, "setRelay");
            c.runMain(() -> {
                r.relay = on;
                r.setChanged();
            });
            return ret();
        });
        reg(m, "getProtocols", (s, a) -> {
            Set<String> p = r.protocols;
            if (p == null) return ret((Object) null);
            LuaTable t = new LuaTable();
            int i = 1;
            for (String name : p.stream().sorted().toList()) t.set(i++, name);
            return ret(t);
        });
        reg(m, "setProtocols", (s, a) -> {
            Set<String> p = null;
            if (a.length > 0 && a[0] != null) {
                LuaTable t = checkTable(a, 0, "setProtocols");
                p = new HashSet<>();
                for (int i = 1; i <= t.length(); i++) {
                    if (!(t.get(i) instanceof String str)) throw new LuaError(tr("setProtocols: nur Texte erlaubt"));
                    p.add(str);
                }
                p = Set.copyOf(p);
            }
            Set<String> fp = p;
            c.runMain(() -> {
                r.protocols = fp;
                r.setChanged();
            });
            return ret();
        });
        reg(m, "hasPassword", (s, a) -> ret(r.password != null));
        reg(m, "setPassword", (s, a) -> {
            String pw = a.length > 0 && a[0] != null ? checkString(a, 0, "setPassword") : null;
            String fpw = pw == null || pw.isEmpty() ? null : pw;
            c.runMain(() -> {
                r.password = fpw;
                r.setChanged();
            });
            return ret();
        });
    }
}
