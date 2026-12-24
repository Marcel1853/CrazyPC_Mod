package de.marcel1853.crazypc.enet;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.NetworkApi;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaFunction;
import de.marcel1853.crazypc.lua.LuaTable;

import java.util.List;

import static de.marcel1853.crazypc.lua.Args.*;

/**
 * Lua-API {@code enet}: Funknachrichten über das Ender-Netz. Braucht ein Funkgerät am Computer (an einer Seite oder
 * übers Kabel) und {@code enet.open()}. Ankommende Nachrichten lösen {@code enet_message(absenderId, nachricht,
 * protokoll, verschlüsselt)} aus. Wer mitlesen kann, regelt {@link EnetCrypt}. {@code enet.receive} kommt aus /rom/apis/enet.lua.
 */
public final class EnetApi {
    private EnetApi() {
    }

    private static void reg(LuaTable t, String name, LuaFunction.Body body) {
        t.put(name, LuaFunction.of(name, body));
    }

    public static LuaTable create(Computer c) {
        EnetState st = EnetState.reset(c);
        LuaTable api = new LuaTable();
        reg(api, "isAvailable", (s, a) -> c.callMain(() -> ret(!EnetNetwork.radiosOf(c).isEmpty())));
        reg(api, "getRange", (s, a) -> c.callMain(() -> {
            int best = 0;
            for (RadioBlockEntity r : EnetNetwork.radiosOf(c)) best = Math.max(best, r.range());
            return ret((double) best);
        }));
        reg(api, "open", (s, a) -> c.callMain(() -> {
            boolean any = !EnetNetwork.radiosOf(c).isEmpty();
            if (any) st.open = true;
            return ret(any);
        }));
        reg(api, "close", (s, a) -> {
            st.open = false;
            return ret();
        });
        reg(api, "isOpen", (s, a) -> ret(st.open));
        reg(api, "setKey", (s, a) -> {
            String key = a.length > 0 && a[0] != null ? checkString(a, 0, "setKey") : null;
            st.key = key == null || key.isEmpty() ? null : key;
            return ret();
        });
        reg(api, "isEncrypted", (s, a) -> c.callMain(() -> ret(EnetCrypt.encrypts(c))));
        reg(api, "send", (s, a) -> {
            int id = checkInt(a, 0, "send");
            Object msg = NetworkApi.copy(a.length > 1 ? a[1] : null);
            String protocol = optString(a, 2, "send", null);
            return send(c, st, id, msg, protocol);
        });
        reg(api, "broadcast", (s, a) -> {
            Object msg = NetworkApi.copy(a.length > 0 ? a[0] : null);
            String protocol = optString(a, 1, "broadcast", null);
            return send(c, st, -1, msg, protocol);
        });
        reg(api, "host", (s, a) -> {
            String protocol = checkString(a, 0, "host");
            String hostname = checkString(a, 1, "host");
            if (hostname.equals("localhost")) throw new LuaError(tr("host: \"localhost\" ist reserviert"));
            st.hosts.put(protocol, hostname);
            return ret();
        });
        reg(api, "unhost", (s, a) -> {
            st.hosts.remove(checkString(a, 0, "unhost"));
            return ret();
        });
        reg(api, "lookup", (s, a) -> {
            String protocol = checkString(a, 0, "lookup");
            String hostname = optString(a, 1, "lookup", null);
            List<Integer> ids = c.callMain(() -> {
                requireOpen(c, st);
                EnetNetwork.Message m = EnetNetwork.message(c, -1, null, protocol);
                return EnetNetwork.lookup(c, EnetNetwork.radiosOf(c), m, hostname);
            });
            if (hostname != null) {
                // Eigener Rechner zählt auch
                if (hostname.equals(st.hosts.get(protocol)) || hostname.equals("localhost")) return ret((double) c.getId());
                return ret(ids.isEmpty() ? null : (double) ids.get(0));
            }
            Object[] out = new Object[ids.size()];
            for (int i = 0; i < out.length; i++) out[i] = (double) ids.get(i);
            return out;
        });
        return api;
    }

    private static void requireOpen(Computer c, EnetState st) {
        if (!st.open) throw new LuaError(tr("Ender-Netz ist nicht geöffnet – erst enet.open() aufrufen"));
        if (EnetNetwork.radiosOf(c).isEmpty()) throw new LuaError(tr("Kein Funkgerät mit Strom angeschlossen"));
    }

    private static Object[] send(Computer c, EnetState st, int target, Object msg, String protocol) {
        return c.callMain(() -> {
            requireOpen(c, st);
            EnetNetwork.Message m = EnetNetwork.message(c, target, msg, protocol);
            int n = EnetNetwork.transmit(c, EnetNetwork.radiosOf(c), m, true);
            return target < 0 ? ret((double) n) : ret(n > 0);
        });
    }
}
