package de.marcel1853.crazypc.train;

import de.marcel1853.crazypc.rail.Track;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Iterator;

/**
 * Das Gleis unter einem Zug als Linie. Gemessen wird in Blöcken entlang der Strecke: Nach vorn (Blickrichtung der Lok) wächst der Wert.
 * Was einmal zur Linie gehört, ändert sich nicht mehr, auch wenn unter dem Zug eine Weiche umgestellt wird.
 */
final class TrainPath {
    /** Eine Schiene: hinein in Richtung {@code in} am Punkt a, hinaus in Richtung {@code out} am Punkt b. */
    record Piece(BlockPos pos, Direction in, Direction out, Vec3 a, Vec3 b) {
        static @Nullable Piece of(Level level, Track.@Nullable Step at) {
            RailShape shape = at == null ? null : Track.shape(level, at);
            Direction out = shape == null ? null : Track.exit(shape, at.heading().getOpposite());
            return out == null ? null : of(at.pos(), at.heading(), out, Track.up(shape));
        }

        private static Piece of(BlockPos pos, Direction in, Direction out, @Nullable Direction up) {
            return new Piece(pos, in, out, edge(pos, in.getOpposite(), up), edge(pos, out, up));
        }

        private static Vec3 edge(BlockPos p, Direction side, @Nullable Direction up) {
            return new Vec3(p.getX() + 0.5 + side.getStepX() * 0.5, p.getY() + 0.0625 + (side == up ? 1 : 0), p.getZ() + 0.5 + side.getStepZ() * 0.5);
        }

        double length() {
            return a.distanceTo(b);
        }

        /** Dieselbe Schiene in Gegenrichtung. */
        Piece turned() {
            return new Piece(pos, out.getOpposite(), in.getOpposite(), b, a);
        }

        /** Die Schiene dahinter. */
        Track.@Nullable Step next(Level level) {
            return Track.follow(level, pos, out, b.y > pos.getY() + 0.5);
        }
    }

    final ArrayDeque<Piece> pieces = new ArrayDeque<>();
    /** Hier beginnt die erste Schiene. */
    double start;

    double end() {
        double e = start;
        for (Piece p : pieces) e += p.length();
        return e;
    }

    /** Verlängert die Linie, bis sie von..bis abdeckt; false, wenn das Gleis vorher aufhört. */
    boolean cover(Level level, double from, double to) {
        double end = end();
        while (end < to) {
            Piece p = Piece.of(level, pieces.getLast().next(level));
            if (p == null) return false;
            pieces.addLast(p);
            end += p.length();
        }
        while (start > from) {
            Piece p = Piece.of(level, pieces.getFirst().turned().next(level));
            if (p == null) return false;
            pieces.addFirst(p.turned());
            start -= p.length();
        }
        return true;
    }

    /** Vergisst Schienen, die ganz außerhalb liegen. */
    void trim(double from, double to) {
        while (pieces.size() > 1 && start + pieces.getFirst().length() < from) start += pieces.removeFirst().length();
        while (pieces.size() > 1 && end() - pieces.getLast().length() > to) pieces.removeLast();
    }

    Vec3 at(double s) {
        double from = start;
        Piece p = pieces.getFirst();
        for (Iterator<Piece> it = pieces.iterator(); it.hasNext(); ) {
            p = it.next();
            if (s <= from + p.length() || !it.hasNext()) break;
            from += p.length();
        }
        return p.a.lerp(p.b, (s - from) / p.length());
    }

    BlockPos railAt(double s) {
        double from = start;
        for (Piece p : pieces) {
            from += p.length();
            if (s <= from) return p.pos;
        }
        return pieces.getLast().pos;
    }

    /** Liegen noch alle Schienen? */
    boolean intact(Level level) {
        for (Piece p : pieces) if (level.isLoaded(p.pos) && !BaseRailBlock.isRail(level, p.pos)) return false;
        return true;
    }

    int[] save() {
        int[] out = new int[pieces.size() * 6];
        int i = 0;
        for (Piece p : pieces) {
            Direction up = p.a.y > p.b.y ? p.in.getOpposite() : p.b.y > p.a.y ? p.out : null;
            for (int v : new int[]{p.pos.getX(), p.pos.getY(), p.pos.getZ(), p.in.ordinal(), p.out.ordinal(), up == null ? -1 : up.ordinal()}) out[i++] = v;
        }
        return out;
    }

    static @Nullable TrainPath load(int[] d, double start) {
        if (d.length < 6) return null;
        TrainPath path = new TrainPath();
        path.start = start;
        Direction[] all = Direction.values();
        for (int i = 0; i + 5 < d.length; i += 6) {
            path.pieces.add(Piece.of(new BlockPos(d[i], d[i + 1], d[i + 2]), all[d[i + 3] % 6], all[d[i + 4] % 6], d[i + 5] < 0 ? null : all[d[i + 5] % 6]));
        }
        return path;
    }
}
