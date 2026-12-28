package de.marcel1853.crazypc.train;

import de.marcel1853.crazypc.core.init.ModTrains;
import de.marcel1853.crazypc.rail.Track;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Lädt Loks: auf der Bahnhofsschiene selbst und während der Fahrt auf Strom- und Schnellfahrschienen, solange die ohne Lücke
 * mit einer Bahnhofsschiene verbunden sind, die Strom hat.
 */
final class TrainPower {
    /** So viel FE lädt die Lok je Tick, und so weit trägt die Stromschiene. */
    static final int RATE = 1_000, REACH = 256;

    private TrainPower() {
    }

    static boolean live(BlockState s) {
        return s.is(ModTrains.ELECTRIC_RAIL.get()) || s.is(ModTrains.FAST_RAIL.get()) || s.is(ModTrains.STATION_RAIL.get());
    }

    static void charge(ServerLevel level, Locomotive l) {
        if (!Train.powered() || l.energy() >= Locomotive.CAPACITY) return;
        BlockPos rail = de.marcel1853.crazypc.port.PortUtil.railPos(l);
        if (!live(level.getBlockState(rail))) return;
        if (l.source == null || l.tickCount % 20 == 0 || l.source.isRemoved() || l.source.energy.getAmountAsInt() <= 0) {
            if (l.source != null || l.tickCount % 20 == 0 || level.getBlockEntity(rail) instanceof StationRail) l.source = find(level, rail);
        }
        if (l.source == null) return;
        int have = l.source.energy.getAmountAsInt(), took = l.charge(Math.min(RATE, have));
        if (took > 0) l.source.energy.set(have - took);
    }

    /** Nächste Bahnhofsschiene mit Strom, in beide Richtungen gesucht. */
    private static @Nullable StationRail find(ServerLevel level, BlockPos from) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            Track.Step at = new Track.Step(from, d);
            for (int i = 0; at != null && i < REACH && live(level.getBlockState(at.pos())); i++) {
                if (level.getBlockEntity(at.pos()) instanceof StationRail r && r.energy.getAmountAsInt() > 0) return r;
                at = Track.next(level, at);
            }
        }
        return null;
    }
}
