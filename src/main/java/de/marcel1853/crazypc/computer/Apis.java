package de.marcel1853.crazypc.computer;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.config.CrazyConfig;
import de.marcel1853.crazypc.lua.Coroutine;
import de.marcel1853.crazypc.lua.Lua;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaFunction;
import de.marcel1853.crazypc.lua.LuaState;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.security.ReadOnlyPeripheral;

import java.util.List;

import static de.marcel1853.crazypc.lua.Args.*;

/** Die Java-seitigen Lua-APIs eines Computers. */
public final class Apis {
    private Apis() {
    }

    static void reg(LuaTable t, String name, LuaFunction.Body body) {
        t.put(name, LuaFunction.of(name, body));
    }

    public static void install(Computer c, LuaState L) {
        LuaTable G = L.globals;
        G.put("term", termApi(c.terminal));
        G.put("fs", FsApi.create(c));
        G.put("os", osApi(c));
        LuaTable rs = redstoneApi(c);
        G.put("redstone", rs);
        G.put("rs", rs);
        G.put("peripheral", peripheralApi(c));
        G.put("hw", hwApi(c));
        G.put("gpu", GpuApi.create(c));
        G.put("network", NetworkApi.create(c));
        G.put("http", HttpApi.create(c));
        L.onLoad = c.trust::load;
        G.put("web", de.marcel1853.crazypc.web.WebApi.create(c));
        G.put("music", MusicApi.create(c));
        G.put("unicode", Unicode.create());
        G.put("broadcast", de.marcel1853.crazypc.enet.BroadcastApi.create(c));
        G.put("enet", de.marcel1853.crazypc.enet.EnetApi.create(c));
        G.put("gps", de.marcel1853.crazypc.gps.GpsApi.create(c));
        de.marcel1853.crazypc.robot.RobotApi.install(G, c);
        de.marcel1853.crazypc.train.TrainApi.install(G, c);
        de.marcel1853.crazypc.suit.SuitApi.install(G, c);
        de.marcel1853.crazypc.world.ApiBridge.addLibraries(G, c);
    }

    // ==================================================================
    // term (auch für Monitore)
    // ==================================================================

    public static int colorIndex(Object[] a, int i, String fname) {
        double v = checkNumber(a, i, fname);
        int n = (int) v;
        if (n <= 0) throw new LuaError("bad argument #" + (i + 1) + " to '" + fname + "' (invalid color)");
        return Math.min(15, Integer.numberOfTrailingZeros(n));
    }

    public static LuaTable termApi(Terminal t) {
        LuaTable api = new LuaTable();
        reg(api, "write", (s, a) -> {
            t.write(a.length > 0 ? Lua.tostring(s, a[0]) : "");
            return Lua.NONE;
        });
        reg(api, "blit", (s, a) -> {
            String text = checkString(a, 0, "blit"), f = checkString(a, 1, "blit"), b = checkString(a, 2, "blit");
            if (f.length() != text.length() || b.length() != text.length()) throw new LuaError("Arguments must be the same length");
            t.blit(text, f, b);
            return Lua.NONE;
        });
        reg(api, "clear", (s, a) -> {
            t.clear();
            return Lua.NONE;
        });
        reg(api, "clearLine", (s, a) -> {
            t.clearLine();
            return Lua.NONE;
        });
        reg(api, "getCursorPos", (s, a) -> ret((double) (t.getCursorX() + 1), (double) (t.getCursorY() + 1)));
        reg(api, "setCursorPos", (s, a) -> {
            t.setCursorPos(checkInt(a, 0, "setCursorPos") - 1, checkInt(a, 1, "setCursorPos") - 1);
            return Lua.NONE;
        });
        reg(api, "setCursorBlink", (s, a) -> {
            t.setCursorBlink(checkBoolean(a, 0, "setCursorBlink"));
            return Lua.NONE;
        });
        reg(api, "getCursorBlink", (s, a) -> ret(t.getCursorBlink()));
        reg(api, "getSize", (s, a) -> ret((double) t.getWidth(), (double) t.getHeight()));
        reg(api, "scroll", (s, a) -> {
            t.scroll(checkInt(a, 0, "scroll"));
            return Lua.NONE;
        });
        LuaFunction setText = LuaFunction.of("setTextColor", (s, a) -> {
            t.setTextColor(colorIndex(a, 0, "setTextColor"));
            return Lua.NONE;
        });
        LuaFunction setBg = LuaFunction.of("setBackgroundColor", (s, a) -> {
            t.setBackgroundColor(colorIndex(a, 0, "setBackgroundColor"));
            return Lua.NONE;
        });
        LuaFunction getText = LuaFunction.of("getTextColor", (s, a) -> ret((double) (1 << t.getTextColor())));
        LuaFunction getBg = LuaFunction.of("getBackgroundColor", (s, a) -> ret((double) (1 << t.getBackgroundColor())));
        LuaFunction isColor = LuaFunction.of("isColor", (s, a) -> ret(t.isColor()));
        api.put("setTextColor", setText);
        api.put("setTextColour", setText);
        api.put("setBackgroundColor", setBg);
        api.put("setBackgroundColour", setBg);
        api.put("getTextColor", getText);
        api.put("getTextColour", getText);
        api.put("getBackgroundColor", getBg);
        api.put("getBackgroundColour", getBg);
        api.put("isColor", isColor);
        api.put("isColour", isColor);
        reg(api, "getLine", (s, a) -> ret(t.getLine(checkInt(a, 0, "getLine") - 1)));
        return api;
    }

    // ==================================================================
    // os (native Teile; Rest im BIOS)
    // ==================================================================

    private static LuaTable osApi(Computer c) {
        LuaTable api = new LuaTable();
        reg(api, "pullEventRaw", (s, a) -> {
            if (s.currentCoroutine() != null) return Coroutine.yield(s, a);
            return c.pullEvent(s);
        });
        reg(api, "queueEvent", (s, a) -> {
            checkString(a, 0, "queueEvent");
            c.queueEvent(a.clone());
            return Lua.NONE;
        });
        reg(api, "startTimer", (s, a) -> ret((double) c.startTimer(checkNumber(a, 0, "startTimer"))));
        reg(api, "cancelTimer", (s, a) -> {
            c.cancelTimer(checkInt(a, 0, "cancelTimer"));
            return Lua.NONE;
        });
        ClockApi.install(api, c);
        de.marcel1853.crazypc.world.ProgramRunner.install(api, c);
        reg(api, "translate", (s, a) -> ret(tr(checkString(a, 0, "translate"))));
        reg(api, "getLanguage", (s, a) -> ret(de.marcel1853.crazypc.Lang.german() ? "de" : "en"));
        reg(api, "clock", (s, a) -> ret(c.getTicksRunning() * 0.05));
        reg(api, "time", (s, a) -> {
            if (arg(a, 0) instanceof LuaTable t) return ret(ClockApi.seconds(t, java.time.ZoneId.systemDefault()));
            String kind = optString(a, 0, "time", "ingame");
            if (kind.equals("utc") || kind.equals("local")) {
                java.time.LocalTime t = kind.equals("utc") ? java.time.LocalTime.now(java.time.ZoneOffset.UTC) : java.time.LocalTime.now();
                return ret(t.toSecondOfDay() / 3600.0);
            }
            double t = ((c.dayTime + 6000) % 24000) / 1000.0;
            return ret(t);
        });
        reg(api, "day", (s, a) -> ret((double) c.day + 1));
        reg(api, "epoch", (s, a) -> {
            String kind = optString(a, 0, "epoch", "ingame");
            if (kind.equals("utc") || kind.equals("local")) return ret((double) System.currentTimeMillis());
            return ret((double) (c.dayTime * 3600L));
        });
        reg(api, "getComputerID", (s, a) -> ret((double) c.getId()));
        api.put("computerID", api.get("getComputerID"));
        reg(api, "getDriveID", (s, a) -> {
            Hardware hw = c.hardware();
            return ret(hw == null || hw.storage() == null || hw.storageId() < 0 ? null : (double) hw.storageId());   // so heißt auch der Ordner in der Welt
        });
        reg(api, "getComputerLabel", (s, a) -> ret(c.host.getLabel()));
        api.put("computerLabel", api.get("getComputerLabel"));
        reg(api, "setComputerLabel", (s, a) -> {
            String label = a.length > 0 && a[0] != null ? checkString(a, 0, "setComputerLabel") : null;
            c.runMain(() -> c.host.setLabel(label));
            return Lua.NONE;
        });
        reg(api, "shutdown", (s, a) -> {
            c.requestShutdown(false);
            while (true) c.pullEvent(s);
        });
        reg(api, "reboot", (s, a) -> {
            c.requestShutdown(true);
            while (true) c.pullEvent(s);
        });
        return api;
    }

    // ==================================================================
    // redstone
    // ==================================================================

    private static LuaTable redstoneApi(Computer c) {
        LuaTable api = new LuaTable();
        reg(api, "getSides", (s, a) -> {
            LuaTable t = new LuaTable();
            for (int i = 0; i < Computer.SIDES.length; i++) t.set(i + 1, Computer.SIDES[i]);
            return ret(t);
        });
        reg(api, "getInput", (s, a) -> ret(c.getInput(Computer.sideIndex(checkString(a, 0, "getInput"))) > 0));
        reg(api, "getAnalogInput", (s, a) -> ret((double) c.getInput(Computer.sideIndex(checkString(a, 0, "getAnalogInput")))));
        reg(api, "getOutput", (s, a) -> ret(c.getOutput(Computer.sideIndex(checkString(a, 0, "getOutput"))) > 0));
        reg(api, "getAnalogOutput", (s, a) -> ret((double) c.getOutput(Computer.sideIndex(checkString(a, 0, "getAnalogOutput")))));
        reg(api, "setOutput", (s, a) -> {
            c.setOutput(Computer.sideIndex(checkString(a, 0, "setOutput")), checkBoolean(a, 1, "setOutput") ? 15 : 0);
            return Lua.NONE;
        });
        reg(api, "setAnalogOutput", (s, a) -> {
            c.setOutput(Computer.sideIndex(checkString(a, 0, "setAnalogOutput")), checkInt(a, 1, "setAnalogOutput"));
            return Lua.NONE;
        });
        api.put("getAnalogueInput", api.get("getAnalogInput"));
        api.put("getAnalogueOutput", api.get("getAnalogOutput"));
        api.put("setAnalogueOutput", api.get("setAnalogOutput"));
        return api;
    }

    // ==================================================================
    // peripheral
    // ==================================================================

    /** Methoden eines Geräts, die nur gehen, solange der Computer es noch benutzen darf – auch wenn das Programm sie sich gemerkt hat. */
    private static LuaTable connected(Computer c, String side, Peripheral p) {
        LuaTable all = p.createMethods(c, side), out = new LuaTable();
        Object[] known = {p.identity(), all, p instanceof ReadOnlyPeripheral};   // Gerät und seine Methoden; nach Ab- und Aufbau steht dort ein neues
        for (Object[] e = all.next(null); e != null; e = all.next(e[0])) {
            Object name = e[0], fn = e[1];
            out.set(e[0], !(fn instanceof LuaFunction f) ? fn : LuaFunction.of(f.name, (s, a) -> {
                Peripheral now = c.getPeripheral(side);
                if (now == null || now instanceof ReadOnlyPeripheral && !(p instanceof ReadOnlyPeripheral)) throw new LuaError(tr("Kein Gerät „") + side + "“");
                Object id = now.identity(), readOnly = now instanceof ReadOnlyPeripheral;
                if (id != known[0] || !readOnly.equals(known[2])) {
                    if (!now.getPeripheralType().equals(p.getPeripheralType())) throw new LuaError(tr("Kein Gerät „") + side + "“");
                    known[1] = now.createMethods(c, side);
                    known[0] = id;
                    known[2] = readOnly;
                }
                Object method = ((LuaTable) known[1]).get(name);
                if (method == null) throw new LuaError(tr("Keine Methode ") + name);
                return Lua.call(s, method, a);
            }));
        }
        return out;
    }

    private static LuaTable peripheralApi(Computer c) {
        LuaTable api = new LuaTable();
        reg(api, "getNames", (s, a) -> {
            LuaTable t = new LuaTable();
            int i = 1;
            for (String name : c.peripheralNames()) t.set(i++, name);
            return ret(t);
        });
        reg(api, "isPresent", (s, a) -> ret(c.getPeripheral(checkString(a, 0, "isPresent")) != null));
        reg(api, "getType", (s, a) -> {
            Peripheral p = c.getPeripheral(checkString(a, 0, "getType"));
            return ret(p == null ? null : p.getPeripheralType());
        });
        reg(api, "hasType", (s, a) -> {
            Peripheral p = c.getPeripheral(checkString(a, 0, "hasType"));
            String type = checkString(a, 1, "hasType");
            return ret(p == null ? null : (Object) (p.getPeripheralType().equals(type) || p.extraTypes().contains(type)));
        });
        reg(api, "wrap", (s, a) -> {
            String side = checkString(a, 0, "wrap");
            Peripheral p = c.getPeripheral(side);
            return ret(p == null ? null : connected(c, side, p));
        });
        reg(api, "getMethods", (s, a) -> {
            String side = checkString(a, 0, "getMethods");
            Peripheral p = c.getPeripheral(side);
            if (p == null) return ret((Object) null);
            LuaTable m = p.createMethods(c, side);
            LuaTable names = new LuaTable();
            int i = 1;
            for (Object[] e = m.next(null); e != null; e = m.next(e[0])) names.set(i++, e[0]);
            return ret(names);
        });
        reg(api, "call", (s, a) -> {
            String side = checkString(a, 0, "call");
            String method = checkString(a, 1, "call");
            Peripheral p = c.getPeripheral(side);
            if (p == null) throw new LuaError(tr("Kein Gerät „") + side + "“");
            Object fn = p.createMethods(c, side).get(method);
            if (fn == null) throw new LuaError(tr("Keine Methode ") + method);
            return Lua.call(s, fn, java.util.Arrays.copyOfRange(a, 2, a.length));
        });
        return api;
    }

    // ==================================================================
    // hw – Hardware, Auslastung, Energie, Temperatur
    // ==================================================================

    private static LuaTable hwApi(Computer c) {
        LuaTable api = new LuaTable();
        reg(api, "getCpuUsage", (s, a) -> ret(Math.round(c.getCpuUsage() * 1000) / 10.0));
        reg(api, "getCpuSpeed", (s, a) -> ret((double) c.hardware().stepsPerTick()));
        reg(api, "getRamUsed", (s, a) -> ret((double) c.getRamUsed()));
        reg(api, "getRamTotal", (s, a) -> ret((double) c.hardware().ramBytes()));
        reg(api, "getRamUsage", (s, a) -> ret(Math.min(100.0, Math.round(c.getRamUsed() * 1000.0 / Math.max(1, c.hardware().ramBytes())) / 10.0)));
        reg(api, "getStorageType", (s, a) -> ret(c.hardware().storage() == null ? null : c.hardware().storage().luaName()));
        reg(api, "getTemperature", (s, a) -> ret(Math.round(c.host.getTemperature() * 10) / 10.0));
        reg(api, "getMaxTemperature", (s, a) -> ret(ComputerHeat.DAMAGE_TEMP));
        reg(api, "isHeatEnabled", (s, a) -> ret(CrazyConfig.heatEnabled()));
        reg(api, "getEnergy", (s, a) -> ret((double) c.host.getEnergyStored()));
        reg(api, "getEnergyCapacity", (s, a) -> ret((double) c.host.getEnergyCapacity()));
        reg(api, "getEnergyUsage", (s, a) -> ret(Math.round(c.host.getEnergyUsage() * 10) / 10.0));
        reg(api, "getDeviceEnergyUsage", (s, a) -> ret(Math.round(c.host.getDeviceUsage() * 10) / 10.0));
        reg(api, "isEnergyEnabled", (s, a) -> ret(CrazyConfig.energyEnabled()));
        reg(api, "getParts", (s, a) -> {
            Hardware hw = c.hardware();
            LuaTable t = new LuaTable();
            t.put("cpu", hw.cpu() == null ? null : hw.cpu().luaName());
            LuaTable ram = new LuaTable();
            for (int i = 0; i < hw.ram().size(); i++) ram.set(i + 1, hw.ram().get(i).luaName());
            t.put("ram", ram);
            t.put("storage", hw.storage() == null ? null : hw.storage().luaName());
            LuaTable cool = new LuaTable();
            for (int i = 0; i < hw.cooling().size(); i++) cool.set(i + 1, hw.cooling().get(i).luaName());
            t.put("cooling", cool);
            t.put("gpu", hw.gpu() == null ? null : hw.gpu().luaName());
            t.put("sound", hw.sound() == null ? null : hw.sound().luaName());
            t.put("expansion", de.marcel1853.crazypc.expansion.ExpansionUnit.names(hw.expansion()));
            return ret(t);
        });
        return api;
    }
}
