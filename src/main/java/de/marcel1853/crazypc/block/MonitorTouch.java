package de.marcel1853.crazypc.block;

import de.marcel1853.crazypc.computer.Pointer;
import de.marcel1853.crazypc.keyboard.KeyboardLink;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Berührungen auf erweiterten Monitoren: antippen (monitor_touch), ziehen (monitor_drag), loslassen (monitor_up)
 * und scrollen (monitor_scroll). Aus dem Tippmodus einer Tastatur kommt monitor_move dazu. Der Client meldet Bewegung und Loslassen; bleibt das aus, endet die Berührung von selbst.
 */
public final class MonitorTouch {
    public static final int DRAG = 0, UP = 1, SCROLL = 2, TOUCH = 3, MOVE = 4;
    /** Minecraft wiederholt den Rechtsklick beim Halten alle 4 Ticks; bleibt er so lange aus, ist losgelassen. */
    private static final int TIMEOUT = 10;

    private static final class Session {
        final GlobalPos origin;
        double x, y;
        long seen;
        /** 1 links, 2 rechts, 3 Mitte; ohne Tastatur immer 1. */
        int button = 1;

        Session(GlobalPos origin) {
            this.origin = origin;
        }
    }

    private static final Map<UUID, Session> SESSIONS = new ConcurrentHashMap<>();

    private MonitorTouch() {
    }

    /** Rechtsklick auf die Vorderseite: neue Berührung oder (beim Halten) Fortsetzung der laufenden. */
    public static void touch(MonitorBlockEntity m, Vec3 hit, Player player) {
        MonitorBlockEntity o = m.getOrigin();
        if (o == null || o.terminal == null || o.getLevel() == null) return;
        long now = o.getLevel().getGameTime();
        GlobalPos key = GlobalPos.of(o.getLevel().dimension(), o.getBlockPos());
        Session s = SESSIONS.get(player.getUUID());
        if (s != null && s.origin.equals(key) && now - s.seen <= TIMEOUT) {
            move(o, s, locate(m, o, hit), player);
            return;
        }
        begin(o, key, locate(m, o, hit), 1, player);
    }

    private static void begin(MonitorBlockEntity o, GlobalPos key, double[] at, int button, Player player) {
        Session s = new Session(key);
        s.seen = o.getLevel().getGameTime();
        s.x = at[0];
        s.y = at[1];
        s.button = button;
        SESSIONS.put(player.getUUID(), s);
        send(o, "monitor_touch", s, player.getScoreboardName());
    }

    /** Meldung vom Client; pos = getroffener Monitorblock, hit = Punkt darauf. */
    public static void input(ServerLevel level, Player player, BlockPos pos, Vec3 hit, int action, int amount) {
        Session s = SESSIONS.get(player.getUUID());
        if (action == UP) {
            if (s != null) end(level, player.getUUID(), s, player.getScoreboardName());
            return;
        }
        if (!level.isLoaded(pos)) return;
        if (!(level.getBlockEntity(pos) instanceof MonitorBlockEntity m) || !m.isAdvanced()) return;
        MonitorBlockEntity o = m.getOrigin();
        if (o == null || o.terminal == null) return;
        boolean typing = player instanceof ServerPlayer sp && KeyboardLink.mouse(sp, o);
        if (!typing && !player.isWithinBlockInteractionRange(pos, 1)) return;
        double[] at = locate(m, o, hit);
        if (typing && action == TOUCH) {
            if (s != null) end(level, player.getUUID(), s, player.getScoreboardName());
            begin(o, GlobalPos.of(level.dimension(), o.getBlockPos().immutable()), at, Math.max(1, Math.min(3, amount)), player);
        } else if (typing && action == MOVE) {
            o.eachComputer((c, side) -> c.queueEvent(Pointer.event("monitor_move", at[0], at[1], o.terminal, player.getScoreboardName(), side)));
        } else if (action == DRAG) {
            if (s != null && s.origin.equals(GlobalPos.of(level.dimension(), o.getBlockPos()))) move(o, s, at, player);
        } else if (action == SCROLL && amount != 0) {
            o.eachComputer((c, side) -> c.queueEvent(Pointer.event("monitor_scroll", at[0], at[1], o.terminal,
                    player.getScoreboardName(), side, (double) Integer.signum(amount))));
        }
    }

    private static void move(MonitorBlockEntity o, Session s, double[] at, Player player) {
        s.seen = o.getLevel().getGameTime();
        if (Math.abs(at[0] - s.x) < 0.02 && Math.abs(at[1] - s.y) < 0.02) return;
        s.x = at[0];
        s.y = at[1];
        send(o, "monitor_drag", s, player.getScoreboardName());
    }

    /** Aufräumen, falls der Client nichts mehr meldet (vom Ursprung jeden Tick aufgerufen). */
    static void tick(ServerLevel level, BlockPos origin) {
        if (SESSIONS.isEmpty()) return;
        GlobalPos key = GlobalPos.of(level.dimension(), origin);
        SESSIONS.forEach((id, s) -> {
            if (!s.origin.equals(key) || level.getGameTime() - s.seen <= TIMEOUT) return;
            Player p = level.getPlayerByUUID(id);
            end(level, id, s, p == null ? "" : p.getScoreboardName());
        });
    }

    private static void end(ServerLevel level, UUID id, Session s, String player) {
        SESSIONS.remove(id, s);
        if (level.dimension() != s.origin.dimension() || !level.isLoaded(s.origin.pos())) return;
        if (level.getBlockEntity(s.origin.pos()) instanceof MonitorBlockEntity o && o.terminal != null) send(o, "monitor_up", s, player);
    }

    private static void send(MonitorBlockEntity o, String name, Session s, String player) {
        o.eachComputer((c, side) -> {
            Object[] ev = Pointer.event(name, s.x, s.y, o.terminal, player, side);
            ev = java.util.Arrays.copyOf(ev, ev.length + 1);
            ev[ev.length - 1] = (double) s.button;
            c.queueEvent(ev);
        });
    }

    /** Punkt auf der Vorderseite → Position in Zeichenfeldern ab 0 (mit Nachkommastellen) im ganzen Verbund. */
    private static double[] locate(MonitorBlockEntity m, MonitorBlockEntity o, Vec3 hit) {
        BlockPos p = m.getBlockPos();
        Direction right = MonitorBlockEntity.rightOf(m.getFacing());
        double along = right.getAxis() == Direction.Axis.X ? hit.x - p.getX() : hit.z - p.getZ();
        if (right.getAxisDirection() == Direction.AxisDirection.NEGATIVE) along = 1 - along;
        double b = MonitorBlockEntity.BORDER;
        return new double[]{(m.xIndex + along - b) / (MonitorBlockEntity.CELL_W * o.textScale),
                (m.yIndex + 1 - (hit.y - p.getY()) - b) / (MonitorBlockEntity.CELL_H * o.textScale)};
    }

    /** Welt geschlossen, siehe {@link de.marcel1853.crazypc.core.WorldMemory}. */
    public static void forgetAll() {
        SESSIONS.clear();
    }
}
