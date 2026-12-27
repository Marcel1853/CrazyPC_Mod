package de.marcel1853.crazypc.gps;

import static de.marcel1853.crazypc.lua.Args.checkString;
import static de.marcel1853.crazypc.lua.Args.ret;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.conduit.PowerUser;
import de.marcel1853.crazypc.config.CrazyConfig;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.enet.EnetChunks;
import de.marcel1853.crazypc.enet.NetId;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.security.PlayerRef;
import de.marcel1853.crazypc.station.DeviceMenu;
import de.marcel1853.crazypc.station.DevicePanel;
import de.marcel1853.crazypc.station.StationBlock;
import de.marcel1853.crazypc.station.StationBlockEntity;
import de.marcel1853.crazypc.world.BlockMethods;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Steuerpult der GPS-Bodenstation: prüft den Bau, rechnet den Strom ab, wärmt die Atomuhr auf und hält die Station geladen. */
public class GpsConsoleBlockEntity extends StationBlockEntity implements DevicePanel, PowerUser {
    /** So viele Ticks (5 Minuten) braucht die Atomuhr, bis sie genau geht. */
    public static final int WARM_TICKS = 6_000;
    /** Strom je Tick: beim Aufwärmen, danach, und je Signalverstärker zusätzlich. */
    public static final int WARM_USE = 300, RUN_USE = 120, AMPLIFIER_USE = 40;

    public enum Status {
        MISSING("Bauteile fehlen"), OTHER("Hier steht schon ein Steuerpult"), NO_POWER("kein Strom"), WARMING("Atomuhr wärmt auf"),
        NO_SKY("kein freier Himmel"), RUNNING("sendet");

        final String label;

        Status(String label) {
            this.label = label;
        }
    }

    private Status status = Status.MISSING;
    private GpsPlan.@Nullable Check check;
    private @Nullable BlockPos center;
    private String net = "";
    private boolean powered, sky, formed;
    private int warm, ticks;
    /** Von dieser Station geladen gehaltene Chunks. */
    private boolean loaded;

    public GpsConsoleBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GPS_CONSOLE.get(), "gps_station", pos, state);
    }

    public boolean isRunning() {
        return status == Status.RUNNING;
    }

    public Status status() {
        return status;
    }

    public String net() {
        return net;
    }

    public void setNet(String id) {
        net = NetId.clean(id);
        setChanged();
    }

    @Override
    public void setOwner(PlayerRef p) {
        super.setOwner(p);
        if (!p.isNone() && level instanceof ServerLevel sl) setNet(NetId.own(sl.getServer(), p.id()));
    }

    public int warmth() {
        return warm * 100 / WARM_TICKS;
    }

    /** Nur für Tests: Atomuhr sofort auf Betriebstemperatur. */
    public void setWarm(int ticks) {
        warm = Math.clamp(ticks, 0, WARM_TICKS);
    }

    boolean hasComputer(Computer c) {
        return computers.containsKey(c);
    }

    @Override
    public boolean powerOn() {
        return powered;
    }

    @Override
    public double powerUse() {
        return warm < WARM_TICKS ? WARM_USE : RUN_USE + (check == null ? 0 : check.amplifiers()) * AMPLIFIER_USE;
    }

    // ------------------------------------------------------------------ Betrieb

    @Override
    protected void tick() {
        if (ticks++ % 20 == 0) inspect(server());
        if (check == null || status == Status.OTHER) return;
        powered = check.complete() && (!CrazyConfig.energyEnabled() || take((int) powerUse()));
        warm = Math.clamp(powered ? warm + Math.max(1, check.amplifiers()) : warm - 2, 0, WARM_TICKS);
        show(!check.complete() ? Status.MISSING : !powered ? Status.NO_POWER : warm < WARM_TICKS ? Status.WARMING : sky ? Status.RUNNING : Status.NO_SKY);
        if (powered != loaded && ticks % 20 == 1) load(powered);
        if (ticks % 100 == 0) setChanged();
    }

    private void show(Status s) {
        if (s == status) return;
        boolean ran = isRunning();
        status = s;
        if (ran == isRunning()) return;
        setLamp(isRunning());
        shape();
        event("gps_station", isRunning());
    }

    /** Jede Sekunde: Stimmt der Bau noch? Teile in ungeladenen Chunks ändern nichts. */
    private void inspect(ServerLevel sl) {
        BlockPos c = check != null && check.complete() ? center : GpsPlan.center(sl, worldPosition, getBlockState().getValue(StationBlock.FACING));
        if (c == null || !sl.hasChunksAt(c.offset(-3, 0, -3), c.offset(3, 0, 3))) return;
        GpsPlan.Check now = GpsPlan.check(sl, c);
        List<GpsPortBlockEntity> ports = ports(now);
        if (ports.stream().anyMatch(p -> p.console() != null && p.console() != this)) {
            check = null;
            powered = false;
            show(Status.OTHER);
            return;
        }
        if (status == Status.OTHER) status = Status.MISSING;
        if (check != null) for (GpsPortBlockEntity p : ports(check)) if (!now.ports().contains(p.getBlockPos())) p.link(null);
        ports.forEach(p -> p.link(this));
        boolean was = formed;
        center = c;
        check = now;
        formed = now.complete();
        sky = formed && openSky(sl, c.above(GpsPlan.DISH_Y + 1));
        if (was != formed) shape();
    }

    /** Im Nether und im End gibt es keinen Himmel, dort läuft die Station überall. */
    public static boolean openSky(ServerLevel level, BlockPos pos) {
        return !level.dimensionType().hasSkyLight() || level.canSeeSky(pos);
    }

    private List<GpsPortBlockEntity> ports(GpsPlan.Check c) {
        return c.ports().stream().map(server()::getBlockEntity).filter(GpsPortBlockEntity.class::isInstance).map(GpsPortBlockEntity.class::cast).toList();
    }

    /** Fertige Station: Segmente unsichtbar, der Drehkopf zeichnet die Schüssel. */
    private void shape() {
        if (center == null || !(level instanceof ServerLevel sl)) return;
        for (GpsPlan.Spot s : GpsPlan.SPOTS) {
            if (s.part() != GpsPlan.Part.SEGMENT && s.part() != GpsPlan.Part.HEAD) continue;
            BlockPos p = center.offset(s.at());
            if (!sl.isLoaded(p)) continue;
            BlockState st = sl.getBlockState(p), next = st;
            if (st.hasProperty(GpsSegmentBlock.FORMED)) next = next.setValue(GpsSegmentBlock.FORMED, formed);
            if (st.getBlock() instanceof GpsHeadBlock) next = next.setValue(GpsHeadBlock.ON, isRunning());
            if (next != st) sl.setBlock(p, next, Block.UPDATE_CLIENTS);
        }
    }

    private int stored() {
        return check == null ? 0 : ports(check).stream().mapToInt(p -> p.energy.getAmountAsInt()).sum();
    }

    private boolean take(int amount) {
        if (stored() < amount) return false;
        for (GpsPortBlockEntity p : ports(check)) {
            int part = Math.min(amount, p.energy.getAmountAsInt());
            if (part > 0) p.energy.set(p.energy.getAmountAsInt() - part);
            amount -= part;
        }
        return true;
    }

    private void load(boolean on) {
        if (center == null) return;
        if (on) loaded = EnetChunks.claim(server(), worldPosition, owner().isNone() ? null : owner().id(), center, GpsPlan.RADIUS);
        else {
            EnetChunks.release(server(), worldPosition, owner().isNone() ? null : owner().id(), center, GpsPlan.RADIUS);
            loaded = false;
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel sl) GpsNetwork.add(this, sl);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level instanceof ServerLevel sl) GpsNetwork.remove(this, sl);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level instanceof ServerLevel && status != Status.OTHER) {
            status = Status.MISSING;
            formed = false;
            shape();
            if (loaded) load(false);
            if (check != null) ports(check).forEach(p -> p.link(null));
        }
        super.preRemoveSideEffects(pos, state);
    }

    // ------------------------------------------------------------------ Fenster

    @Override
    protected void use(ServerPlayer p) {
        ticks = 0;   // gleich neu prüfen
        DeviceMenu.open(p, this);
    }

    @Override
    public String wikiPage() {
        return "gps";
    }

    private static String num(int n) {
        return String.format(Locale.GERMAN, "%,d", n);
    }

    @Override
    public void rows(Rows r, DeviceMenu menu) {
        r.word("Zustand", status.label);
        if (check != null && !check.complete()) {
            check.missing().forEach((part, n) -> r.info(part.label, n + " ×"));
            r.text("Den Bauplan zeigt das Handbuch als Hologramm in der Welt: oben auf das Fragezeichen klicken.");
        } else if (check != null) {
            r.info("Atomuhr", warmth() + " %");
            r.info("Strom", num(stored()) + " FE  −" + num((int) powerUse()) + " FE/t");
            r.word("Reichweite", "diese ganze Welt");
            if (!sky) r.text("Über der Schüssel muss der Himmel frei sein.");
            if (warm < WARM_TICKS && check.amplifiers() < 2) r.text("Mit einem zweiten Signalverstärker über dem ersten wird die Atomuhr doppelt so schnell warm.");
        }
        computerRow(r);
        NetId.rows(r, 1, net, menu.mayEdit(this));
    }

    @Override
    public void action(ServerPlayer p, DeviceMenu menu, int id, String value) {
        String n = NetId.action(p, 1, id, value);
        if (n != null) setNet(n);
    }

    // ------------------------------------------------------------------ Peripherie: nur über den Anschlussblock

    @Override
    public de.marcel1853.crazypc.computer.@Nullable Peripheral getPeripheral(Direction side) {
        return null;
    }

    @Override
    public LuaTable createMethods(Computer c, String side) {
        LuaTable m = new LuaTable();
        BlockMethods.main(m, c, "isRunning", a -> ret(isRunning()));
        BlockMethods.main(m, c, "getStatus", a -> ret(status.name().toLowerCase(Locale.ROOT)));
        BlockMethods.main(m, c, "getWarmth", a -> ret((double) warmth()));
        BlockMethods.main(m, c, "getEnergy", a -> ret((double) stored()));
        BlockMethods.main(m, c, "getEnergyUsage", a -> ret(powered ? powerUse() : 0.0));
        BlockMethods.main(m, c, "getMissing", a -> {
            LuaTable t = new LuaTable();
            if (check != null) for (Map.Entry<GpsPlan.Part, Integer> e : check.missing().entrySet()) {
                t.put("crazypc:gps_" + e.getKey().name().toLowerCase(Locale.ROOT), (double) e.getValue());
            }
            return ret(t);
        });
        BlockMethods.main(m, c, "isOpenNetwork", a -> ret(net.isEmpty()));
        BlockMethods.main(m, c, "setNetwork", a -> {
            setNet(a.length > 0 && a[0] != null ? checkString(a, 0, "setNetwork") : "");
            return ret();
        });
        return m;
    }

    // ------------------------------------------------------------------ Speichern

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putString("Net", net);
        out.putInt("Warm", warm);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        net = in.getStringOr("Net", "");
        warm = in.getIntOr("Warm", 0);
    }
}
