package de.marcel1853.crazypc.rail;

import static de.marcel1853.crazypc.Lang.tr;
import static de.marcel1853.crazypc.lua.Args.*;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.station.StationBlock;
import de.marcel1853.crazypc.station.StationBlockEntity;
import de.marcel1853.crazypc.world.BlockMethods;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Signal neben dem Gleis: eine Lampe, die ein Programm auf Rot oder Grün stellt. Es hält keine Lore an, das macht die Halteschiene.
 * Für Programme misst es, ob der Abschnitt bis zum nächsten Signal in gleicher Richtung frei ist.
 */
public class RailSignal extends StationBlockEntity {
    /** Längster Abschnitt in Schienen. */
    static final int MAX_LENGTH = 512;

    /** Alle geladenen Signale je Welt; nur Server-Thread. */
    private static final Map<Level, Set<RailSignal>> SIGNALS = new WeakHashMap<>();

    private Set<BlockPos> section = Set.of();
    private @Nullable AABB bounds;
    private boolean track;
    private long measured = -100;

    public RailSignal(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RAIL_SIGNAL.get(), "rail_signal", pos, state);
    }

    private Set<RailSignal> all() {
        return SIGNALS.computeIfAbsent(level, l -> Collections.newSetFromMap(new java.util.IdentityHashMap<>()));
    }

    private boolean green() {
        return getBlockState().getValue(StationBlock.ON);
    }

    /** Die Schiene neben dem Signal; das Gleis links davon zuerst, wie beim Rechtsverkehr. */
    private Track.@Nullable Step findRail() {
        Direction h = getBlockState().getValue(StationBlock.FACING).getOpposite();
        for (Direction side : List.of(h.getCounterClockWise(), h.getClockWise()))
            for (int y : new int[]{0, -1, 1}) {
                BlockPos p = worldPosition.relative(side).above(y);
                if (level.isLoaded(p) && BaseRailBlock.isRail(level, p)) return new Track.Step(p, h);
            }
        return null;
    }

    /** Läuft den Abschnitt ab, höchstens zweimal je Sekunde. */
    private void measure() {
        long now = server().getGameTime();
        if (now - measured < 10) return;
        measured = now;
        Track.Step start = findRail();
        track = start != null;
        section = new HashSet<>();
        bounds = null;
        if (start == null) return;
        Set<Track.Step> ends = new HashSet<>();
        for (RailSignal s : all()) {
            Track.Step e = s == this ? null : s.findRail();
            if (e != null) ends.add(e);
        }
        Track.Step at = Track.next(level, start);
        while (at != null && section.size() < MAX_LENGTH && !at.pos().equals(start.pos()) && section.add(at.pos())) {
            AABB box = new AABB(at.pos()).expandTowards(0, 1, 0);
            bounds = bounds == null ? box : bounds.minmax(box);
            if (ends.contains(at)) break;
            at = Track.next(level, at);
        }
    }

    private boolean occupied() {
        measure();
        if (bounds == null) return false;
        return !level.getEntitiesOfClass(AbstractMinecart.class, bounds, c -> c.isAlive() && section.contains(de.marcel1853.crazypc.port.PortUtil.railPos(c))).isEmpty();
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide()) all().add(this);
    }

    @Override
    protected void use(ServerPlayer p) {
        p.displayClientMessage(Component.translatable("message.crazypc.rail_signal_" + (green() ? "green" : "red")), true);
    }

    @Override
    public LuaTable createMethods(Computer c, String side) {
        LuaTable m = new LuaTable();
        BlockMethods.main(m, c, "setGreen", a -> {
            setLamp(checkBoolean(a, 0, "setGreen"));
            return ret();
        });
        BlockMethods.main(m, c, "isGreen", a -> ret(green()));
        BlockMethods.main(m, c, "isOccupied", a -> ret(occupied()));
        BlockMethods.main(m, c, "getLength", a -> {
            measure();
            return track ? ret((double) section.size()) : ret(null, tr("Neben dem Signal ist keine Schiene"));
        });
        return m;
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        Set<RailSignal> s = level == null ? null : SIGNALS.get(level);
        if (s != null) s.remove(this);
    }

    /** Welt geschlossen, siehe {@link de.marcel1853.crazypc.core.WorldMemory}. */
    public static void forgetAll() {
        SIGNALS.clear();
    }
}
