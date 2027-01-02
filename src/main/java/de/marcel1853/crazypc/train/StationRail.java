package de.marcel1853.crazypc.train;

import static de.marcel1853.crazypc.lua.Args.*;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.core.init.ModTrains;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.rail.RailSensor;
import de.marcel1853.crazypc.rail.Track;
import de.marcel1853.crazypc.station.DeviceMenu;
import de.marcel1853.crazypc.station.DevicePanel;
import de.marcel1853.crazypc.station.StationBlockEntity;
import de.marcel1853.crazypc.world.BlockMethods;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** Name und Stromspeicher eines Bahnhofs. Loks fahren zu ihm, wenn ein Programm diesen Namen nennt, und laden hier. */
public class StationRail extends StationBlockEntity implements DevicePanel {
    public static final int CAPACITY = 100_000, MAX_NAME = 24;

    /** Alle geladenen Bahnhöfe je Welt; nur Server-Thread. */
    private static final Map<Level, Set<StationRail>> ALL = new WeakHashMap<>();

    public final SimpleEnergyHandler energy = new SimpleEnergyHandler(CAPACITY, 4_000, 0) {
        @Override
        protected void onEnergyChanged(int previous) {
            setChanged();
        }
    };
    private String name = "";

    public StationRail(BlockPos pos, BlockState state) {
        super(ModTrains.STATION_RAIL_BE.get(), "station_rail", pos, state);
    }

    static List<StationRail> all(Level level) {
        List<StationRail> out = new ArrayList<>(ALL.getOrDefault(level, Set.of()));
        out.sort(java.util.Comparator.comparing(StationRail::stationName));
        return out;
    }

    /** Ohne eigenen Namen der Ort, damit jeder Bahnhof ansprechbar ist. */
    public String stationName() {
        return name.isEmpty() ? worldPosition.getX() + " " + worldPosition.getZ() : name;
    }

    public void rename(String to) {
        String s = to.replaceAll("[\\p{Cntrl}§]", "").strip();
        name = s.length() > MAX_NAME ? s.substring(0, MAX_NAME) : s;
        setChanged();
    }

    @Nullable Locomotive train() {
        for (AbstractMinecart c : Track.carts(level, worldPosition)) if (c instanceof Locomotive l) return l;
        return null;
    }

    @Override
    protected void tick() {
        if (server().getGameTime() % 10 == 0) setCalmLamp(!Train.powered() || energy.getAmountAsInt() > 0);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide()) ALL.computeIfAbsent(level, l -> Collections.newSetFromMap(new IdentityHashMap<>())).add(this);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        Set<StationRail> s = level == null ? null : ALL.get(level);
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
        r.input(1, "Name", stationName());
        r.info("Strom", energy.getAmountAsInt() + " / " + CAPACITY + " FE");
        Locomotive l = train();
        if (l == null) r.word("Zug", "keiner");
        else r.info("Zug", l.label() + ", " + l.energy() * 100L / Locomotive.CAPACITY + " %");
        computerRow(r);
    }

    @Override
    public void action(ServerPlayer p, DeviceMenu menu, int id, String value) {
        if (id == 1) rename(value);
    }

    // ------------------------------------------------------------------ Programme

    @Override
    public LuaTable createMethods(Computer c, String side) {
        LuaTable m = new LuaTable();
        BlockMethods.main(m, c, "getName", a -> ret(stationName()));
        BlockMethods.main(m, c, "setName", a -> {
            rename(checkString(a, 0, "setName"));
            return ret(stationName());
        });
        BlockMethods.main(m, c, "getEnergy", a -> ret((double) energy.getAmountAsInt()));
        BlockMethods.main(m, c, "getEnergyCapacity", a -> ret((double) CAPACITY));
        BlockMethods.main(m, c, "getTrain", a -> ret(train() == null ? null : train().describe()));
        BlockMethods.main(m, c, "getCarts", a -> {
            LuaTable t = new LuaTable();
            int i = 1;
            for (AbstractMinecart cart : Track.carts(level, worldPosition)) t.set(i++, RailSensor.describe(cart));
            return ret(t);
        });
        return m;
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putString("Station", name);
        energy.serialize(out.child("Energy"));
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        name = in.getStringOr("Station", "");
        in.child("Energy").ifPresent(energy::deserialize);
    }

    /** Welt geschlossen, siehe {@link de.marcel1853.crazypc.core.WorldMemory}. */
    public static void forgetAll() {
        ALL.clear();
    }
}
