package de.marcel1853.crazypc.enet;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.NetworkApi;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaFunction;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.music.MusicBroadcast;

import java.util.Random;

import static de.marcel1853.crazypc.lua.Args.*;

/**
 * Lua-API {@code broadcast}: Daten und Bilder auf einer Frequenz (1–99) senden und empfangen. Ankommendes löst
 * {@code broadcast_message(frequenz, daten, qualität, absenderId)} aus. {@code broadcast.receive} kommt aus /rom/apis.
 */
public final class BroadcastApi {
    private BroadcastApi() {
    }

    private static void reg(LuaTable t, String name, LuaFunction.Body body) {
        t.put(name, LuaFunction.of(name, body));
    }

    private static int frequency(Object[] a, String name) {
        int f = checkInt(a, 0, name);
        if (f < MusicBroadcast.MIN_FREQ || f > MusicBroadcast.MAX_FREQ) throw new LuaError(name + tr(": Frequenz muss zwischen 1 und 99 liegen"));
        return f;
    }

    public static LuaTable create(Computer c) {
        DataBroadcast.State st = DataBroadcast.reset(c);
        Random random = new Random();
        LuaTable api = new LuaTable();
        reg(api, "getBandwidth", (s, a) -> c.callMain(() -> ret((double) DataBroadcast.bandwidth(c))));
        reg(api, "getSize", (s, a) -> ret((double) DataBroadcast.size(NetworkApi.copy(arg(a, 0)))));
        reg(api, "open", (s, a) -> {
            int f = frequency(a, "open");
            if (!st.open.contains(f) && st.open.size() >= DataBroadcast.MAX_OPEN) {
                throw new LuaError(tr("open: höchstens ") + DataBroadcast.MAX_OPEN + tr(" Frequenzen gleichzeitig"));
            }
            st.open.add(f);
            return ret(c.callMain(() -> !EnetNetwork.radiosOf(c).isEmpty()));
        });
        reg(api, "close", (s, a) -> {
            if (arg(a, 0) == null) st.open.clear();
            else st.open.remove(frequency(a, "close"));
            return ret();
        });
        reg(api, "isOpen", (s, a) -> ret(st.open.contains(frequency(a, "isOpen"))));
        reg(api, "send", (s, a) -> {
            int f = frequency(a, "send");
            Object data = NetworkApi.copy(arg(a, 1));
            int bytes = DataBroadcast.size(data);
            if (bytes > DataBroadcast.MAX_BYTES) return ret(false, tr("Zu groß: ") + bytes + tr(" von höchstens ") + DataBroadcast.MAX_BYTES + " Bytes");
            // Ist die Leitung noch belegt, wartet das Programm (jeder Versuch dauert einen Tick)
            while (true) {
                Object[] done = c.callMain(() -> {
                    int bw = DataBroadcast.bandwidth(c);
                    if (bw == 0) return ret(false, tr("Kein Funkgerät mit Strom angeschlossen"));
                    if (!DataBroadcast.reserve(st, c.host.getLevel().getGameTime(), bytes, bw)) return null;
                    DataBroadcast.send(c, f, data, random);
                    return ret(true);
                });
                if (done != null) return done;
            }
        });
        return api;
    }
}
