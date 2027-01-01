package de.marcel1853.crazypc.compat.create;

import static de.marcel1853.crazypc.Lang.tr;
import static de.marcel1853.crazypc.compat.create.CreateCompat.lower;
import static de.marcel1853.crazypc.compat.create.CreateCompat.type;

import com.simibubi.create.Create;
import com.simibubi.create.content.trains.entity.Train;
import com.simibubi.create.content.trains.observer.TrackObserver;
import com.simibubi.create.content.trains.observer.TrackObserverBlockEntity;
import com.simibubi.create.content.trains.schedule.Schedule;
import com.simibubi.create.content.trains.signal.SignalBlockEntity;
import com.simibubi.create.content.trains.station.GlobalStation;
import com.simibubi.create.content.trains.station.StationBlockEntity;
import de.marcel1853.crazypc.api.BlockAccess;
import de.marcel1853.crazypc.api.LuaApiException;
import de.marcel1853.crazypc.api.LuaArguments;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Map;

/** Bahnhöfe, Signale und Gleissensoren von Create. */
final class CreateTrains {
    private CreateTrains() {
    }

    private static final int MOST_STOPS = 100, SECONDS = 1;   // SECONDS: Creates Zeiteinheit (0 Ticks, 1 Sekunden, 2 Minuten)

    static void register() {
        type("create_station", StationBlockEntity.class, be -> be.getStation() != null, (be, t) -> {
            GlobalStation s = be.getStation();
            t.put("station", s.name);
            Train train = s.getPresentTrain(), next = s.getImminentTrain();
            t.put("trainPresent", train != null);
            if (next != null && next != train) t.put("arriving", next.name.getString());
            if (train == null) return;
            t.put("train", train.name.getString());
            t.put("hasSchedule", train.runtime.getSchedule() != null);
            t.put("hasDriver", train.hasForwardConductor() || train.hasBackwardConductor());
            t.put("passengers", train.countPlayerPassengers());
        }).add("getStationName", (be, a, b) -> be.getStation().name)
                .add("setStationName", (be, a, b) -> be.updateName(a.getString(0)))
                .add("isTrainPresent", (be, a, b) -> be.getStation().getPresentTrain() != null)
                .add("getTrainName", (be, a, b) -> be.getStation().getPresentTrain() instanceof Train t ? t.name.getString() : null)
                .add("assembleTrain", (be, a, b) -> assemble(be))
                .add("disassembleTrain", (be, a, b) -> be.getStation().getPresentTrain() != null && be.tryDisassembleTrain(null))
                .add("sendTrain", (be, a, b) -> plan(be, List.of(a.getString(0)), false, b))
                .add("setSchedule", (be, a, b) -> plan(be, stops(a), a.getBoolean(1, true), b));

        type("create_signal", SignalBlockEntity.class, be -> true, (be, t) -> t.put("signal", lower(be.getState())))
                .add("getSignal", (be, a, b) -> lower(be.getState()))
                .add("setRed", (be, a, b) -> {
                    // wie ein Redstone-Signal am Block; echtes Redstone überschreibt es bei der nächsten Änderung
                    boolean red = a.getBoolean(0);
                    if (b.state().hasProperty(BlockStateProperties.POWERED)) b.level().setBlock(b.pos(), b.state().setValue(BlockStateProperties.POWERED, red), 2);
                    return true;
                });

        type("create_observer", TrackObserverBlockEntity.class, be -> true, (be, t) -> {
            t.put("trainPassing", there(be));
            String name = passing(be);
            if (name != null) t.put("train", name);
        }).add("isTrainPassing", (be, a, b) -> there(be))
                .add("getTrainName", (be, a, b) -> passing(be));
    }

    private static boolean there(TrackObserverBlockEntity be) {
        TrackObserver o = be.getObserver();
        return o != null && o.isActivated();
    }

    private static @Nullable String passing(TrackObserverBlockEntity be) {
        Train t = there(be) && be.getObserver().getCurrentTrain() != null ? Create.RAILWAYS.trains.get(be.getObserver().getCurrentTrain()) : null;
        return t == null ? null : t.name.getString();
    }

    /** Baut den Zug zusammen, der auf dem Gleis am Bahnhof steht, wie der Knopf im Bahnhofsfenster. */
    private static boolean assemble(StationBlockEntity be) {
        if (be.getStation().getPresentTrain() != null) throw new LuaApiException(tr("Im Bahnhof steht schon ein Zug"));
        if (!be.isAssembling() && !be.enterAssemblyMode(null)) return false;
        be.assemble(null);
        boolean done = be.getStation() != null && be.getStation().getPresentTrain() != null;
        be.exitAssemblyMode();
        return done;
    }

    /** Lua-Liste in Reihenfolge: 1.0, 2.0 … */
    private static List<Object> stops(LuaArguments a) {
        Map<?, ?> table = a.getTable(0);
        List<Object> out = new java.util.ArrayList<>();
        for (int i = 1; i <= MOST_STOPS && table.get((double) i) != null; i++) out.add(table.get((double) i));
        return out;
    }

    /** Fahrplan für den Zug im Bahnhof: Bahnhofsnamen oder {station = "A", wait = 10}. Der Zug braucht wie immer einen Lokführer. */
    private static Object plan(StationBlockEntity be, List<Object> stops, boolean loop, BlockAccess b) {
        Train train = be.getStation().getPresentTrain();
        if (train == null) throw new LuaApiException(tr("Im Bahnhof steht kein Zug"));
        if (stops.isEmpty()) throw new LuaApiException(tr("Der Fahrplan ist leer"));
        if (train.runtime.getSchedule() != null && !train.runtime.isAutoSchedule) {
            throw new LuaApiException(tr("Der Zug hat schon einen Fahrplan von einem Spieler"));
        }
        ListTag entries = new ListTag();
        for (Object stop : stops) {
            Object name = stop instanceof Map<?, ?> m ? m.get("station") : stop;
            int wait = stop instanceof Map<?, ?> m && m.get("wait") instanceof Double d ? (int) Math.max(0, d) : 5;
            if (!(name instanceof String s)) throw new LuaApiException(tr("Jeder Halt braucht einen Bahnhofsnamen"));
            CompoundTag to = new CompoundTag(), delay = new CompoundTag(), entry = new CompoundTag();
            to.putString("Text", s);
            delay.putInt("Value", wait);
            delay.putInt("TimeUnit", SECONDS);
            entry.put("Instruction", part("create:destination", to));
            ListTag and = new ListTag(), or = new ListTag();
            and.add(part("create:delay", delay));
            or.add(and);
            entry.put("Conditions", or);
            entries.add(entry);
        }
        CompoundTag all = new CompoundTag();
        all.put("Entries", entries);
        all.putBoolean("Cyclic", loop);
        train.runtime.setSchedule(Schedule.fromTag(b.level().registryAccess(), all), true);
        return true;
    }

    private static CompoundTag part(String id, CompoundTag data) {
        CompoundTag t = new CompoundTag();
        t.putString("Id", id);
        t.put("Data", data);
        return t;
    }
}
