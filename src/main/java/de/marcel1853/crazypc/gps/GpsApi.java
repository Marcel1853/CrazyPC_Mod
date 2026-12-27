package de.marcel1853.crazypc.gps;

import static de.marcel1853.crazypc.Lang.tr;
import static de.marcel1853.crazypc.lua.Args.ret;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.enet.EnetNetwork;
import de.marcel1853.crazypc.enet.EnetState;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.world.BlockMethods;

/** Lua-API {@code gps}. */
public final class GpsApi {
    private GpsApi() {
    }

    public static LuaTable create(Computer c) {
        LuaTable api = new LuaTable();
        BlockMethods.main(api, c, "locate", a -> {
            GpsNetwork.Fix f = GpsNetwork.locate(c);
            return f == null ? ret(null, tr("Kein GPS-Empfang")) : ret((double) f.x(), (double) f.y(), (double) f.z(), (double) f.error());
        });
        BlockMethods.main(api, c, "getStations", a -> {
            GpsNetwork.Fix f = GpsNetwork.locate(c);
            return ret(f == null ? 0.0 : (double) f.stations());
        });
        BlockMethods.main(api, c, "broadcast", a -> {
            boolean on = a.length == 0 || a[0] == null || !Boolean.FALSE.equals(a[0]);
            EnetState.of(c).gps = on;
            if (!on) return ret(true);
            if (!GpsNetwork.cabled(c)) return ret(false, tr("Keine GPS-Station am Kabel"));
            return EnetNetwork.radiosOf(c).isEmpty() ? ret(false, tr("Kein Funkgerät mit Strom angeschlossen")) : ret(true);
        });
        BlockMethods.main(api, c, "isBroadcasting", a -> ret(EnetState.of(c).gps && GpsNetwork.cabled(c) && !EnetNetwork.radiosOf(c).isEmpty()));
        return api;
    }
}
