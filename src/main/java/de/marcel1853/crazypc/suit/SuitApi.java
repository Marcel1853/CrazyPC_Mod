package de.marcel1853.crazypc.suit;

import de.marcel1853.crazypc.computer.Apis;
import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.Terminal;
import de.marcel1853.crazypc.gps.GpsNetwork;
import de.marcel1853.crazypc.gps.GpsTablet;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaFunction;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.station.SensorScan;
import de.marcel1853.crazypc.world.BlockMethods;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

import static de.marcel1853.crazypc.Lang.tr;
import static de.marcel1853.crazypc.lua.Args.*;

/** Lua-API {@code suit}; es gibt sie nur in der Technik-Rüstung. */
public final class SuitApi {
    /** Umkreis der Suche nach Wesen. */
    private static final int RANGE = 16;

    private SuitApi() {
    }

    public static void install(LuaTable globals, Computer c) {
        if (c.host instanceof SuitSession s) globals.put("suit", create(c, s));
    }

    private static LuaTable create(Computer c, SuitSession s) {
        LuaTable api = new LuaTable();
        api.put("finish", LuaFunction.of("finish", (l, a) -> {
            s.ended = checkBoolean(a, 0, "finish");   // nicht über runMain: gleich danach geht der Rechner aus
            return ret();
        }));
        lines(api, c, s, SuitPanels.MAIN);
        api.put("panel", LuaFunction.of("panel", (l, a) -> {
            String name = checkString(a, 0, "panel");
            if (name.isEmpty() || name.length() > 16) throw new LuaError(tr("Der Name eines Feldes hat 1 bis 16 Zeichen"));
            LuaTable o = table(a, 4, "panel");
            var place = new SuitPayloads.Place(SuitPanels.anchor(optString(a, 1, "panel", "topleft")), limit(optInt(a, 2, "panel", 0), 4000), limit(optInt(a, 3, "panel", 0), 4000),
                    o != null && o.get("width") instanceof Number n ? Math.max(0, limit(n.intValue(), 400)) : 0,
                    o != null && o.get("scale") instanceof Number n ? (int) (100 * Math.max(0.5, Math.min(3, n.doubleValue()))) : 100,
                    o == null || !Boolean.FALSE.equals(o.get("background")));
            c.runMain(() -> s.panels.place(name, place));
            LuaTable p = new LuaTable();
            lines(p, c, s, name);
            set(p, c, s, "remove", b -> x -> x.panels.remove(name));
            return ret(p);
        }));
        set(api, c, s, "hide", a -> {
            int mask = SuitPanels.mask(a);
            return x -> x.panels.hide(mask, true);
        });
        set(api, c, s, "show", a -> {
            int mask = SuitPanels.mask(a);
            return x -> x.panels.hide(mask, false);
        });
        set(api, c, s, "setFace", a -> {
            SuitFace f = arg(a, 0) instanceof LuaTable t ? SuitFace.own(List.of(t), 1, table(a, 1, "setFace")) : SuitFace.check(optString(a, 0, "setFace", "auto"));
            return x -> x.face = f;
        });
        set(api, c, s, "playFace", a -> {
            LuaTable t = checkTable(a, 0, "playFace");
            List<LuaTable> images = new ArrayList<>();
            for (int i = 1; i <= Math.min(t.length(), SuitFace.MAX_FRAMES + 1); i++) {
                if (!(t.get(i) instanceof LuaTable image)) throw new LuaError(tr("Eine Animation ist eine Liste aus Bildern"));
                images.add(image);
            }
            SuitFace f = SuitFace.own(images, (int) Math.round(20 * Math.min(60, optNumber(a, 1, "playFace", 0.2))), table(a, 2, "playFace"));
            return x -> x.face = f;
        });
        api.put("getFaces", LuaFunction.of("getFaces", (l, a) -> {
            LuaTable t = new LuaTable();
            t.set(1, "auto");
            for (int i = 0; i < SuitFace.NAMES.size(); i++) t.set(i + 2, SuitFace.NAMES.get(i));
            return ret(t);
        }));
        get(api, c, s, "getFace", (p, a) -> ret(s.face.name()));
        get(api, c, s, "setVisor", (p, a) -> {
            if (checkBoolean(a, 0, "setVisor") != open(p)) SuitPower.toggleVisor(p);
            return ret(Suit.wears(p, EquipmentSlot.HEAD));
        });
        get(api, c, s, "isVisorOpen", (p, a) -> ret(open(p)));
        get(api, c, s, "getEnergy", (p, a) -> ret((double) s.getEnergyStored()));
        get(api, c, s, "getMaxEnergy", (p, a) -> ret((double) Suit.CAPACITY));
        get(api, c, s, "getHealth", (p, a) -> ret((double) p.getHealth(), (double) p.getMaxHealth()));
        get(api, c, s, "getFood", (p, a) -> ret((double) p.getFoodData().getFoodLevel()));
        get(api, c, s, "getArmor", (p, a) -> ret((double) p.getArmorValue()));
        get(api, c, s, "getName", (p, a) -> ret(p.getScoreboardName()));
        get(api, c, s, "getPosition", (p, a) -> {
            GpsNetwork.Fix f = GpsTablet.fix(p);
            return f == null ? ret(null, tr("Kein GPS-Empfang")) : ret((double) f.x(), (double) f.y(), (double) f.z(), (double) f.error());
        });
        get(api, c, s, "getModules", (p, a) -> {
            LuaTable t = new LuaTable();
            for (SuitModule m : SuitModule.ALL) if (Suit.wears(p, m.slot) && SuitModules.has(p.getItemBySlot(m.slot), m)) t.put(m.id, SuitModules.on(p.getItemBySlot(m.slot), m));
            return ret(t);
        });
        get(api, c, s, "setModule", (p, a) -> {
            SuitModule m = SuitModule.byName(checkString(a, 0, "setModule"));
            return ret(m != null && SuitModules.set(p, m, !Boolean.FALSE.equals(arg(a, 1))));
        });
        get(api, c, s, "getShield", (p, a) -> ret((double) s.shield.points()));
        get(api, c, s, "scan", (p, a) -> {
            String problem = OreScan.start(p);
            return problem == null ? ret(true) : ret(false, net.minecraft.network.chat.Component.translatable(problem).getString());
        });
        get(api, c, s, "getEntities", (p, a) -> ret(SensorScan.entities(p.serverLevel(), p.blockPosition(), Math.max(1, Math.min(RANGE, optNumber(a, 0, "getEntities", RANGE))),
                optString(a, 1, "getEntities", null))));
        return api;
    }

    /** Befehle, um die Zeilen eines Feldes zu beschreiben. */
    private static void lines(LuaTable t, Computer c, SuitSession s, String panel) {
        set(t, c, s, "setLine", a -> {
            int n = row(a, "setLine");
            var line = new SuitPayloads.Line(SuitSession.cut(optText(a, 1)), color(a, 2, "setLine"), -1);
            return x -> x.panels.line(panel, n, line);
        });
        set(t, c, s, "setBar", a -> {
            int n = row(a, "setBar");
            double share = checkNumber(a, 2, "setBar");
            var line = new SuitPayloads.Line(SuitSession.cut(optText(a, 1)), color(a, 3, "setBar"), (int) Math.round(100 * Math.max(0, Math.min(1, share))));
            return x -> x.panels.line(panel, n, line);
        });
        set(t, c, s, "clear", a -> x -> x.panels.clear(panel));
    }

    private static int limit(int v, int max) {
        return Math.max(-max, Math.min(max, v));
    }

    private static boolean open(ServerPlayer p) {
        return Suit.wears(p, EquipmentSlot.HEAD) && Suit.open(p.getItemBySlot(EquipmentSlot.HEAD));
    }

    /** Prüft sofort, führt danach auf dem Server-Thread aus, ohne das Programm warten zu lassen. */
    private static void set(LuaTable api, Computer c, SuitSession s, String name, Function<Object[], Consumer<SuitSession>> body) {
        api.put(name, LuaFunction.of(name, (l, a) -> {
            Consumer<SuitSession> job = body.apply(a);
            c.runMain(() -> job.accept(s));
            return ret();
        }));
    }

    private interface Getter {
        Object[] get(ServerPlayer p, Object[] args);
    }

    private static void get(LuaTable api, Computer c, SuitSession s, String name, Getter body) {
        BlockMethods.main(api, c, name, a -> body.get(s.player, a));
    }

    private static int row(Object[] a, String name) {
        int n = checkInt(a, 0, name);
        if (n < 1 || n > SuitPanels.LINES) throw new LuaError(tr("Zeile: 1 bis ") + SuitPanels.LINES);
        return n - 1;
    }

    private static String optText(Object[] a, int i) {
        Object v = arg(a, i);
        return v == null ? "" : v instanceof Double d && d == Math.rint(d) && Math.abs(d) < 1e15 ? Long.toString(d.longValue()) : v.toString();
    }

    private static int color(Object[] a, int i, String name) {
        return arg(a, i) == null ? 0xFFEAF2FF : Terminal.PALETTE[Apis.colorIndex(a, i, name)];
    }

    private static LuaTable table(Object[] a, int i, String name) {
        return arg(a, i) == null ? null : checkTable(a, i, name);
    }
}
