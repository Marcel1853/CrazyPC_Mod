package de.marcel1853.crazypc.music;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.enet.EnetNetwork;
import de.marcel1853.crazypc.enet.EnetState;
import de.marcel1853.crazypc.enet.Radio;
import de.marcel1853.crazypc.security.PlayerRef;
import de.marcel1853.crazypc.security.Security;
import de.marcel1853.crazypc.security.SecurityBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.ToDoubleFunction;

/**
 * Laufende Musiksendungen der Computer. Gesendet wird über die Funkgeräte des Ender-Netzes; Antennen und Masten
 * leiten weiter (Protokoll „music“). Eine Sendung bleibt in ihrer Dimension. Nur auf dem Server-Thread.
 */
public final class MusicBroadcast {
    public static final int MIN_FREQ = 1, MAX_FREQ = 99;
    public static final String PROTOCOL = "music";
    /** Meldet sich ein Sender so lange (Ticks) nicht, ist er weg (z. B. Chunk entladen). */
    private static final int TIMEOUT = 40;
    private static final Map<ResourceKey<Level>, Map<MusicPlayer, Station>> STATIONS = new ConcurrentHashMap<>();

    /** Eine Sendung: {@code reached} = erreichte Funkgeräte, {@code senders} = die davon, die selbst abstrahlen. */
    public record Station(int frequency, MusicFiles.Track track, long start, long seen,
                          Set<Radio> reached, List<Radio> senders, List<SecurityBlockEntity> locks) {
        private double distance(BlockPos p) {
            return senders.stream().mapToDouble(s -> s.getBlockPos().distSqr(p)).min().orElse(Double.MAX_VALUE);
        }
    }

    private MusicBroadcast() {
    }

    /** Sendung starten oder auffrischen (jede Sekunde); false = kein Funkgerät mit Strom. */
    static boolean send(Computer c, MusicPlayer player, int frequency, MusicFiles.Track track, long start) {
        end(player);
        if (!(c.host.getLevel() instanceof ServerLevel level)) return false;
        List<Radio> own = EnetNetwork.radiosOf(c);
        if (own.isEmpty()) return false;
        EnetNetwork.Message m = EnetNetwork.message(c.getId(), -1, null, PROTOCOL, EnetState.of(c).key);
        List<Radio> reached = EnetNetwork.reach(own, m, false);
        List<Radio> senders = reached.stream().filter(r -> own.contains(r) || r.forwards(m)).toList();
        senders.forEach(Radio::markOnAir);
        STATIONS.computeIfAbsent(level.dimension(), k -> new ConcurrentHashMap<>())
                .put(player, new Station(frequency, track, start, level.getGameTime(), Set.copyOf(reached), senders, Security.locks(level, c.host.getBlockPos())));
        return true;
    }

    static void end(MusicPlayer player) {
        STATIONS.values().forEach(m -> m.remove(player));
    }

    /** Nächste Sendung, die an dieser Stelle zu empfangen ist (für den Radio-Block). */
    public static @Nullable Station at(ServerLevel level, BlockPos pos, int frequency) {
        PlayerRef owner = level.getBlockEntity(pos) instanceof MusicRadioBlockEntity r ? r.owner() : PlayerRef.NONE;
        return nearest(level, frequency, s -> {
            if (!Security.hears(level, s.locks(), pos, owner)) return Double.MAX_VALUE;
            double best = Double.MAX_VALUE;
            for (Radio r : s.senders()) {
                double d = r.getBlockPos().distSqr(pos);
                if (d <= (double) r.range() * r.range()) best = Math.min(best, d);
            }
            return best;
        });
    }

    /** Nächste Sendung, die eines der Funkgeräte des Computers erreicht. */
    static @Nullable Station of(Computer c, int frequency) {
        if (!(c.host.getLevel() instanceof ServerLevel level)) return null;
        Collection<Radio> own = EnetNetwork.radiosOf(c);
        PlayerRef owner = Security.ownerOf(level, c.host.getBlockPos());
        return nearest(level, frequency, s -> !Security.hears(level, s.locks(), c.host.getBlockPos(), owner) ? Double.MAX_VALUE : own.stream().filter(s.reached()::contains)
                .mapToDouble(r -> s.distance(r.getBlockPos())).min().orElse(Double.MAX_VALUE));
    }

    private static @Nullable Station nearest(ServerLevel level, int frequency, ToDoubleFunction<Station> distance) {
        Map<MusicPlayer, Station> all = STATIONS.get(level.dimension());
        if (all == null) return null;
        long now = level.getGameTime();
        all.values().removeIf(s -> now - s.seen() > TIMEOUT || now < s.seen());
        Station best = null;
        double bestD = Double.MAX_VALUE;
        for (Station s : all.values()) {
            if (s.frequency() != frequency) continue;
            double d = distance.applyAsDouble(s);
            if (d < bestD) {
                bestD = d;
                best = s;
            }
        }
        return best;
    }

    /** Welt geschlossen, siehe {@link de.marcel1853.crazypc.core.WorldMemory}. */
    public static void forgetAll() {
        STATIONS.clear();
    }
}
