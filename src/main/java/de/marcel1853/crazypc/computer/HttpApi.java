package de.marcel1853.crazypc.computer;

import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaTable;

import static de.marcel1853.crazypc.lua.Args.*;

/** Lua-API {@code http} (Aufruf wie bei CC:Tweaked, nur lesen): get, checkURL und resolve. Regeln siehe {@link WebAccess}. */
final class HttpApi {
    private HttpApi() {
    }

    static LuaTable create(Computer c) {
        LuaTable api = new LuaTable();
        Apis.reg(api, "get", (s, a) -> {
            // CC erlaubt auch http.get{url = …}
            String address = a.length > 0 && a[0] instanceof LuaTable t && t.get("url") instanceof String u ? u : checkString(a, 0, "get");
            String text;
            try {
                text = WebAccess.fetch(WebAccess.resolve(address).uri());
            } catch (LuaError e) {
                return ret(null, e.getMessage());
            }
            s.checkStringLength(text.length());
            c.diskAccess(s);
            LuaTable h = FsApi.reader(text);
            Apis.reg(h, "getResponseCode", (s2, a2) -> ret(200.0));
            return ret(h);
        });
        Apis.reg(api, "checkURL", (s, a) -> {
            try {
                WebAccess.check(WebAccess.resolve(checkString(a, 0, "checkURL")).uri());
                return ret(true);
            } catch (LuaError e) {
                return ret(false, e.getMessage());
            }
        });
        Apis.reg(api, "resolve", (s, a) -> {
            try {
                WebAccess.Source src = WebAccess.resolve(checkString(a, 0, "resolve"));
                WebAccess.check(src.uri());
                return ret(src.uri().toString(), src.name());
            } catch (LuaError e) {
                return ret(null, e.getMessage());
            }
        });
        return api;
    }
}
