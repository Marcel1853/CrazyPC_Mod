package de.marcel1853.crazypc.music;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jspecify.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Läuft dasselbe Lied an mehreren Stellen (Boxen, Radios auf Empfang), hört jeder Spieler es nur von einer: der, die bei
 * ihm am lautesten ist. Mehrere zugleich kämen nie ganz gleichzeitig an und klängen doppelt.
 */
public final class SoundMix {
    /** Erst wechseln, wenn eine andere Stelle deutlich lauter ist, sonst springt es in der Mitte hin und her. */
    private static final double SWITCH = 1.25;
    private static final int EVERY = 5;

    public record Choice(SoundGroup group, BlockPos spot) {
    }

    private static final Set<SoundGroup> ACTIVE = ConcurrentHashMap.newKeySet();
    /** Lied → Spieler → Stelle; der Sprach-Thread liest mit. */
    private static final Map<String, Map<UUID, Choice>> CHOICES = new ConcurrentHashMap<>();

    private SoundMix() {
    }

    public static void register(IEventBus bus) {
        bus.addListener((ServerTickEvent.Post e) -> {
            if (!ACTIVE.isEmpty() && e.getServer().getTickCount() % EVERY == 0) tick();
        });
        bus.addListener((ServerStoppedEvent e) -> {
            ACTIVE.clear();
            CHOICES.clear();
        });
    }

    static void add(SoundGroup g) {
        ACTIVE.add(g);
        choose(g.song()).forEach(SoundGroup::updateListeners);
    }

    static void remove(SoundGroup g, String song) {
        if (ACTIVE.remove(g)) choose(song).forEach(SoundGroup::updateListeners);
    }

    /** Alle Lieder neu verteilen; läuft von selbst viermal je Sekunde. */
    public static void tick() {
        Set<String> songs = new HashSet<>();
        ACTIVE.forEach(g -> songs.add(g.song()));
        songs.forEach(s -> choose(s).forEach(SoundGroup::updateListeners));
    }

    /** Für jeden Spieler die Stelle bestimmen; liefert die Gruppen, bei denen sich etwas geändert hat. */
    private static Set<SoundGroup> choose(String song) {
        List<SoundGroup> groups = ACTIVE.stream().filter(g -> g.song().equals(song) && g.level() != null).toList();
        if (groups.isEmpty()) {
            CHOICES.remove(song);
            return Set.of();
        }
        Map<UUID, Choice> old = CHOICES.getOrDefault(song, Map.of()), now = new ConcurrentHashMap<>();
        Set<SoundGroup> changed = new HashSet<>();
        ServerLevel level = groups.getFirst().level();
        for (ServerPlayer p : level.players()) {
            Choice before = old.get(p.getUUID()), best = best(p, groups, before);
            if (best != null) now.put(p.getUUID(), best);
            if (java.util.Objects.equals(before, best)) continue;
            if (before != null && ACTIVE.contains(before.group())) changed.add(before.group());
            if (best != null) changed.add(best.group());
        }
        CHOICES.put(song, now);
        return changed;
    }

    private static @Nullable Choice best(ServerPlayer p, List<SoundGroup> groups, @Nullable Choice before) {
        Choice best = null;
        double loudest = 0;
        for (SoundGroup g : groups) {
            for (SoundGroup.Out o : g.outs()) {
                BlockPos s = o.pos();
                double d = Math.sqrt(p.distanceToSqr(s.getX() + 0.5, s.getY() + 0.5, s.getZ() + 0.5));
                double loud = o.tone().gain() * (1 - d / o.range());
                if (before != null && before.group() == g && before.spot().equals(s)) loud *= SWITCH;
                if (loud <= loudest) continue;
                loudest = loud;
                best = new Choice(g, s);
            }
        }
        return best;
    }

    /** Die Stelle dieser Gruppe, von der der Spieler das Lied hört; null = von keiner davon. */
    public static @Nullable BlockPos spot(UUID player, SoundGroup g) {
        Map<UUID, Choice> m = CHOICES.get(g.song());
        Choice c = m == null ? null : m.get(player);
        return c != null && c.group() == g ? c.spot() : null;
    }
}
