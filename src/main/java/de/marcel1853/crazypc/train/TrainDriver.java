package de.marcel1853.crazypc.train;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Entscheidet, wie schnell die Lok fahren will: Spieler am Steuer, Fahrbefehl, Zielbahnhof oder Fahrplan. */
public final class TrainDriver {
    /** Warten im Bahnhof: Sekunden, oder bis alle Kistenloren voll oder leer sind. */
    public enum Wait { TIME, FULL, EMPTY }

    public record Entry(String station, Wait until, int seconds) {
    }

    private enum Mode { STOP, DRIVE, GOTO, WAIT, SHUTTLE, PAUSE }

    private final Locomotive loco;
    private Mode mode = Mode.STOP;
    private String target = "", station = "";
    private double power = 1;
    private boolean turned, braking;
    /** Pendeln: Aufenthalt in Sekunden und der Bahnhof, den der Zug gerade verlässt. */
    private int stay = 10;
    private @Nullable BlockPos leaving;
    private final List<Entry> plan = new ArrayList<>();
    private int at, waited;

    TrainDriver(Locomotive loco) {
        this.loco = loco;
    }

    // ------------------------------------------------------------------ Befehle

    /** Einfach losfahren, bis das Gleis zu Ende ist. */
    public void drive(boolean forward, double power) {
        plan.clear();
        this.power = power;
        if (forward != loco.train.direction() > 0) loco.train.reverse();
        start(Mode.DRIVE, "");
    }

    public void stop() {
        plan.clear();
        start(Mode.STOP, "");
    }

    public void goTo(String station, double power) {
        plan.clear();
        this.power = power;
        start(Mode.GOTO, station);
    }

    void plan(List<Entry> entries, double power) {
        plan.clear();
        plan.addAll(entries);
        this.power = power;
        at = 0;
        if (plan.isEmpty()) start(Mode.STOP, "");
        else start(Mode.GOTO, plan.getFirst().station);
    }

    /** Pendeln ohne Fahrplan: an jedem Bahnhof halten, am Gleisende umdrehen. */
    public void shuttle(double power) {
        plan.clear();
        this.power = power;
        leaving = null;
        start(Mode.SHUTTLE, "");
    }

    int stay() {
        return stay;
    }

    void stay(int seconds) {
        stay = seconds;
    }

    private void start(Mode m, String to) {
        mode = m;
        target = to;
        turned = false;
        waited = 0;
    }

    String target() {
        return target;
    }

    /** Bahnhof, in dem die Lok gerade steht, sonst leer. */
    public String station() {
        return station;
    }

    boolean planned() {
        return !plan.isEmpty();
    }

    boolean goal(StationRail r) {
        return mode == Mode.SHUTTLE ? !r.getBlockPos().equals(leaving) : mode == Mode.GOTO && r.stationName().equalsIgnoreCase(target);
    }

    /** Voll bremsen statt ausrollen? */
    boolean hard() {
        return mode != Mode.STOP || braking || loco.getFirstPassenger() == null;
    }

    /** Kurzes Wort für Programme und Anzeigen. */
    public String state() {
        Train t = loco.train;
        if (!t.onTrack()) return "derailed";
        if (Train.powered() && loco.energy() <= 0) return "no_power";
        if (mode == Mode.WAIT || mode == Mode.PAUSE) return "waiting";
        if (t.speed() > 0.005) return "driving";
        if (mode == Mode.STOP) return "stopped";
        return switch (t.stop) {
            case UNLOADED -> "unloaded";
            case CART -> "blocked";
            case RAIL_STOP -> "rail_stop";
            default -> "driving";
        };
    }

    // ------------------------------------------------------------------ Jeden Tick

    /** Wunschtempo in Blöcken je Tick. */
    double want(ServerLevel level) {
        Train t = loco.train;
        boolean stands = t.speed() == 0;
        if (!stands) station = "";
        if (leaving != null && loco.distanceToSqr(Vec3.atCenterOf(leaving)) > 3) leaving = null;
        switch (mode) {
            case STOP -> {
                return loco.getFirstPassenger() instanceof ServerPlayer p ? byHand(p) : 0;
            }
            case WAIT -> {
                waited++;
                if (done()) {
                    at = (at + 1) % plan.size();
                    loco.report("train_departed", station);
                    start(Mode.GOTO, plan.get(at).station);
                }
                return 0;
            }
            case PAUSE -> {
                if (++waited < stay * 20) return 0;
                loco.report("train_departed", station);
                leaving = loco.getCurrentBlockPosOrRailBelow();
                start(Mode.SHUTTLE, "");
                return 0;
            }
            default -> {
                if (!stands || t.free > 0.01) return power * Train.FAST;
                if (t.stop == Train.Stop.STATION && mode != Mode.DRIVE) arrive();
                else if (t.stop == Train.Stop.END) end();
                return 0;
            }
        }
    }

    private void arrive() {
        boolean shuttle = mode == Mode.SHUTTLE;
        station = shuttle && loco.train.ahead != null ? loco.train.ahead.stationName() : target;
        loco.report("train_arrived", station);
        if (shuttle) start(Mode.PAUSE, "");
        else if (plan.isEmpty()) start(Mode.STOP, "");
        else start(Mode.WAIT, target);
    }

    /** Gleisende: auf der Suche nach dem Bahnhof einmal umdrehen, danach aufgeben. */
    private void end() {
        if (mode == Mode.SHUTTLE || mode == Mode.GOTO && !turned) {
            turned = true;
            loco.train.reverse();
            return;
        }
        String lost = target;
        plan.clear();
        start(Mode.STOP, "");
        loco.report("train_stuck", lost);
    }

    private boolean done() {
        Entry e = plan.get(at);
        if (e.until == Wait.TIME) return waited >= e.seconds * 20;
        if (waited < 20 || waited % 10 != 0) return false;
        for (AbstractMinecart c : loco.train.wagons()) {
            if (!(c instanceof Container box)) continue;
            for (int i = 0; i < box.getContainerSize(); i++) {
                boolean empty = box.getItem(i).isEmpty();
                if (empty == (e.until == Wait.FULL)) return false;
            }
        }
        return true;
    }

    /** W fährt vorwärts, S rückwärts; die Gegenrichtung bremst erst, ohne Taste rollt der Zug langsam aus. */
    private double byHand(ServerPlayer p) {
        float f = Locomotive.forwardKey(p);
        Train t = loco.train;
        braking = f != 0 && f > 0 != t.direction() > 0 && t.speed() > 0.01;
        if (f == 0) return Math.max(0, t.speed() - 0.003);
        if (braking) return 0;
        if (f > 0 != t.direction() > 0) t.reverse();
        return Train.FAST;
    }

    // ------------------------------------------------------------------ Speichern

    void save(net.minecraft.world.level.storage.ValueOutput out) {
        out.putString("Mode", mode.name());
        out.putString("Target", target);
        out.putString("Station", station);
        out.putDouble("Power", power);
        out.putBoolean("Turned", turned);
        out.putInt("PlanAt", at);
        out.putInt("Waited", waited);
        out.putInt("Stay", stay);
        out.putString("Plan", String.join("\n", plan.stream().map(e -> e.until + " " + e.seconds + " " + e.station).toList()));
    }

    void load(net.minecraft.world.level.storage.ValueInput in) {
        plan.clear();
        for (String s : in.getStringOr("Plan", "").split("\n")) {
            String[] p = s.split(" ", 3);
            if (p.length == 3) plan.add(new Entry(p[2], Wait.valueOf(p[0]), Integer.parseInt(p[1])));
        }
        target = in.getStringOr("Target", "");
        station = in.getStringOr("Station", "");
        power = in.getDoubleOr("Power", 1);
        turned = in.getBooleanOr("Turned", false);
        at = plan.isEmpty() ? 0 : Math.floorMod(in.getIntOr("PlanAt", 0), plan.size());
        waited = in.getIntOr("Waited", 0);
        stay = in.getIntOr("Stay", 10);
        String m = in.getStringOr("Mode", "STOP").toUpperCase(Locale.ROOT);
        mode = Mode.STOP;
        for (Mode x : Mode.values()) if (x.name().equals(m) && (x != Mode.WAIT || !plan.isEmpty())) mode = x;
    }

    @Nullable Entry current() {
        return plan.isEmpty() ? null : plan.get(at);
    }
}
