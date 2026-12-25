package de.marcel1853.crazypc.station;

import static de.marcel1853.crazypc.Lang.tr;
import static de.marcel1853.crazypc.lua.Args.*;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.config.CrazyConfig;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.world.BlockMethods;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import de.marcel1853.crazypc.port.ValueInput;
import de.marcel1853.crazypc.port.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Sensor-Station: Wetter, Zeit, Mond, Biom und Licht, Spieler und Tiere im Umkreis, dazu die Suche nach Blöcken.
 * Eine Suche zieht {@link #SCAN_TIME} Ticks lang deutlich mehr Strom; so lange ist keine zweite möglich.
 */
public class SensorStation extends StationBlockEntity implements DevicePanel {
    /** Namen der Mondphasen, 0 = Vollmond. */
    private static final String[] MOON = {"full_moon", "waning_gibbous", "third_quarter", "waning_crescent", "new_moon", "waxing_crescent", "first_quarter", "waxing_gibbous"};
    public static final int MAX_SCAN = 10, SCAN_TIME = 60, MAX_RESULTS = 256, MAX_ENTITIES = 100;
    private static final double USAGE = 3;

    private int watch = 16;
    private Set<String> seen = new HashSet<>();
    private volatile long scanUntil;
    private volatile double scanPower;

    public SensorStation(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SENSOR_STATION.get(), "sensor_station", pos, state);
    }

    private boolean scanning() {
        return level != null && level.getGameTime() < scanUntil;
    }

    @Override
    public double busPower() {
        return USAGE + (scanning() ? scanPower : 0);
    }

    @Override
    protected void use(ServerPlayer p) {
        DeviceMenu.open(p, this);
    }

    @Override
    public String wikiPage() {
        return "sensorstation";
    }

    @Override
    public void rows(Rows r, DeviceMenu menu) {
        r.text("Misst Wetter, Zeit und Licht und meldet deinem Computer, wer kommt und geht. Auf Befehl sucht sie Tiere, Monster und Erze.");
        long t = Math.floorMod(server().getDayTime() + 6000, 24000L);
        r.info("Uhrzeit", String.format("%02d:%02d", t / 1000, t % 1000 * 60 / 1000));
        r.word("Wetter", server().isThundering() ? "Gewitter" : server().isRaining() ? "Regen" : "klar");
        r.info("Biom", server().getBiome(worldPosition).unwrapKey().map(k -> k.location().getPath()).orElse("?"));
        r.info("Licht", server().getMaxLocalRawBrightness(worldPosition.above()) + " / 15");
        r.step(1, "Umkreis für Spieler", Math.min(watch, CrazyConfig.stationRange()) + " m");
        List<ServerPlayer> near = players(Math.min(watch, CrazyConfig.stationRange()));
        if (near.isEmpty()) r.word("Spieler im Umkreis", "niemand");
        else r.info("Spieler im Umkreis", near.stream().map(ServerPlayer::getScoreboardName).collect(java.util.stream.Collectors.joining(", ")));
        computerRow(r);
    }

    @Override
    public void action(ServerPlayer p, DeviceMenu menu, int id, String value) {
        watch = Math.clamp(Math.min(watch, CrazyConfig.stationRange()) + stepOf(value), 1, Math.max(1, CrazyConfig.stationRange()));
        setChanged();
    }

    /** Jede Sekunde: Wer ist gekommen, wer gegangen? Nur wenn ein Computer zuhört. */
    @Override
    protected void tick() {
        if ((server().getGameTime() + worldPosition.asLong()) % 20 != 0) return;
        setLamp(!computers.isEmpty());
        if (computers.isEmpty()) {
            seen.clear();
            return;
        }
        Set<String> now = new HashSet<>();
        for (ServerPlayer p : players(watch)) now.add(p.getScoreboardName());
        for (String n : now) if (!seen.contains(n)) event("player_enter", n);
        for (String n : seen) if (!now.contains(n)) event("player_leave", n);
        seen = now;
    }

    private List<ServerPlayer> players(double range) {
        double r = Nearby.range(range);
        return server().players().stream().filter(p -> Nearby.visible(p) && Nearby.near(worldPosition, p, r)).toList();
    }

    @Override
    public LuaTable createMethods(Computer c, String side) {
        LuaTable m = new LuaTable();
        BlockMethods.main(m, c, "getWeather", a -> ret(server().isThundering() ? "thunder" : server().isRaining() ? "rain" : "clear"));
        BlockMethods.main(m, c, "getTime", a -> ret((double) Math.floorMod(server().getDayTime(), 24000L)));
        BlockMethods.main(m, c, "isDay", a -> ret(server().isDay()));
        BlockMethods.main(m, c, "getMoon", a -> {
            int phase = server().getMoonPhase();
            return ret(MOON[phase], (double) phase);
        });
        BlockMethods.main(m, c, "getBiome", a -> ret(server().getBiome(worldPosition).unwrapKey().map(k -> k.location().toString()).orElse("?")));
        BlockMethods.main(m, c, "getDimension", a -> ret(server().dimension().location().toString()));
        // Licht über der Station: von Lampen und vom Himmel
        BlockMethods.main(m, c, "getLight", a -> ret((double) server().getBrightness(LightLayer.BLOCK, worldPosition.above()),
                (double) Math.max(0, server().getBrightness(LightLayer.SKY, worldPosition.above()) - server().getSkyDarken())));
        BlockMethods.main(m, c, "getPlayers", a -> {
            LuaTable t = new LuaTable();
            int i = 1;
            for (ServerPlayer p : players(optNumber(a, 0, "getPlayers", watch))) {
                LuaTable e = Nearby.place(worldPosition, p.blockPosition());
                e.put("name", p.getScoreboardName());
                t.set(i++, e);
            }
            return ret(t);
        });
        BlockMethods.main(m, c, "getEntities", a -> ret(entities(optNumber(a, 0, "getEntities", 16), optString(a, 1, "getEntities", null))));
        BlockMethods.main(m, c, "setWatchRange", a -> {
            watch = (int) Math.max(1, Nearby.range(checkNumber(a, 0, "setWatchRange")));
            setChanged();
            return ret((double) watch);
        });
        BlockMethods.main(m, c, "getWatchRange", a -> ret((double) watch));
        BlockMethods.main(m, c, "scan", a -> scan(optInt(a, 0, "scan", 8), optString(a, 1, "scan", "#c:ores")));
        BlockMethods.main(m, c, "isScanning", a -> ret(scanning()));
        return m;
    }

    private static String kind(Entity e) {
        return e instanceof Enemy ? "monster" : e instanceof Animal ? "animal" : e instanceof ItemEntity ? "item" : e instanceof LivingEntity ? "other" : "object";
    }

    /** Tiere, Monster und Gegenstände, die nächsten zuerst; Spieler gibt es nur über getPlayers. */
    private LuaTable entities(double range, String only) {
        double r = Nearby.range(range);
        List<Entity> all = server().getEntities((Entity) null, new AABB(worldPosition).inflate(r),
                e -> !(e instanceof Player) && !e.isInvisible() && Nearby.near(worldPosition, e, r) && (only == null || only.equals(kind(e)) || only.equals(id(e))));
        all.sort(Comparator.comparingDouble(e -> e.distanceToSqr(Vec3.atCenterOf(worldPosition))));
        LuaTable t = new LuaTable();
        int i = 1;
        for (Entity e : all.subList(0, Math.min(all.size(), MAX_ENTITIES))) {
            LuaTable x = Nearby.place(worldPosition, e.blockPosition());
            x.put("name", id(e));
            x.put("kind", kind(e));
            x.put("displayName", e.getDisplayName().getString());
            if (e instanceof LivingEntity l) {
                x.put("health", (double) l.getHealth());
                x.put("maxHealth", (double) l.getMaxHealth());
                x.put("baby", l.isBaby());
            }
            if (e instanceof ItemEntity item) x.put("count", (double) item.getItem().getCount());
            t.set(i++, x);
        }
        return t;
    }

    private static String id(Entity e) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString();
    }

    /** Würfel um die Station absuchen; nur geladene Chunks, die nächsten Treffer zuerst. */
    private Object[] scan(int radius, String what) {
        if (radius < 1 || radius > MAX_SCAN) throw new LuaError(tr("Umkreis der Suche: 1 bis ") + MAX_SCAN);
        Predicate<BlockState> wanted = Nearby.block(what);
        if (scanning()) return ret(null, tr("Die letzte Suche läuft noch"));
        scanUntil = server().getGameTime() + SCAN_TIME;
        scanPower = 10 * radius;
        List<BlockPos> found = new ArrayList<>();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                p.setWithOffset(worldPosition, x, 0, z);
                if (!server().isLoaded(p)) continue;
                for (int y = -radius; y <= radius; y++) {
                    p.setWithOffset(worldPosition, x, y, z);
                    if (!p.equals(worldPosition) && wanted.test(server().getBlockState(p))) found.add(p.immutable());
                }
            }
        }
        found.sort(Comparator.comparingDouble(q -> q.distSqr(worldPosition)));
        LuaTable t = new LuaTable();
        for (int i = 0; i < Math.min(found.size(), MAX_RESULTS); i++) {
            LuaTable e = Nearby.place(worldPosition, found.get(i));
            e.put("name", BuiltInRegistries.BLOCK.getKey(server().getBlockState(found.get(i)).getBlock()).toString());
            t.set(i + 1, e);
        }
        return ret(t, (double) found.size());
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("Watch", watch);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        watch = Math.max(1, in.getIntOr("Watch", 16));
    }
}
