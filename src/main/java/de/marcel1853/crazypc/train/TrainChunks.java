package de.marcel1853.crazypc.train;

import de.marcel1853.crazypc.enet.EnetChunks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.jspecify.annotations.Nullable;

/** Hält mit eingebautem Chunk-Loader-Modul 3 × 3 Chunks um die Lok wach, solange sie einen Auftrag hat. */
final class TrainChunks {
    private final Locomotive loco;
    /** Unter dieser Stelle angemeldet; gespeichert, damit nach einem Neustart nichts hängen bleibt. */
    @Nullable BlockPos anchor;
    private boolean claimed;

    TrainChunks(Locomotive loco) {
        this.loco = loco;
    }

    void tick(ServerLevel level) {
        boolean on = TrainSwitch.on() && loco.chunkModule && !loco.driver.state().equals("stopped") && !loco.driver.state().equals("derailed");
        if (!on) {
            release(level);
            return;
        }
        BlockPos at = loco.blockPosition();
        if (claimed && at.getX() >> 4 == anchor.getX() >> 4 && at.getZ() >> 4 == anchor.getZ() >> 4) return;
        if (!claimed && loco.tickCount % 20 != 0) return;
        release(level);
        claimed = EnetChunks.claim(level, at, loco.owner().id(), at, 16);
        if (claimed) anchor = at.immutable();
    }

    void release(ServerLevel level) {
        if (anchor != null) EnetChunks.release(level, anchor, loco.owner().id(), anchor, 16);
        anchor = null;
        claimed = false;
    }
}
