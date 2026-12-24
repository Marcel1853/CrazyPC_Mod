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

    /** Halbe Breite der Glasröhre und des Knotens (in 1/16 Block). */
    public static final float ARM = 1.1f, CORE = 1.1f;

    private static final float O = 1.25f;   // wie design_conduit.py: eng um die Mitte, in jeder Richtung ein 2 × 2-Bündel
    private static final float[][] SLOT_POINTS = {
            {8 + O, 8 + O, 8 + O}, {8 + O, 8 - O, 8 - O}, {8 - O, 8 + O, 8 - O}, {8 - O, 8 - O, 8 + O}};

    /** Mittelpunkt (x, y, z in 0–16) von Platz 0–3. */
    public static float[] point(int slot) {
        return SLOT_POINTS[slot];
    }

    /**
     * Fester Platz jeder Leitungsart – überall gleich, darum laufen Strecken, Ecken und Abzweige immer gerade weiter:
     * Wasser 0, Strom 1, Netzwerk Weiß bis Grau (Farbe 0–7) 2, Hellgrau bis Schwarz (Farbe 8–15) 3.
     */
    public static int fixedSlot(int type) {
        if (type == ConduitTypes.WATER) return 0;
        if (type == ConduitTypes.POWER) return 1;
        return type < 8 ? 2 : 3;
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
    }

    /** Verbindet sich eine Leitung dieser Art mit dem Gerät (Block) daneben? */
    public static boolean deviceAccepts(int type, BlockState state) {
        if (!(state.getBlock() instanceof ConduitTarget t)) return false;
        if (type == ConduitTypes.POWER) return t.connectsPower(state);
        return type == ConduitTypes.WATER ? t.connectsWater(state) : t.connectsNetwork(state);
    }

    /**
     * Ergebnis: für jede Leitung (Reihenfolge wie {@link ConduitTypes#ordered}) ihr Platz (−1 = keiner) und die
     * Seiten mit Arm, dazu die Seiten mit Anschluss an ein Gerät.
     */
    public record Arms(int[] types, int[] slots, int[] masks, int plates) {
    }

    public static Arms arms(int types, int disabled, int slots, Neighbours n) {
        int[] ordered = ConduitTypes.ordered(types);
        int[] slotOf = new int[ordered.length];
        for (int i = 0; i < ordered.length; i++) slotOf[i] = slotOf(slots, ordered[i]);
        int[] masks = new int[ordered.length];
        int plates = 0;
        for (Direction d : Direction.values()) {
            int other = n.conduitTypes(d);
            BlockState st = other == 0 ? n.state(d) : null;
            boolean open = (disabled & (1 << d.ordinal())) == 0;
            for (int i = 0; i < ordered.length; i++) {
                int t = ordered[i];
                if ((other & (1 << t)) != 0) {
                    masks[i] |= 1 << d.ordinal();
                } else if (st != null && open && deviceAccepts(t, st)) {
                    masks[i] |= 1 << d.ordinal();
                    plates |= 1 << d.ordinal();
                }
            }
        }
        return new Arms(ordered, slotOf, masks, plates);
    }

    /** Quader (x0, y0, z0, x1, y1, z1) des Arms von Punkt p zur Seite d. */
    public static float[] arm(float[] p, Direction d) {
        float[] lo = {p[0] - ARM, p[1] - ARM, p[2] - ARM}, hi = {p[0] + ARM, p[1] + ARM, p[2] + ARM};
        int axis = d.getAxis().ordinal();
        if (d.getAxisDirection() == Direction.AxisDirection.POSITIVE) {
            lo[axis] = p[axis] + CORE;
            hi[axis] = 16;
        } else {
            lo[axis] = 0;
            hi[axis] = p[axis] - CORE;
        }
        return new float[]{lo[0], lo[1], lo[2], hi[0], hi[1], hi[2]};
    }

    /** 1–3, wenn die Leitung genau gerade durch eine Achse läuft (x, y, z), sonst 0. */
    public static int straightAxis(int mask) {
        for (Direction.Axis a : Direction.Axis.values()) {
            int both = (1 << Direction.fromAxisAndDirection(a, Direction.AxisDirection.POSITIVE).ordinal())
                    | (1 << Direction.fromAxisAndDirection(a, Direction.AxisDirection.NEGATIVE).ordinal());
            if (mask == both) return 1 + a.ordinal();
        }
        return 0;
    }

    public static float[] core(float[] p) {
        return new float[]{p[0] - CORE, p[1] - CORE, p[2] - CORE, p[0] + CORE, p[1] + CORE, p[2] + CORE};
    }

    /** Kleine Anschlussplatte einer Leitung an einer Geräteseite. */
    public static float[] plate(float[] p, Direction d) {
        float h = O;
        float[] lo = {p[0] - h, p[1] - h, p[2] - h}, hi = {p[0] + h, p[1] + h, p[2] + h};
        int axis = d.getAxis().ordinal();
        if (d.getAxisDirection() == Direction.AxisDirection.POSITIVE) {
            lo[axis] = 15.25f;
            hi[axis] = 16;
        } else {
            lo[axis] = 0;
            hi[axis] = 0.75f;
        }
        return new float[]{lo[0], lo[1], lo[2], hi[0], hi[1], hi[2]};
    }

    // ==================================================================
    // Kollisionsform (zwischengespeichert)
    // ==================================================================

    private record ShapeKey(int types, int slots, int plates, long masks0, long masks1) {
    }

    private static final Map<ShapeKey, VoxelShape> SHAPES = new ConcurrentHashMap<>();

    public static VoxelShape shape(Arms arms) {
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
        ShapeKey key = new ShapeKey(typeMask, slotMask, arms.plates(), m0, m1);
        VoxelShape cached = SHAPES.get(key);
        if (cached != null) return cached;
        List<float[]> boxes = boxes(arms);
        VoxelShape shape = Shapes.empty();
        for (float[] b : boxes) shape = Shapes.or(shape, Block.box(b[0], b[1], b[2], b[3], b[4], b[5]));
        shape = shape.optimize();
        if (SHAPES.size() < 4096) SHAPES.put(key, shape);
        return shape;
    }

    /** Alle Quader des Bündels (ohne Farbe) – für die Form. */
    public static List<float[]> boxes(Arms arms) {
        List<float[]> out = new ArrayList<>();
        for (int i = 0; i < arms.types().length; i++) addBoxes(out, arms, i);
        return out;
    }

    /** Quader der i-ten Leitung. */
    private static void addBoxes(List<float[]> out, Arms arms, int i) {
        if (arms.slots()[i] < 0) return;
        float[] p = point(arms.slots()[i]);
        out.add(core(p));
        for (Direction d : Direction.values()) {
            if ((arms.masks()[i] & (1 << d.ordinal())) == 0) continue;
            out.add(arm(p, d));
            if ((arms.plates() & (1 << d.ordinal())) != 0) out.add(plate(p, d));
        }
    }

    /** Art der Leitung, die der Strahl von from nach to (im Block, 0–1) zuerst trifft, oder −1. */
    public static int hitType(Arms arms, Vec3 from, Vec3 to) {
        int best = -1;
        double bestDist = Double.MAX_VALUE;
        for (int i = 0; i < arms.types().length; i++) {
            List<float[]> own = new ArrayList<>();
            addBoxes(own, arms, i);
            for (float[] b : own) {
                AABB box = new AABB(b[0] / 16, b[1] / 16, b[2] / 16, b[3] / 16, b[4] / 16, b[5] / 16);
                double dist = box.contains(from) ? 0 : box.clip(from, to).map(from::distanceToSqr).orElse(Double.MAX_VALUE);
                if (dist < bestDist) {
                    bestDist = dist;
                    best = arms.types()[i];
                }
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
