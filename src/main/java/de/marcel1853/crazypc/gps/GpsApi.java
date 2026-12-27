package de.marcel1853.crazypc.gps;

import static de.marcel1853.crazypc.Lang.tr;
import static de.marcel1853.crazypc.lua.Args.ret;

import de.marcel1853.crazypc.computer.Computer;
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
            return f == null ? ret(null, tr("Keine GPS-Station in Reichweite")) : ret((double) f.x(), (double) f.y(), (double) f.z(), (double) f.error());
        });
        BlockMethods.main(api, c, "getStations", a -> {
            GpsNetwork.Fix f = GpsNetwork.locate(c);
            return ret(f == null ? 0.0 : (double) f.stations());
        });
        return api;
    }
}
