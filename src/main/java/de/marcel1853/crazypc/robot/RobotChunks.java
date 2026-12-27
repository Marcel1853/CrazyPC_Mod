package de.marcel1853.crazypc.robot;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.Lang;
import de.marcel1853.crazypc.enet.EnetChunks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.jspecify.annotations.Nullable;

/** Chunk-Loader-Modul: hält 3 × 3 Chunks um den Roboter geladen, solange sein Programm läuft. Zählt zur Grenze je Spieler. */
final class RobotChunks {
    private static final int RETRY = 100;

    private final RobotCore core;
    /** Unter dieser Stelle sind die Chunks angemeldet; gespeichert, damit sie nach dem Laden der Welt nicht hängen bleiben. */
    @Nullable BlockPos anchor;
    private boolean claimed, refused;

    RobotChunks(RobotCore core) {
        this.core = core;
    }

    boolean active() {
        return claimed;
    }

    /** on: Das Programm läuft oder läuft nach dem Laden gleich weiter. */
    void tick(ServerLevel level, boolean on) {
        BlockPos at = core.be.getBlockPos();
        if (!on || core.modules(RobotModule.CHUNKS) == 0) {
            release(level);
            refused = false;
            return;
        }
        if (refused && level.getGameTime() % RETRY != 0) return;
        if (!core.pay(RobotModule.CHUNKS_USE)) {
            release(level);
            return;
        }
        if (claimed && at.getX() >> 4 == anchor.getX() >> 4 && at.getZ() >> 4 == anchor.getZ() >> 4) return;
        release(level);
        claimed = EnetChunks.claim(level, at, core.be.netOwner().id(), at, 16);
        if (claimed) anchor = at.immutable();
        else if (!refused) Lang.with(() -> core.be.getComputer().language, () -> core.log.line(1, tr("Chunk-Loader aus: Du hast schon zu viele, oder der Server verbietet sie")));
        refused = !claimed;
        core.be.setChanged();
    }

    void release(ServerLevel level) {
        if (anchor != null) {
            EnetChunks.release(level, anchor, core.be.netOwner().id(), anchor, 16);
            core.be.setChanged();
        }
        anchor = null;
        claimed = false;
    }
}
