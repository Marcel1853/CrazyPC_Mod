package de.marcel1853.crazypc.computer;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.lua.Lua;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaFunction;
import de.marcel1853.crazypc.lua.LuaTable;

import java.util.List;

import static de.marcel1853.crazypc.computer.Apis.reg;
import static de.marcel1853.crazypc.lua.Args.*;

/** Lua-API fs: Dateien und Ordner. */
final class FsApi {
    private FsApi() {
    }

    // ==================================================================
    // fs
    // ==================================================================

    static LuaTable create(Computer c) {
        LuaTable api = new LuaTable();
        reg(api, "list", (s, a) -> {
            c.diskAccess(s);
            List<String> names = c.fileSystem().list(checkString(a, 0, "list"));
            LuaTable t = new LuaTable(names.size(), 0);
            for (int i = 0; i < names.size(); i++) t.set(i + 1, names.get(i));
            return ret(t);
        });
        reg(api, "exists", (s, a) -> ret(c.fileSystem().exists(checkString(a, 0, "exists"))));
        reg(api, "isDir", (s, a) -> ret(c.fileSystem().isDir(checkString(a, 0, "isDir"))));
        reg(api, "isReadOnly", (s, a) -> ret(c.fileSystem().isReadOnly(checkString(a, 0, "isReadOnly"))));
        reg(api, "getName", (s, a) -> ret(FileSystem.getName(checkString(a, 0, "getName"))));
        reg(api, "getDir", (s, a) -> ret(FileSystem.getDir(checkString(a, 0, "getDir"))));
        reg(api, "getDrive", (s, a) -> ret(c.fileSystem().getDrive(checkString(a, 0, "getDrive"))));
        reg(api, "getSize", (s, a) -> ret((double) c.fileSystem().size(checkString(a, 0, "getSize"))));
        reg(api, "getFreeSpace", (s, a) -> ret((double) c.fileSystem().freeSpace(checkString(a, 0, "getFreeSpace"))));
        reg(api, "getCapacity", (s, a) -> ret((double) c.fileSystem().capacity(checkString(a, 0, "getCapacity"))));
        reg(api, "makeDir", (s, a) -> {
            c.diskAccess(s);
            c.fileSystem().makeDir(checkString(a, 0, "makeDir"));
            return Lua.NONE;
        });
        reg(api, "delete", (s, a) -> {
            c.diskAccess(s);
            c.fileSystem().delete(checkString(a, 0, "delete"));
            return Lua.NONE;
        });
        reg(api, "copy", (s, a) -> {
            c.diskAccess(s);
            c.fileSystem().copy(checkString(a, 0, "copy"), checkString(a, 1, "copy"));
            return Lua.NONE;
        });
        reg(api, "transfer", (s, a) -> {
            c.diskAccess(s);
            FileSystem.Transfer t = c.fileSystem().transfer(checkString(a, 0, "transfer"), checkString(a, 1, "transfer"));
            return ret((double) t.copied(), (double) t.skipped());
        });
        reg(api, "move", (s, a) -> {
            c.diskAccess(s);
            c.fileSystem().move(checkString(a, 0, "move"), checkString(a, 1, "move"));
            return Lua.NONE;
        });
        reg(api, "combine", (s, a) -> {
            String r = checkString(a, 0, "combine");
            for (int i = 1; i < a.length; i++) r = FileSystem.combine(r, checkString(a, i, "combine"));
            return ret(FileSystem.sanitize(r));
        });
        reg(api, "open", (s, a) -> {
            String path = checkString(a, 0, "open");
            String mode = checkString(a, 1, "open");
            c.diskAccess(s);
            try {
                return ret(openFile(c, path, mode));
            } catch (LuaError e) {
                return ret(null, e.getMessage());
            }
        });
        return api;
    }

    private static LuaTable openFile(Computer c, String path, String mode) {
        FileSystem fs = c.fileSystem();
        LuaTable h = new LuaTable();
        boolean[] closed = {false};
        switch (mode.replace("b", "")) {
            case "r" -> {
                String text = fs.read(path);
                c.trust.read(path, text, fs.author(path));
                return reader(text);
            }
            case "w", "a" -> {
                if (fs.isReadOnly(path)) throw new LuaError("/" + FileSystem.sanitize(path) + tr(": Zugriff verweigert"));
                if (fs.exists(path) && fs.isDir(path)) throw new LuaError("/" + FileSystem.sanitize(path) + tr(": Ist ein Verzeichnis"));
                boolean append = mode.startsWith("a");
                StringBuilder buf = new StringBuilder();
                if (!append) fs.write(path, "", false);
                LuaFunction flush = LuaFunction.of("flush", (s, a) -> {
                    if (buf.length() > 0) {
                        c.diskAccess(s);
                        fs.write(path, buf.toString(), true);
                        buf.setLength(0);
                    }
                    return Lua.NONE;
                });
                reg(h, "write", (s, a) -> {
                    if (closed[0]) throw new LuaError("attempt to use a closed file");
                    buf.append(Lua.tostring(s, arg(a, 0)));
                    s.checkStringLength(buf.length());
                    return Lua.NONE;
                });
                reg(h, "writeLine", (s, a) -> {
                    if (closed[0]) throw new LuaError("attempt to use a closed file");
                    buf.append(Lua.tostring(s, arg(a, 0))).append('\n');
                    s.checkStringLength(buf.length());
                    return Lua.NONE;
                });
                h.put("flush", flush);
                reg(h, "close", (s, a) -> {
                    if (!closed[0]) {
                        flush.call(s, Lua.NONE);
                        closed[0] = true;
                        if (de.marcel1853.crazypc.api.CrazyPcApi.isProgram(path)) c.runMain(() -> c.host.programSaved());
                    }
                    return Lua.NONE;
                });
                return h;
            }
            default -> throw new LuaError(tr("Ungültiger Modus: ") + mode);
        }
    }

    /** Lesegriff für einen Text (Datei oder Internet): readAll, readLine, read, close. */
    static LuaTable reader(String content) {
        LuaTable h = new LuaTable();
        boolean[] closed = {false};
        int[] pos = {0};
        reg(h, "readAll", (s, a) -> {
            if (closed[0]) throw new LuaError("attempt to use a closed file");
            if (pos[0] >= content.length()) return ret((Object) null);
            String r = content.substring(pos[0]);
            pos[0] = content.length();
            return ret(r);
        });
        reg(h, "readLine", (s, a) -> {
            if (closed[0]) throw new LuaError("attempt to use a closed file");
            if (pos[0] >= content.length()) return ret((Object) null);
            int nl = content.indexOf('\n', pos[0]);
            boolean keep = optBoolean(a, 0, false);
            String line;
            if (nl < 0) {
                line = content.substring(pos[0]);
                pos[0] = content.length();
            } else {
                line = content.substring(pos[0], keep ? nl + 1 : nl);
                pos[0] = nl + 1;
            }
            if (!keep && line.endsWith("\r")) line = line.substring(0, line.length() - 1);
            return ret(line);
        });
        reg(h, "read", (s, a) -> {
            if (closed[0]) throw new LuaError("attempt to use a closed file");
            if (pos[0] >= content.length()) return ret((Object) null);
            int n = optInt(a, 0, "read", 1);
            int end = Math.min(content.length(), pos[0] + Math.max(1, n));
            String r = content.substring(pos[0], end);
            pos[0] = end;
            return ret(r);
        });
        reg(h, "close", (s, a) -> {
            closed[0] = true;
            return Lua.NONE;
        });
        return h;
    }
}
