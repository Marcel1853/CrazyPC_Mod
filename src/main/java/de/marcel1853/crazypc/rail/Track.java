package de.marcel1853.crazypc.rail;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** Gleise ablaufen und Loren darauf finden. Funktioniert mit allen Schienen, auch mit denen anderer Mods. */
public final class Track {
    private Track() {
    }

    /** Eine Schiene und die Richtung, in der man sie befährt. */
    public record Step(BlockPos pos, Direction heading) {
    }

    /** Die nächste Schiene, wenn man mit dieser Richtung auf {@code at} fährt; null am Ende des Gleises. */
    public static @Nullable Step next(Level level, Step at) {
        RailShape shape = shape(level, at);
        Direction out = shape == null ? null : exit(shape, at.heading.getOpposite());
        return out == null ? null : follow(level, at.pos, out, up(shape) == out);
    }

    /** So liegt das Gleis für jemanden, der mit dieser Richtung darauffährt; null = keine Schiene. */
    public static @Nullable RailShape shape(Level level, Step at) {
        if (!level.isLoaded(at.pos)) return null;
        BlockState s = level.getBlockState(at.pos);
        if (!BaseRailBlock.isRail(s)) return null;
        return s.getBlock() instanceof RailSwitchBlock ? RailSwitchBlock.shapeFrom(s, at.heading.getOpposite())
                : ((BaseRailBlock) s.getBlock()).getRailDirection(s, level, at.pos, null);
    }

    /** Die Schiene hinter dem Ausgang {@code out}; {@code up} = dort geht es hinauf. */
    public static @Nullable Step follow(Level level, BlockPos pos, Direction out, boolean up) {
        BlockPos beside = pos.relative(out);
        if (!level.isLoaded(beside)) return null;
        if (up) beside = beside.above();
        if (BaseRailBlock.isRail(level, beside)) return new Step(beside, out);
        return BaseRailBlock.isRail(level, beside.below()) ? new Step(beside.below(), out) : null;
    }

    /** Wo kommt man heraus, wenn man von {@code from} hineinfährt? null, wenn dort kein Gleis ankommt. */
    public static @Nullable Direction exit(RailShape shape, Direction from) {
        Direction[] e = ends(shape);
        return e[0] == from ? e[1] : e[1] == from ? e[0] : null;
    }

    private static Direction[] ends(RailShape shape) {
        return switch (shape) {
            case NORTH_SOUTH, ASCENDING_NORTH, ASCENDING_SOUTH -> new Direction[]{Direction.NORTH, Direction.SOUTH};
            case EAST_WEST, ASCENDING_EAST, ASCENDING_WEST -> new Direction[]{Direction.EAST, Direction.WEST};
            case SOUTH_EAST -> new Direction[]{Direction.SOUTH, Direction.EAST};
            case SOUTH_WEST -> new Direction[]{Direction.SOUTH, Direction.WEST};
            case NORTH_WEST -> new Direction[]{Direction.NORTH, Direction.WEST};
            case NORTH_EAST -> new Direction[]{Direction.NORTH, Direction.EAST};
        };
    }

    /** Seite, zu der das Gleis ansteigt, sonst null. */
    public static @Nullable Direction up(RailShape shape) {
        return switch (shape) {
            case ASCENDING_NORTH -> Direction.NORTH;
            case ASCENDING_SOUTH -> Direction.SOUTH;
            case ASCENDING_EAST -> Direction.EAST;
            case ASCENDING_WEST -> Direction.WEST;
            default -> null;
        };
    }

    /** Alle Loren, die gerade auf dieser Schiene stehen oder fahren. */
    public static List<AbstractMinecart> carts(Level level, BlockPos rail) {
        return level.getEntitiesOfClass(AbstractMinecart.class, new AABB(rail).expandTowards(0, 1, 0),
                c -> c.isAlive() && de.marcel1853.crazypc.port.PortUtil.railPos(c).equals(rail));
    }
}
