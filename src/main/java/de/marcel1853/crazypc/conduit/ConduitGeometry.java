package de.marcel1853.crazypc.conduit;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Form eines Leitungsbündels wie bei Ender IO: höchstens vier Leitungen auf vier festen Plätzen eng um die Mitte
 * (Ecken eines Tetraeders) – in jeder Laufrichtung ein 2 × 2-Bündel, zwei Leitungen überdecken sich nie. Jede Art hat
 * überall denselben festen Platz ({@link #fixedSlot}); auch eine einzelne Leitung liegt dort, also leicht außermittig.
 * Wird von der Kollisionsform (Server und Client) und vom Modell genutzt.
 */
public final class ConduitGeometry {
    private ConduitGeometry() {
    }

    /** Halbe Breiten (in 1/16 Block) von Rohr, Würfel und Kasten – wie tools/assets/design_conduit_v6.py. */
    public static final float ARM = 1, CUBE = 1.5f, CASE = 2.75f;
    /** Anschluss am Gerät: Dicke der Platte, halbe Breite der Platte, Ende des Kästchens. */
    public static final float PLATE = 0.75f, PLATE_HALF = 4, CONNECTOR = 3.75f;

    private static final float O = 1.5f;   // Versatz der Plätze: Würfel stoßen genau aneinander
    private static final float[][] SLOT_POINTS = {
            {8 + O, 8 + O, 8 + O}, {8 + O, 8 - O, 8 - O}, {8 - O, 8 + O, 8 - O}, {8 - O, 8 - O, 8 + O}};

    /** Dicke des dunklen Stücks eines Farbadapters je Blockhälfte. */
    private static final float ADAPTER = 1;

    /** Einstellung am Geräteanschluss (gespeichert wird, was gesperrt ist; 0 = alles erlaubt). */
    public static final int NO_INSERT = 1, NO_EXTRACT = 2, OFF = 3;

    /** Sperren der Leitung auf Platz slot an Seite d (gepackt: je Platz und Seite 2 Bit). */
    public static int blocked(long blocked, int slot, Direction d) {
        return slot < 0 ? 0 : (int) (blocked >>> (slot * 6 + d.ordinal()) * 2) & 3;
    }

    public static long withBlocked(long blocked, int slot, Direction d, int value) {
        int shift = (slot * 6 + d.ordinal()) * 2;
        return blocked & ~(3L << shift) | (long) value << shift;
    }

    /** Netzwerkkabel an Seite d getrennt, weil dort ein fremder Computer steht (Bits 48–53 der Sperren). */
    static boolean cut(long blocked, Direction d) {
        return (blocked >>> 48 + d.ordinal() & 1) != 0;
    }

    static long withCuts(long blocked, int sides) {
        return blocked & ~(63L << 48) | (long) sides << 48;
    }

    /** Sperrt alle Plätze an den Seiten in sides (Bits 0–5). */
    static long withDisabled(long blocked, int sides) {
        for (Direction d : Direction.values()) {
            if ((sides & 1 << d.ordinal()) == 0) continue;
            for (int s = 0; s < ConduitTypes.MAX_PER_BLOCK; s++) blocked = withBlocked(blocked, s, d, OFF);
        }
        return blocked;
    }

    /** Mittelpunkt (x, y, z in 0–16) von Platz 0–3. */
    public static float[] point(int slot) {
        return SLOT_POINTS[slot];
    }

    /**
     * Fester Platz jeder Leitungsart – überall gleich, darum laufen Strecken, Ecken und Abzweige immer gerade weiter:
     * Wasser 0, Strom 1, Netzwerk Weiß bis Grau (Farbe 0–7) 2, Hellgrau bis Schwarz (Farbe 8–15) 3.
     * Die Item-Pipe teilt sich Platz 3 mit der zweiten Farbgruppe, Redstone Platz 0 mit dem Wasser – mehr als vier Leitungen passen nicht nebeneinander.
     */
    public static int fixedSlot(int type) {
        if (type == ConduitTypes.WATER || type == ConduitTypes.REDSTONE) return 0;
        if (type == ConduitTypes.POWER) return 1;
        return type < 8 ? 2 : 3;
    }

    /**
     * Plätze aus älteren Welten auf die festen Plätze bringen. Liegen dort zwei Netzwerkkabel derselben Farbgruppe
     * im selben Block, bekommt das zweite den nächsten freien Platz (und an der Blockgrenze ein Kupplungsstück).
     */
    static int fixedSlots(int types) {
        int fixed = 0;
        int[] ordered = ConduitTypes.ordered(types);
        List<Integer> rest = new ArrayList<>();
        for (int t : ordered) {
            int s = fixedSlot(t);
            if (slotType(fixed, s) < 0) fixed = withSlot(fixed, s, t);
            else rest.add(t);
        }
        for (int t : rest) {
            for (int s = 0; s < ConduitTypes.MAX_PER_BLOCK; s++) {
                if (slotType(fixed, s) < 0) {
                    fixed = withSlot(fixed, s, t);
                    break;
                }
            }
        }
        return fixed;
    }

    /** Art auf Platz slot oder −1 (Plätze gepackt: je 5 Bit, Art + 1). */
    public static int slotType(int slots, int slot) {
        return ((slots >>> (slot * 5)) & 31) - 1;
    }

    public static int withSlot(int slots, int slot, int type) {
        return (slots & ~(31 << (slot * 5))) | ((type + 1) << (slot * 5));
    }

    public static int slotOf(int slots, int type) {
        for (int s = 0; s < 4; s++) if (slotType(slots, s) == type) return s;
        return -1;
    }

    /** Was um ein Bündel herum liegt (Server: Welt, Client: Modelldaten beim Zeichnen). */
    public interface Neighbours {
        /** Leitungsarten des Nachbarbündels in Richtung d, oder 0, wenn dort keines ist. */
        int conduitTypes(Direction d);

        BlockState state(Direction d);

        /** Seiten mit Inventar, Tank oder von Hand angeschlossenem Redstone – die kennt nur der Server: {@link ConduitBlockEntity#handlerSides}. */
        int handlerSides();

        /** Farbadapter des Bündels, siehe {@link Adapters}. */
        long adapters();
    }

    /** Wie {@link #deviceAccepts}, dazu alles mit Inventar (Item-Pipe) oder Tank (Wasserleitung), auch aus anderen Mods. */
    static boolean accepts(int type, BlockState state, int sides, Direction d) {
        if (type == ConduitTypes.ITEMS) return (sides & 1 << d.ordinal()) != 0;
        if (type == ConduitTypes.REDSTONE && (sides & 1 << d.ordinal() + 12) != 0 && !state.isAir()) return true;   // von Hand angeschlossen
        if (type == ConduitTypes.POWER && (sides & 1 << d.ordinal() + 18) != 0) return true;   // Strom anderer Mods
        return type == ConduitTypes.WATER && (sides & 1 << d.ordinal() + 6) != 0 || deviceAccepts(type, state);
    }

    /** Verbindet sich eine Leitung dieser Art mit dem Gerät (Block) daneben? */
    public static boolean deviceAccepts(int type, BlockState state) {
        if (type == ConduitTypes.REDSTONE) return RedstoneNetworks.usesRedstone(state);
        if (!(state.getBlock() instanceof ConduitTarget t)) return false;
        if (type == ConduitTypes.ITEMS) return false;   // hängt am Inventar, nicht am Block
        if (type == ConduitTypes.POWER) return t.connectsPower(state);
        return type == ConduitTypes.WATER ? t.connectsWater(state) : t.connectsNetwork(state);
    }

    /**
     * Ergebnis: für jede Leitung (Reihenfolge wie {@link ConduitTypes#ordered}) ihr Platz (−1 = keiner) und die
     * Seiten mit Arm, dazu die Seiten mit Anschluss an ein Gerät.
     */
    public record Arms(int[] types, int[] slots, int[] masks, int plates, long blocked, long adapters) {
    }

    public static Arms arms(int types, long blocked, int slots, Neighbours n) {
        int[] ordered = ConduitTypes.ordered(types);
        int[] slotOf = new int[ordered.length];
        for (int i = 0; i < ordered.length; i++) slotOf[i] = slotOf(slots, ordered[i]);
        int[] masks = new int[ordered.length];
        int plates = 0;
        for (Direction d : Direction.values()) {
            int other = n.conduitTypes(d);
            BlockState st = other == 0 ? n.state(d) : null;
            for (int i = 0; i < ordered.length; i++) {
                int t = ordered[i];
                if ((other & (1 << t)) != 0 || other != 0 && Adapters.own(n.adapters(), d) == t) {
                    masks[i] |= 1 << d.ordinal();
                } else if (st != null && (blocked(blocked, slotOf[i], d) != OFF && !(t < 16 && cut(blocked, d)) && accepts(t, st, n.handlerSides(), d)
                        || t < 16 && (n.handlerSides() & 1 << d.ordinal() + 24) != 0)) {   // Netzwerkkabel führt sichtbar zum Mini-PC
                    masks[i] |= 1 << d.ordinal();
                    plates |= 1 << d.ordinal();
                }
            }
        }
        return new Arms(ordered, slotOf, masks, plates, blocked, n.adapters());
    }

    // ==================================================================
    // Bauteile (für Form und Modell)
    // ==================================================================

    public enum Kind {CUBE, PIPE, CONNECTOR, PLATE, CASE, ADAPTER}

    /** Ein Quader (x0, y0, z0, x1, y1, z1). line = Index in {@link Arms} oder −1, dir = Laufrichtung bzw. Seite. */
    public record Part(Kind kind, int line, @Nullable Direction dir, float[] box) {
    }

    /**
     * Alle Quader des Bündels. Gerade Strecke: je Leitung ein Würfel in der Blockmitte. Gehen mehrere Leitungen in
     * verschiedene Richtungen, sitzt stattdessen ein Kasten um alle. An Geräten Kästchen je Leitung und eine Platte.
     */
    public static List<Part> parts(Arms arms) {
        List<Part> out = new ArrayList<>();
        int all = 0, lines = 0;
        for (int i = 0; i < arms.types().length; i++) {
            if (arms.slots()[i] < 0) continue;
            all |= arms.masks()[i];
            lines++;
        }
        int axes = 0;
        for (Direction d : Direction.values()) if ((all & 1 << d.ordinal()) != 0) axes |= 1 << d.getAxis().ordinal();
        boolean straight = Integer.bitCount(axes) <= 1, cased = !straight && lines > 1;
        if (cased) out.add(new Part(Kind.CASE, -1, null, around(new float[]{8, 8, 8}, CASE)));
        for (int i = 0; i < arms.types().length; i++) {
            if (arms.slots()[i] < 0) continue;
            float[] p = point(arms.slots()[i]).clone();
            if (straight) p[axes == 0 ? 0 : Integer.numberOfTrailingZeros(axes)] = 8;   // alle Würfel auf einer Höhe
            if (!cased) out.add(new Part(Kind.CUBE, i, null, around(p, CUBE)));
            for (Direction d : Direction.values()) {
                if ((arms.masks()[i] & 1 << d.ordinal()) == 0) continue;
                boolean device = (arms.plates() & 1 << d.ordinal()) != 0;
                float at = p[d.getAxis().ordinal()], edge = d.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 16 - at : at;
                float start = cased ? 8 - CASE : edge - CUBE;
                out.add(new Part(Kind.PIPE, i, d, along(p, d, start, device ? CONNECTOR : 0, ARM)));
                if (device) out.add(new Part(Kind.CONNECTOR, i, d, along(p, d, CONNECTOR, PLATE, CUBE)));
            }
        }
        for (Direction d : Direction.values()) {
            if ((arms.plates() & 1 << d.ordinal()) != 0) out.add(new Part(Kind.PLATE, -1, d, along(new float[]{8, 8, 8}, d, PLATE, 0, PLATE_HALF)));
        }
        for (Direction d : Direction.values()) adapter(arms, d, out);
        return out;
    }

    /** Farbadapter: Kästchen in der eigenen Farbe und an der Blockkante ein dunkles Stück hinüber zum Platz der anderen. */
    private static void adapter(Arms arms, Direction d, List<Part> out) {
        int own = Adapters.own(arms.adapters(), d);
        for (int i = 0; i < arms.types().length; i++) {
            if (arms.types()[i] != own || arms.slots()[i] < 0 || (arms.masks()[i] & 1 << d.ordinal()) == 0) continue;
            float[] p = point(arms.slots()[i]);
            out.add(new Part(Kind.CONNECTOR, i, d, along(p, d, ADAPTER + 2 * CUBE, ADAPTER, CUBE)));
            float[] a = along(p, d, ADAPTER, 0, CUBE + 0.25f);
            float[] b = along(point(fixedSlot(Adapters.other(arms.adapters(), d))), d, ADAPTER, 0, CUBE + 0.25f);
            for (int k = 0; k < 3; k++) {
                a[k] = Math.min(a[k], b[k]);
                a[k + 3] = Math.max(a[k + 3], b[k + 3]);
            }
            out.add(new Part(Kind.ADAPTER, -1, d, a));
        }
    }

    private static float[] around(float[] p, float h) {
        return new float[]{p[0] - h, p[1] - h, p[2] - h, p[0] + h, p[1] + h, p[2] + h};
    }

    /** Quader um p Richtung d, von Abstand far bis near zur Blockkante, halbe Breite h. */
    public static float[] along(float[] p, Direction d, float far, float near, float h) {
        float[] b = around(p, h);
        int axis = d.getAxis().ordinal();
        boolean positive = d.getAxisDirection() == Direction.AxisDirection.POSITIVE;
        b[axis] = positive ? 16 - far : near;
        b[axis + 3] = positive ? 16 - near : far;
        return b;
    }

    // ==================================================================
    // Kollisionsform (zwischengespeichert)
    // ==================================================================

    private record ShapeKey(int types, int slots, int plates, long masks0, long masks1, long adapters, int type) {
    }

    private static final Map<ShapeKey, VoxelShape> SHAPES = new ConcurrentHashMap<>();

    /** Form des ganzen Bündels. */
    public static VoxelShape shape(Arms arms) {
        return shape(arms, -1);
    }

    /** Form einer einzelnen Leitung (für den Umriss); steckt sie ganz im Kasten, die des Kastens. type −1 = alles. */
    public static VoxelShape shape(Arms arms, int type) {
        long m0 = 0, m1 = 0;
        for (int i = 0; i < arms.masks().length; i++) {
            if (i < 8) m0 |= (long) arms.masks()[i] << (i * 6);
            else m1 |= (long) arms.masks()[i] << ((i - 8) * 6);
        }
        int typeMask = 0, slotMask = 0;
        for (int i = 0; i < arms.types().length; i++) {
            typeMask |= 1 << arms.types()[i];
            slotMask |= (arms.slots()[i] + 1) << (i * 3);
        }
        ShapeKey key = new ShapeKey(typeMask, slotMask, arms.plates(), m0, m1, arms.adapters(), type);
        VoxelShape cached = SHAPES.get(key);
        if (cached != null) return cached;
        VoxelShape shape = Shapes.empty();
        List<Part> parts = parts(arms);
        if (type >= 0) {
            List<Part> own = parts.stream().filter(p -> p.line() >= 0 && arms.types()[p.line()] == type).toList();
            parts = own.isEmpty() ? parts.stream().filter(p -> p.kind() == Kind.CASE).toList() : own;
        }
        for (Part part : parts) {
            float[] b = part.box();
            shape = Shapes.or(shape, Block.box(b[0], b[1], b[2], b[3], b[4], b[5]));
        }
        shape = shape.optimize();
        if (SHAPES.size() < 4096) SHAPES.put(key, shape);
        return shape;
    }

    /**
     * Art der Leitung, die der Strahl von from nach to (im Block, 0–1) zuerst trifft, auch hinter Kasten und
     * Platte. Trifft er keine, zählt die Leitung, an der er am dichtesten vorbeigeht; −1 nur ohne Leitungen.
     */
    public static int hitType(Arms arms, Vec3 from, Vec3 to) {
        int best = -1;
        double bestDist = Double.MAX_VALUE;
        List<Part> all = new ArrayList<>(parts(arms));
        for (int i = 0; i < arms.types().length; i++) {
            if (arms.slots()[i] >= 0) all.add(new Part(Kind.CUBE, i, null, around(point(arms.slots()[i]), CUBE)));   // steckt sonst im Kasten
        }
        for (Part part : all) {
            if (part.line() < 0) continue;
            float[] b = part.box();
            AABB box = new AABB(b[0] / 16, b[1] / 16, b[2] / 16, b[3] / 16, b[4] / 16, b[5] / 16);
            double dist = box.contains(from) ? 0 : box.clip(from, to).map(from::distanceToSqr).orElse(Double.MAX_VALUE);
            if (dist < bestDist) {
                bestDist = dist;
                best = arms.types()[part.line()];
            }
        }
        if (best >= 0) return best;
        Vec3 dir = to.subtract(from).normalize();
        for (int i = 0; i < arms.types().length; i++) {
            if (arms.slots()[i] < 0) continue;
            float[] p = point(arms.slots()[i]);
            double dist = new Vec3(p[0] / 16, p[1] / 16, p[2] / 16).subtract(from).cross(dir).lengthSqr();
            if (dist < bestDist) {
                bestDist = dist;
                best = arms.types()[i];
            }
        }
        return best;
    }

    /** Seite, auf die ein Treffpunkt (0–1 im Block) am ehesten zeigt – für das An- und Abklemmen. */
    public static @Nullable Direction faceNear(double x, double y, double z) {
        double[] dist = {y, 1 - y, z, 1 - z, x, 1 - x}; // DOWN, UP, NORTH, SOUTH, WEST, EAST
        int best = 0;
        for (int i = 1; i < 6; i++) if (dist[i] < dist[best]) best = i;
        return dist[best] < 0.3 ? Direction.from3DDataValue(best) : null;
    }
}
