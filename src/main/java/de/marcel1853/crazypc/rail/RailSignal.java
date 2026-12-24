package de.marcel1853.crazypc.rail;

import static de.marcel1853.crazypc.Lang.tr;
import static de.marcel1853.crazypc.lua.Args.*;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.lua.LuaError;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.station.StationBlock;
import de.marcel1853.crazypc.station.StationBlockEntity;
import de.marcel1853.crazypc.world.BlockMethods;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Signal neben dem Gleis, gilt für Loren, die auf die Lampen zufahren. Rot hält sie auf der Schiene daneben fest.
 * Automatisch ist es nur grün, wenn der Abschnitt bis zum nächsten Signal in gleicher Richtung frei ist.
 */
public class RailSignal extends StationBlockEntity {
    /** Längster Abschnitt in Schienen. */
    static final int MAX_LENGTH = 512;
    static final List<String> MODES = List.of("auto", "red", "green");

    /** Alle geladenen Signale je Welt; nur Server-Thread. */
    private static final Map<Level, Set<RailSignal>> SIGNALS = new WeakHashMap<>();
    /** Zählt hoch, wenn eine Weiche umgestellt wurde: dann messen alle Signale neu. */
    private static int trackVersion;

    private record Held(Vec3 at, double speed) {
    }

    private String mode = "auto";
    private Track.@Nullable Step start;
    private Set<BlockPos> section = Set.of();
    private @Nullable AABB bounds;
    private int version = -1;
    /** Bis dahin gehört der Abschnitt der Lore, die gerade losfährt. */
    private long claimed;
    private final Map<UUID, Held> held = new HashMap<>();

    public RailSignal(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RAIL_SIGNAL.get(), "rail_signal", pos, state);
    }

    static void trackChanged() {
        trackVersion++;
    }

    private Set<RailSignal> all() {
        return SIGNALS.computeIfAbsent(level, l -> Collections.newSetFromMap(new java.util.IdentityHashMap<>()));
    }

    private boolean green() {
        return getBlockState().getValue(StationBlock.ON);
    }

    private Direction heading() {
        return getBlockState().getValue(StationBlock.FACING).getOpposite();
    }

    /** Die Schiene neben dem Signal; das Gleis links davon zuerst, wie beim Rechtsverkehr. */
    private Track.@Nullable Step findRail() {
        Direction h = heading();
        for (Direction side : List.of(h.getCounterClockWise(), h.getClockWise()))
            for (int y : new int[]{0, -1, 1}) {
                BlockPos p = worldPosition.relative(side).above(y);
                if (level.isLoaded(p) && BaseRailBlock.isRail(level, p)) return new Track.Step(p, h);
            }
        return null;
    }

    private void measure() {
        version = trackVersion;
        start = findRail();
        section = new HashSet<>();
        bounds = null;
        if (start == null) return;
        Set<Track.Step> ends = new HashSet<>();
        for (RailSignal s : all()) if (s != this && s.start != null) ends.add(s.start);
        Track.Step at = Track.next(level, start);
        while (at != null && section.size() < MAX_LENGTH && !at.pos().equals(start.pos()) && section.add(at.pos())) {
            AABB box = new AABB(at.pos()).expandTowards(0, 1, 0);
            bounds = bounds == null ? box : bounds.minmax(box);
            if (ends.contains(at)) break;
            at = Track.next(level, at);
        }
    }

    private boolean occupied() {
        if (bounds == null) return false;
        return !level.getEntitiesOfClass(AbstractMinecart.class, bounds, c -> c.isAlive() && section.contains(c.getCurrentBlockPosOrRailBelow())).isEmpty();
    }

    /** Hat gerade eine andere Lore freie Fahrt in diesen Abschnitt bekommen? */
    private boolean taken(long now) {
        for (RailSignal s : all()) if (s != this && s.claimed > now && !Collections.disjoint(s.section, section)) return true;
        return false;
    }

    private boolean mayPass(long now) {
        if (server().hasNeighborSignal(worldPosition) || mode.equals("red")) return false;
        return mode.equals("green") || start != null && !occupied() && !taken(now);
    }

    @Override
    protected void tick() {
        long now = server().getGameTime(), turn = now + worldPosition.asLong();
        all().add(this);
        if (version != trackVersion || turn % 20 == 0) measure();
        List<AbstractMinecart> carts = start == null ? List.of() : Track.carts(level, start.pos());
        if (carts.isEmpty()) held.clear();
        if (carts.isEmpty() && turn % 5 != 0) return;
        boolean pass = mayPass(now);
        for (AbstractMinecart c : carts) if (!pass) hold(c);
        if (pass) {
            for (AbstractMinecart c : carts) {
                Held h = held.remove(c.getUUID());
                if (h != null || !green() && along(c) == 0) c.setDeltaMovement(start.heading().getUnitVec3().scale(h == null ? 0.2 : h.speed));
                if (along(c) > 0) claimed = now + 40;
            }
        }
        if (pass != green()) {
            setLamp(pass);
            event("rail_signal", pass);
        }
    }

    private double along(AbstractMinecart c) {
        double d = c.getDeltaMovement().dot(start.heading().getUnitVec3());
        return Math.abs(d) < 1.0e-3 ? 0 : d;
    }

    private void hold(AbstractMinecart c) {
        Held h = held.get(c.getUUID());
        if (h == null) {
            if (along(c) <= 0) return;   // fährt weg oder parkt
            h = new Held(c.position(), Math.max(0.2, along(c)));
            held.put(c.getUUID(), h);
        }
        c.setDeltaMovement(Vec3.ZERO);
        if (c.position().distanceToSqr(h.at) > 1.0e-6) c.setPos(h.at);
    }

    private void setMode(String m) {
        mode = m;
        setChanged();
    }

    @Override
    protected void use(ServerPlayer p) {
        setMode(MODES.get((MODES.indexOf(mode) + 1) % MODES.size()));
        measure();
        p.sendOverlayMessage(start == null ? Component.translatable("message.crazypc.rail_signal_no_track")
                : Component.translatable("message.crazypc.rail_signal_" + mode, section.size()));
    }

    @Override
    public LuaTable createMethods(Computer c, String side) {
        LuaTable m = new LuaTable();
        BlockMethods.main(m, c, "setMode", a -> {
            String s = checkString(a, 0, "setMode");
            if (!MODES.contains(s)) throw new LuaError(tr("Erlaubt sind auto, red und green"));
            setMode(s);
            return ret();
        });
        BlockMethods.main(m, c, "getMode", a -> ret(mode));
        BlockMethods.main(m, c, "isGreen", a -> ret(green()));
        BlockMethods.main(m, c, "isOccupied", a -> ret(occupied()));
        BlockMethods.main(m, c, "isWaiting", a -> ret(!held.isEmpty()));
        BlockMethods.main(m, c, "getLength", a -> {
            measure();
            return start == null ? ret(null, tr("Neben dem Signal ist keine Schiene")) : ret((double) section.size());
        });
        return m;
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        Set<RailSignal> s = level == null ? null : SIGNALS.get(level);
        if (s != null) s.remove(this);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putString("Mode", mode);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        String m = in.getStringOr("Mode", "auto");
        mode = MODES.contains(m) ? m : "auto";
    }
}
