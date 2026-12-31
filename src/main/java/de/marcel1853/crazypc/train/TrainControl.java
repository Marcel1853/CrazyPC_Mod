package de.marcel1853.crazypc.train;

import static de.marcel1853.crazypc.Lang.tr;
import static de.marcel1853.crazypc.lua.Args.*;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.core.init.ModTrains;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.rail.RailSensor;
import de.marcel1853.crazypc.station.DeviceMenu;
import de.marcel1853.crazypc.station.DevicePanel;
import de.marcel1853.crazypc.station.StationBlockEntity;
import de.marcel1853.crazypc.world.BlockMethods;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** Zugleitstelle: Programme sehen und steuern darüber alle Loks des Besitzers in dieser Welt, soweit sie geladen sind. */
public class TrainControl extends StationBlockEntity implements DevicePanel {
    private static final int TRAIN = 1, GOAL = 2, GO = 3, STOP = 4, SHUTTLE = 5;

    /** Im Fenster ausgewählter Zug und Bahnhof. */
    private int shown, goal;

    private static final Map<Level, Set<TrainControl>> ALL = new WeakHashMap<>();

    public TrainControl(BlockPos pos, BlockState state) {
        super(ModTrains.TRAIN_CONTROL_BE.get(), "train_control", pos, state);
    }

    /** Fremde Loks sieht und steuert niemand; Loks ohne Besitzer jeder. */
    private boolean mine(Locomotive l) {
        return l.owner().isNone() || l.owner().id().equals(owner().id());
    }

    private List<Locomotive> trains() {
        List<Locomotive> out = Locomotive.all(level);
        out.removeIf(l -> !mine(l));
        return out;
    }

    static void report(Locomotive l, String event, String station) {
        for (TrainControl c : ALL.getOrDefault(l.level(), Set.of())) if (c.mine(l)) c.event(event, l.label(), station);
    }

    @Override
    protected void tick() {
        if (server().getGameTime() % 20 == 0) setLamp(!trains().isEmpty());
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide()) ALL.computeIfAbsent(level, l -> Collections.newSetFromMap(new IdentityHashMap<>())).add(this);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        Set<TrainControl> s = level == null ? null : ALL.get(level);
        if (s != null) s.remove(this);
    }

    // ------------------------------------------------------------------ Fenster

    @Override
    protected void use(ServerPlayer p) {
        DeviceMenu.open(p, this);
    }

    @Override
    public String wikiPage() {
        return "zuege";
    }

    @Override
    public void rows(Rows r, DeviceMenu menu) {
        List<Locomotive> trains = trains();
        if (trains.isEmpty()) {
            r.word("Zug", "keiner");
            computerRow(r);
            return;
        }
        shown = Math.floorMod(shown, trains.size());
        Locomotive l = trains.get(shown);
        r.step(TRAIN, "Zug", l.label() + " (" + (shown + 1) + "/" + trains.size() + ")");
        r.word("Zustand", TrainPanel.STATES.getOrDefault(l.driver.state(), "fährt"));
        if (!l.driver.station().isEmpty()) r.info("Bahnhof", l.driver.station());
        r.info("Tempo", Math.round(l.train.speed() * 72) + " km/h");
        r.info("Akku", l.energy() * 100L / Locomotive.CAPACITY + " %");
        r.info("Loren", String.valueOf(l.train.wagons().size()));
        List<StationRail> stations = StationRail.all(level);
        if (!stations.isEmpty()) {
            goal = Math.floorMod(goal, stations.size());
            r.step(GOAL, "Ziel", stations.get(goal).stationName());
            r.button(GO, "Losfahren", false);
        }
        if (!stations.isEmpty()) r.button(SHUTTLE, "Alle Bahnhöfe abfahren", false);
        r.button(STOP, "Anhalten", false);
        computerRow(r);
    }

    @Override
    public void action(ServerPlayer p, DeviceMenu menu, int id, String value) {
        if (id == TRAIN) shown += Integer.signum(stepOf(value));
        if (id == GOAL) goal += Integer.signum(stepOf(value));
        List<Locomotive> trains = trains();
        List<StationRail> stations = StationRail.all(level);
        if (trains.isEmpty()) return;
        Locomotive l = trains.get(Math.floorMod(shown, trains.size()));
        if (id == STOP) l.driver.stop();
        if (id == SHUTTLE) l.driver.shuttle(1);
        if (id == GO && !stations.isEmpty()) l.driver.goTo(stations.get(Math.floorMod(goal, stations.size())).stationName(), 1);
    }

    // ------------------------------------------------------------------ Programme

    /** Lok nach Name oder Kennung; ohne Angabe die einzige. */
    private Locomotive find(Object[] a, String fn) {
        List<Locomotive> all = trains();
        if (arg(a, 0) == null) {
            if (all.size() == 1) return all.getFirst();
            throw new LuaError(all.isEmpty() ? tr("Kein Zug in Reichweite") : tr("Mehrere Züge: gib den Namen an"));
        }
        String n = checkString(a, 0, fn);
        for (Locomotive l : all) if (l.label().equalsIgnoreCase(n) || RailSensor.id(l).equals(n)) return l;
        throw new LuaError(tr("Diesen Zug gibt es nicht: ") + n);
    }

    static double power(Object[] a, int i, String fn) {
        return Math.clamp(arg(a, i) == null ? 100 : checkInt(a, i, fn), 5, 100) / 100.0;
    }

    @Override
    public LuaTable createMethods(Computer c, String side) {
        LuaTable m = new LuaTable();
        BlockMethods.main(m, c, "getTrains", a -> {
            LuaTable t = new LuaTable();
            int i = 1;
            for (Locomotive l : trains()) t.set(i++, l.describe());
            return ret(t);
        });
        BlockMethods.main(m, c, "getTrain", a -> ret(find(a, "getTrain").describe()));
        BlockMethods.main(m, c, "getStations", a -> ret(stations(level)));
        BlockMethods.main(m, c, "sendTo", a -> {
            find(a, "sendTo").driver.goTo(checkString(a, 1, "sendTo"), power(a, 2, "sendTo"));
            return ret(true);
        });
        BlockMethods.main(m, c, "drive", a -> {
            String to = arg(a, 1) == null ? "forward" : checkString(a, 1, "drive");
            if (!to.equals("forward") && !to.equals("back")) throw new LuaError(tr("Richtung ist \"forward\" oder \"back\""));
            find(a, "drive").driver.drive(to.equals("forward"), power(a, 2, "drive"));
            return ret(true);
        });
        BlockMethods.main(m, c, "shuttle", a -> {
            Locomotive l = find(a, "shuttle");
            l.driver.stay(Math.clamp(optInt(a, 1, "shuttle", l.driver.stay()), 0, 3600));
            l.driver.shuttle(power(a, 2, "shuttle"));
            return ret(true);
        });
        BlockMethods.main(m, c, "stop", a -> {
            find(a, "stop").driver.stop();
            return ret(true);
        });
        BlockMethods.main(m, c, "setTimetable", a -> {
            find(a, "setTimetable").driver.plan(timetable(arg(a, 1)), power(a, 2, "setTimetable"));
            return ret(true);
        });
        BlockMethods.main(m, c, "couple", a -> ret((double) find(a, "couple").train.couple()));
        BlockMethods.main(m, c, "uncouple", a -> ret((double) find(a, "uncouple").train.uncouple(optInt(a, 1, "uncouple", 0))));
        BlockMethods.main(m, c, "send", a -> {
            Locomotive l = find(a, "send");
            String text = TrainApi.message(a, 1);
            if (!l.computer.isOn()) return ret(false, tr("Auf dieser Lok läuft kein Programm"));
            l.computer.event("train_message", text);
            return ret(true);
        });
        BlockMethods.main(m, c, "setName", a -> {
            String n = name(a, 1);
            find(a, "setName").setCustomName(Component.literal(n));
            return ret(n);
        });
        return m;
    }

    static LuaTable stations(Level level) {
        LuaTable t = new LuaTable();
        int i = 1;
        for (StationRail r : StationRail.all(level)) t.set(i++, station(r));
        return t;
    }

    static String name(Object[] a, int i) {
        String n = checkString(a, i, "setName").strip();
        if (n.isEmpty() || n.length() > StationRail.MAX_NAME) throw new LuaError(tr("Der Name braucht 1 bis 24 Zeichen"));
        return n;
    }

    private static LuaTable station(StationRail r) {
        LuaTable t = new LuaTable();
        t.put("name", r.stationName());
        t.put("x", (double) r.getBlockPos().getX());
        t.put("y", (double) r.getBlockPos().getY());
        t.put("z", (double) r.getBlockPos().getZ());
        t.put("energy", (double) r.energy.getAmountAsInt());
        Locomotive l = r.train();
        if (l != null) t.put("train", l.label());
        return t;
    }

    /** {"A", {station = "B", wait = 20}, {station = "C", wait = "full"}}; nil löscht den Fahrplan. */
    static List<TrainDriver.Entry> timetable(Object v) {
        List<TrainDriver.Entry> out = new ArrayList<>();
        if (v == null) return out;
        if (!(v instanceof LuaTable t)) throw new LuaError(tr("Der Fahrplan ist eine Liste von Bahnhöfen"));
        for (int i = 1; t.get((double) i) != null && i <= 32; i++) {
            Object e = t.get((double) i), name = e instanceof LuaTable row ? row.get("station") : e, wait = e instanceof LuaTable row ? row.get("wait") : null;
            if (!(name instanceof String s) || s.isBlank()) throw new LuaError(tr("Im Fahrplan fehlt der Bahnhof in Zeile ") + i);
            TrainDriver.Wait w = "full".equals(wait) ? TrainDriver.Wait.FULL : "empty".equals(wait) ? TrainDriver.Wait.EMPTY : TrainDriver.Wait.TIME;
            if (w == TrainDriver.Wait.TIME && wait != null && !(wait instanceof Double)) throw new LuaError(tr("wait ist eine Zahl in Sekunden, \"full\" oder \"empty\""));
            out.add(new TrainDriver.Entry(s.replace("\n", " "), w, wait instanceof Double d ? (int) Math.clamp(d, 0, 3600) : 5));
        }
        return out;
    }

    /** Welt geschlossen, siehe {@link de.marcel1853.crazypc.core.WorldMemory}. */
    public static void forgetAll() {
        ALL.clear();
    }
}
