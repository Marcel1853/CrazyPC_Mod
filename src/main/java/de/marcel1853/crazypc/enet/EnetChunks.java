package de.marcel1853.crazypc.enet;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.config.CrazyConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.common.world.chunk.RegisterTicketControllersEvent;
import net.neoforged.neoforge.common.world.chunk.TicketController;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Chunk-Laden für Sendemast und Ender-Sender: Solange sie laufen, halten sie ihren eigenen Chunk geladen.
 * Je Spieler (wer den Block gesetzt hat) höchstens {@link CrazyConfig#enetChunkLimit()} Geräte.
 * Nach einem Neustart stellt NeoForge die Tickets wieder her; die Geräte melden sich dann beim ersten Tick neu an.
 */
public final class EnetChunks {
    private EnetChunks() {
    }

    public static final TicketController TICKETS = new TicketController(ResourceLocation.fromNamespaceAndPath(CrazyPC.MODID, "enet"));
    /** Für Blöcke ohne bekannten Besitzer (z. B. per Befehl gesetzt). */
    private static final UUID NOBODY = new UUID(0, 0);
    private static final Map<UUID, Set<Object>> CLAIMS = new ConcurrentHashMap<>();

    public static void register(RegisterTicketControllersEvent event) {
        event.register(TICKETS);
    }

    /** Wie unten, für ein Gerät, das auch in Nachbarchunks steht: alle Chunks im Umkreis der Mitte, gezählt als eines. */
    public static boolean claim(ServerLevel level, BlockPos pos, @Nullable UUID owner, BlockPos center, int radius) {
        if (!claim(level, pos, owner)) return false;
        force(level, pos, center, radius, true);
        return true;
    }

    public static void release(ServerLevel level, BlockPos pos, @Nullable UUID owner, BlockPos center, int radius) {
        force(level, pos, center, radius, false);
        release(level, pos, owner);
    }

    private static void force(ServerLevel level, BlockPos pos, BlockPos center, int radius, boolean on) {
        for (int x = center.getX() - radius >> 4; x <= center.getX() + radius >> 4; x++) {
            for (int z = center.getZ() - radius >> 4; z <= center.getZ() + radius >> 4; z++) TICKETS.forceChunk(level, pos, x, z, on, true);
        }
    }

    /** Zählt einen Zug zur Grenze des Spielers, ohne selbst etwas zu laden; darf wiederholt werden. false = nicht erlaubt. */
    public static boolean claim(UUID train, @Nullable UUID owner) {
        return CrazyConfig.enetChunkLoading() && count(train, owner);
    }

    public static void release(UUID train, @Nullable UUID owner) {
        uncount(train, owner);
    }

    private static boolean count(Object what, @Nullable UUID owner) {
        Set<Object> set = CLAIMS.computeIfAbsent(owner != null ? owner : NOBODY, k -> ConcurrentHashMap.newKeySet());
        if (!set.contains(what) && set.size() >= CrazyConfig.enetChunkLimit()) return false;
        set.add(what);
        return true;
    }

    private static void uncount(Object what, @Nullable UUID owner) {
        Set<Object> set = CLAIMS.get(owner != null ? owner : NOBODY);
        if (set != null) set.remove(what);
    }

    /** Chunk laden; false = abgeschaltet oder Grenze des Spielers erreicht. */
    static boolean claim(ServerLevel level, BlockPos pos, @Nullable UUID owner) {
        if (!CrazyConfig.enetChunkLoading()) return false;
        if (!count(GlobalPos.of(level.dimension(), pos.immutable()), owner)) return false;
        TICKETS.forceChunk(level, pos, pos.getX() >> 4, pos.getZ() >> 4, true, true);
        return true;
    }

    static void release(ServerLevel level, BlockPos pos, @Nullable UUID owner) {
        uncount(GlobalPos.of(level.dimension(), pos), owner);
        TICKETS.forceChunk(level, pos, pos.getX() >> 4, pos.getZ() >> 4, false, true);
    }

    /** Welt geschlossen, siehe {@link de.marcel1853.crazypc.core.WorldMemory}. */
    public static void forgetAll() {
        CLAIMS.clear();
    }
}
