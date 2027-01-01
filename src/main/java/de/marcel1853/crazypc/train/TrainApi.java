package de.marcel1853.crazypc.train;

import static de.marcel1853.crazypc.Lang.tr;
import static de.marcel1853.crazypc.lua.Args.*;

import de.marcel1853.crazypc.computer.Apis;
import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaFunction;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.world.BlockMethods;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.item.ItemStack;

import java.util.Map;
import java.util.TreeMap;

/** Lua-API {@code train}, nur auf der Automatik-Lok. Das Warten auf die Ankunft steht in rom/apis/train.lua. */
public final class TrainApi {
    private static final int MAX_MESSAGE = 1024;

    private TrainApi() {
    }

    public static void install(LuaTable globals, Computer c) {
        if (c.host instanceof LocoComputer l) globals.put("train", create(c, l));
    }

    private static LuaTable create(Computer c, LocoComputer host) {
        LuaTable m = new LuaTable();
        Locomotive l = host.loco;
        BlockMethods.main(m, c, "start", a -> {
            l.driver.goTo(checkString(a, 0, "start"), TrainControl.power(a, 1, "start"));
            return ret(true);
        });
        BlockMethods.main(m, c, "drive", a -> {
            int percent = optInt(a, 0, "drive", 100);
            if (percent == 0) l.driver.stop();
            else l.driver.drive(percent > 0, Math.clamp(Math.abs(percent), 5, 100) / 100.0);
            return ret(true);
        });
        BlockMethods.main(m, c, "shuttle", a -> {
            l.driver.stay(Math.clamp(optInt(a, 0, "shuttle", l.driver.stay()), 0, 3600));
            l.driver.shuttle(TrainControl.power(a, 1, "shuttle"));
            return ret(true);
        });
        BlockMethods.main(m, c, "stop", a -> {
            l.driver.stop();
            return ret(true);
        });
        BlockMethods.main(m, c, "setTimetable", a -> {
            l.driver.plan(TrainControl.timetable(arg(a, 0)), TrainControl.power(a, 1, "setTimetable"));
            return ret(true);
        });
        BlockMethods.main(m, c, "getInfo", a -> ret(l.describe()));
        BlockMethods.main(m, c, "getState", a -> ret(l.driver.state()));
        BlockMethods.main(m, c, "getStation", a -> ret(l.driver.station().isEmpty() ? null : l.driver.station()));
        BlockMethods.main(m, c, "getTarget", a -> ret(l.driver.target().isEmpty() ? null : l.driver.target()));
        BlockMethods.main(m, c, "getStations", a -> ret(TrainControl.stations(l.level())));
        BlockMethods.main(m, c, "getEnergy", a -> ret((double) l.energy()));
        BlockMethods.main(m, c, "getMaxEnergy", a -> ret((double) Locomotive.CAPACITY));
        BlockMethods.main(m, c, "getCargo", a -> cargo(l));
        BlockMethods.main(m, c, "couple", a -> ret((double) l.train.couple()));
        BlockMethods.main(m, c, "uncouple", a -> ret((double) l.train.uncouple(optInt(a, 0, "uncouple", 0))));
        BlockMethods.main(m, c, "setName", a -> {
            l.setCustomName(Component.literal(TrainControl.name(a, 0)));
            return ret(l.label());
        });
        BlockMethods.main(m, c, "send", a -> {
            l.reportToControls("train_message", message(a, 0));
            return ret(true);
        });
        BlockMethods.main(m, c, "finish", a -> {   // nach einem Fehler nicht führerlos weiterfahren
            if (!checkBoolean(a, 0, "finish")) l.driver.stop();
            return ret();
        });
        m.put("openTab", LuaFunction.of("openTab", (s, a) -> ret(Apis.termApi(host.log.open(checkString(a, 0, "tab")).screen()))));
        return m;
    }

    static String message(Object[] a, int i) {
        String s = checkString(a, i, "send");
        if (s.length() > MAX_MESSAGE) throw new LuaError(tr("Eine Nachricht hat höchstens 1024 Zeichen"));
        return s;
    }

    /** Ladung aller Loren zusammen: Tabelle aus Name und Anzahl, dazu wie voll die Fächer sind, in Prozent. */
    private static Object[] cargo(Locomotive l) {
        Map<String, Integer> sum = new TreeMap<>();
        int slots = 0, used = 0;
        for (AbstractMinecart cart : l.train.wagons()) {
            if (!(cart instanceof Container box)) continue;
            slots += box.getContainerSize();
            for (int i = 0; i < box.getContainerSize(); i++) {
                ItemStack s = box.getItem(i);
                if (s.isEmpty()) continue;
                used++;
                sum.merge(BuiltInRegistries.ITEM.getKey(s.getItem()).toString(), s.getCount(), Integer::sum);
            }
        }
        LuaTable t = new LuaTable();
        sum.forEach((name, n) -> t.put(name, (double) n));
        return ret(t, slots == 0 ? 0.0 : Math.floor(used * 100.0 / slots));
    }
}
