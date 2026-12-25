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
    private static final Map<UUID, Set<GlobalPos>> CLAIMS = new ConcurrentHashMap<>();

    public static void register(RegisterTicketControllersEvent event) {
        event.register(TICKETS);
    }

    /** Chunk laden; false = abgeschaltet oder Grenze des Spielers erreicht. */
    static boolean claim(ServerLevel level, BlockPos pos, @Nullable UUID owner) {
        if (!CrazyConfig.enetChunkLoading()) return false;
        Set<GlobalPos> set = CLAIMS.computeIfAbsent(owner != null ? owner : NOBODY, k -> ConcurrentHashMap.newKeySet());
        GlobalPos gp = GlobalPos.of(level.dimension(), pos.immutable());
        if (!set.contains(gp) && set.size() >= CrazyConfig.enetChunkLimit()) return false;
        set.add(gp);
        TICKETS.forceChunk(level, pos, pos.getX() >> 4, pos.getZ() >> 4, true, true);
        return true;
    }

    static void release(ServerLevel level, BlockPos pos, @Nullable UUID owner) {
        Set<GlobalPos> set = CLAIMS.get(owner != null ? owner : NOBODY);
        if (set != null) set.remove(GlobalPos.of(level.dimension(), pos));
        TICKETS.forceChunk(level, pos, pos.getX() >> 4, pos.getZ() >> 4, false, true);
    }
}
