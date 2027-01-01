package de.marcel1853.crazypc.train;

import de.marcel1853.crazypc.config.CrazyConfig;
import de.marcel1853.crazypc.core.init.ModTrains;
import de.marcel1853.crazypc.rail.RailStop;
import de.marcel1853.crazypc.rail.Track;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lok mit angehängten Loren. Der Zug bewegt sich als Ganzes entlang der Gleise ({@link TrainPath}), nicht mit der Lorenphysik:
 * So bleibt der Abstand immer gleich, und in Weichen folgt jeder Wagen der Lok. Alles nur auf dem Server-Thread.
 */
public final class Train {
    /** Höchsttempo in Blöcken je Tick: Stromschiene und normale Gleise, Schnellfahrschiene. */
    public static final double SPEED = 0.3, FAST = 0.6;
    static final double BRAKE = 0.015;
    public static final int MAX_WAGONS = 12;
    /** Lücke zwischen zwei Fahrzeugen und ihre halben Längen; Waggons sind so lang wie die Lok. */
    private static final double GAP = 0.2, LOCO_HALF = 0.8, CART_HALF = 0.625;

    /** So weit darf der Zug über das Gleisende ragen: Die Lok hält dann genau auf der letzten Schiene, dort liegt oft ein Bahnhof. */
    private static final double OVERHANG = 0.31;

    /** Angehängte Loren aller geladenen Züge. */
    private static final Map<UUID, Train> LED = new ConcurrentHashMap<>();

    /** Was vor dem Zug liegt: so weit darf die Lok noch, und warum nicht weiter. */
    enum Stop { FREE, END, UNLOADED, RAIL_STOP, STATION, CART }

    final Locomotive loco;
    private final List<UUID> ids = new ArrayList<>();
    private final List<AbstractMinecart> wagons = new ArrayList<>();
    private @Nullable TrainPath path;
    private double pos, speed;
    /** 1 = vorwärts, −1 = rückwärts. */
    private int dir = 1;
    private int missing;
    Stop stop = Stop.FREE;
    double free;
    /** Chunks der Schienen, die die Lok zuletzt vor sich gesehen hat. */
    private final LongOpenHashSet view = new LongOpenHashSet();
    /** Bahnhof, vor dem die Lok gerade bremst. */
    @Nullable StationRail ahead;

    Train(Locomotive loco) {
        this.loco = loco;
    }

    /** Der Zug, an dem diese Lore hängt; null bei freien Loren und bei der Lok selbst. */
    public static @Nullable Train of(AbstractMinecart cart) {
        Train t = LED.get(cart.getUUID());
        return t != null && !t.loco.isRemoved() && t.loco.level() == cart.level() ? t : null;
    }

    /** Angehängte Loren bewegt die Lok; ihre eigene Physik ruht so lange. */
    public static void onTick(EntityTickEvent.Pre e) {
        if (e.getEntity() instanceof AbstractMinecart c && !(c instanceof Locomotive) && !c.level().isClientSide() && of(c) != null) {
            if (c.getHurtTime() > 0) c.setHurtTime(c.getHurtTime() - 1);
            if (c.getDamage() > 0) c.setDamage(c.getDamage() - 1);
            e.setCanceled(true);
        }
    }

    public List<AbstractMinecart> wagons() {
        return wagons;
    }

    public double speed() {
        return speed;
    }

    public int direction() {
        return dir;
    }

    /** Alle Chunks, die der Zug zum Fahren braucht: unter ihm und bis zum Ende seines Bremswegs. */
    LongOpenHashSet chunks() {
        LongOpenHashSet out = new LongOpenHashSet(view);
        out.add(TrainChunks.key(loco.blockPosition()));
        if (path != null) for (TrainPath.Piece p : path.pieces) out.add(TrainChunks.key(p.pos()));
        return out;
    }

    boolean onTrack() {
        return path != null;
    }

    public static double half(Entity e) {
        return e instanceof Locomotive || e instanceof Wagon ? LOCO_HALF : CART_HALF;
    }

    /** Mitte dieses Wagens hinter der Mitte der Lok; fehlt er noch, zählt er als Lore. */
    private double offset(int wagon) {
        double s = -LOCO_HALF - GAP;
        for (int i = 0; i < wagon; i++) s -= 2 * halfOf(i) + GAP;
        return s - halfOf(wagon);
    }

    private double halfOf(int wagon) {
        return wagon < wagons.size() ? half(wagons.get(wagon)) : CART_HALF;
    }

    private double back() {
        return wagons.isEmpty() ? -LOCO_HALF : offset(wagons.size() - 1) - halfOf(wagons.size() - 1);
    }

    void reverse() {
        dir = -dir;
        speed = 0;
    }

    /** Die nächste Fahrt geht in diese Himmelsrichtung. */
    public void turn(@Nullable Direction to) {
        if (to == null || path == null) return;
        Vec3 ahead = path.at(pos + 0.3).subtract(path.at(pos - 0.3));
        int want = ahead.x * to.getStepX() + ahead.z * to.getStepZ() >= 0 ? 1 : -1;
        if (want != dir) reverse();
    }

    // ------------------------------------------------------------------ Tick

    /** false = die Lok steht nicht auf Schienen und fällt wie eine gewöhnliche Lore. */
    boolean tick(ServerLevel level) {
        if (path == null && !place(level)) return false;
        if (!resolve(level)) {
            speed = 0;
            return true;
        }
        if (loco.tickCount % 5 == 0 && !path.intact(level)) {
            derail();
            return false;
        }
        double want = TrainSwitch.on() ? loco.driver.want(level) : 0;
        if (want > 0 && !loco.pay(want, wagons.size())) want = 0;
        look(level, speed * speed / (2 * BRAKE) + 3);
        boolean slow = !level.getBlockState(path.railAt(pos)).is(ModTrains.FAST_RAIL.get());
        double top = slow ? Math.min(want, SPEED) : want;
        double allowed = free < 0.005 ? 0 : Math.max(0.02, Math.sqrt(2 * BRAKE * free));
        if (speed > top) speed = Math.max(top, speed - (loco.driver.hard() || slow && speed > SPEED ? BRAKE : BRAKE / 3));
        else speed = Math.min(top, speed + 0.012 / (1 + wagons.size() * 0.2));
        speed = Math.min(speed, allowed);
        double step = Math.min(speed, Math.max(0, free));
        pos += dir * step;
        if (free - step < 0.005 && stop != Stop.FREE) speed = 0;
        path.cover(level, pos + back() - 0.6, pos + LOCO_HALF + 0.6);
        path.trim(pos + back() - 2, pos + LOCO_HALF + 2);
        put(level);
        return true;
    }

    private boolean place(ServerLevel level) {
        BlockPos rail = loco.getCurrentBlockPosOrRailBelow();
        Direction look = Direction.fromYRot(loco.getYRot());
        for (Direction d : new Direction[]{look, look.getClockWise(), look.getCounterClockWise(), look.getOpposite()}) {
            TrainPath.Piece p = TrainPath.Piece.of(level, new Track.Step(rail, d));
            if (p == null) continue;
            path = new TrainPath();
            path.pieces.add(p);
            path.start = -p.length() / 2;
            pos = speed = 0;
            path.cover(level, -LOCO_HALF, LOCO_HALF);
            return true;
        }
        return false;
    }

    /** Setzt alle Fahrzeuge auf die Linie und meldet sie den Schienen darunter (Gleismelder, Sensorschiene). */
    private void put(ServerLevel level) {
        set(level, loco, pos);
        for (int i = 0; i < wagons.size(); i++) set(level, wagons.get(i), pos + offset(i));
    }

    private void set(ServerLevel level, AbstractMinecart c, double s) {
        Vec3 at = path.at(s), ahead = path.at(s + 0.4).subtract(path.at(s - 0.4)).normalize();
        c.setPos(at);
        c.setDeltaMovement(ahead.scale(dir * speed));
        c.setYRot((float) Math.toDegrees(Math.atan2(-ahead.x, ahead.z)));
        c.setXRot((float) -Math.toDegrees(Math.asin(ahead.y)));
        c.resetFallDistance();
        c.setOnRails(true);
        BlockPos rail = path.railAt(s);
        BlockState state = level.getBlockState(rail);
        state.entityInside(level, rail, c, InsideBlockEffectApplier.NOOP, true);
    }

    /** Sieht nach, wie weit die Lok fahren darf: Gleisende, Halteschiene, Zielbahnhof, fremde Loren. */
    private void look(ServerLevel level, double far) {
        stop = Stop.FREE;
        free = far;
        view.clear();
        List<TrainPath.Piece> known = new ArrayList<>(path.pieces);
        if (dir < 0) {
            java.util.Collections.reverse(known);
            known.replaceAll(TrainPath.Piece::turned);
        }
        double at = dir > 0 ? path.start - pos : pos - path.end();    // Entfernung zur Lokmitte
        double edge = dir > 0 ? LOCO_HALF : -back();                  // so weit ragt der Zug vor die Lok
        int i = 0;
        TrainPath.Piece p = known.getFirst();
        while (at < far + edge) {
            view.add(TrainChunks.key(p.pos()));
            double middle = at + p.length() / 2;
            if (middle > -0.01 && middle < free) {
                if (level.getBlockEntity(p.pos()) instanceof RailStop r && r.blocks(loco)) halt(Stop.RAIL_STOP, middle);
                else if (level.getBlockEntity(p.pos()) instanceof StationRail r && loco.driver.goal(r)) {
                    halt(Stop.STATION, middle);
                    ahead = r;
                }
            }
            double other = at + 0.3 > edge ? foreign(level, p.pos()) : 0;
            if (other > 0) halt(Stop.CART, middle - other - 0.05 - edge);
            at += p.length();
            if (++i < known.size()) {
                p = known.get(i);
                continue;
            }
            TrainPath.Piece next = TrainPath.Piece.of(level, p.next(level));
            if (next == null) {
                view.add(TrainChunks.key(p.pos().relative(p.out())));
                halt(level.isLoaded(p.pos().relative(p.out())) ? Stop.END : Stop.UNLOADED, at - edge + OVERHANG);
                return;
            }
            p = next;
        }
    }

    private void halt(Stop why, double after) {
        if (after >= free) return;
        free = Math.max(0, after);
        stop = why;
    }

    /** Halbe Länge eines fremden Fahrzeugs auf dieser Schiene, 0 = frei. */
    private double foreign(ServerLevel level, BlockPos rail) {
        double most = 0;
        for (AbstractMinecart c : Track.carts(level, rail)) if (c != loco && !wagons.contains(c)) most = Math.max(most, half(c));
        return most;
    }

    // ------------------------------------------------------------------ Kuppeln

    /** Hängt alle Loren an, die lückenlos hinter dem Zug stehen; liefert, wie viele dazugekommen sind. */
    public int couple() {
        if (path == null || !(loco.level() instanceof ServerLevel level)) return 0;
        int n = 0;
        while (wagons.size() < MAX_WAGONS) {
            double s = pos + offset(wagons.size());
            if (!path.cover(level, s - 0.6, pos + LOCO_HALF)) break;
            Vec3 at = path.at(s);
            AbstractMinecart best = null;
            for (AbstractMinecart c : level.getEntitiesOfClass(AbstractMinecart.class, AABB.ofSize(at, 3, 1.5, 3))) {
                if (c == loco || c instanceof Locomotive || !c.isAlive() || of(c) != null || c.position().distanceTo(at) > 1.3) continue;
                if (best == null || c.position().distanceToSqr(at) < best.position().distanceToSqr(at)) best = c;
            }
            if (best == null) break;
            wagons.add(best);
            if (!path.cover(level, pos + back(), pos + LOCO_HALF)) {   // ein langer Waggon ragt über das Gleis
                wagons.removeLast();
                break;
            }
            ids.add(best.getUUID());
            LED.put(best.getUUID(), this);
            n++;
        }
        if (n > 0) put(level);
        loco.syncWagons();
        return n;
    }

    /** Behält nur die ersten {@code keep} Loren; der Rest bleibt stehen. */
    public int uncouple(int keep) {
        int n = 0;
        while (ids.size() > Math.max(0, keep)) {
            UUID id = ids.removeLast();
            LED.remove(id, this);
            if (wagons.size() > ids.size()) wagons.removeLast().setDeltaMovement(Vec3.ZERO);
            n++;
        }
        loco.syncWagons();
        return n;
    }

    public int indexOf(AbstractMinecart c) {
        return ids.indexOf(c.getUUID());
    }

    /** Findet die Loren nach dem Laden wieder. false = eine fehlt noch, der Zug wartet. */
    private boolean resolve(ServerLevel level) {
        for (int i = 0; i < ids.size(); i++) {
            AbstractMinecart have = i < wagons.size() ? wagons.get(i) : null;
            if (have != null && !have.isRemoved()) continue;
            Entity e = level.getEntity(ids.get(i));
            if (e instanceof AbstractMinecart c && !c.isRemoved()) {
                if (i < wagons.size()) wagons.set(i, c);
                else wagons.add(c);
                LED.put(c.getUUID(), this);
                loco.syncWagons();
                continue;
            }
            // Zerstört oder nach zwei Sekunden immer noch nicht da, obwohl die Stelle geladen ist: ab hier abhängen
            boolean gone = have != null && have.getRemovalReason() != null && have.getRemovalReason().shouldDestroy();
            if (gone || level.isPositionEntityTicking(path.railAt(pos + offset(i))) && ++missing > 40) {
                missing = 0;
                uncouple(i);
                return true;
            }
            return false;
        }
        missing = 0;
        return true;
    }

    /** Eine Schiene unter dem Zug fehlt. */
    private void derail() {
        uncouple(0);
        path = null;
        speed = 0;
    }

    /** Die Lok wird entladen oder zerstört. */
    void release() {
        for (UUID id : ids) LED.remove(id, this);
        for (AbstractMinecart c : wagons) c.setDeltaMovement(Vec3.ZERO);
        wagons.clear();
    }

    // ------------------------------------------------------------------ Speichern

    void save(net.minecraft.world.level.storage.ValueOutput out) {
        out.putString("Wagons", String.join(" ", ids.stream().map(UUID::toString).toList()));
        out.putInt("Dir", dir);
        if (path == null) return;
        out.putIntArray("Track", path.save());
        out.putDouble("TrackStart", path.start);
        out.putDouble("At", pos);
    }

    void load(net.minecraft.world.level.storage.ValueInput in) {
        ids.clear();
        wagons.clear();
        for (String s : in.getStringOr("Wagons", "").split(" ")) if (!s.isEmpty()) ids.add(UUID.fromString(s));
        dir = in.getIntOr("Dir", 1) < 0 ? -1 : 1;
        path = TrainPath.load(in.getIntArray("Track").orElse(new int[0]), in.getDoubleOr("TrackStart", 0));
        pos = in.getDoubleOr("At", 0);
    }

    static boolean powered() {
        return CrazyConfig.energyEnabled();
    }

    /** Welt geschlossen, siehe {@link de.marcel1853.crazypc.core.WorldMemory}. */
    public static void forgetAll() {
        LED.clear();
    }
}
