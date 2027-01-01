package de.marcel1853.crazypc.train;

import de.marcel1853.crazypc.enet.EnetChunks;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.jspecify.annotations.Nullable;

/**
 * Chunk-Loader-Modul der Lok: hält nur die Chunks wach, in denen der Zug steht, und das kurze Stück Gleis, das er vor sich sehen muss.
 * Die übrige Strecke bleibt entladen. Pflanzen und Monster ruhen auch in den gehaltenen Chunks.
 */
final class TrainChunks {
    private final Locomotive loco;
    /** Angemeldete Chunks; gespeichert, damit nach einem Neustart nichts hängen bleibt. */
    private final LongSet held = new LongOpenHashSet();
    /** Nur aus Welten bis 0.1.0: Mitte der früher gehaltenen 3 × 3 Chunks. */
    @Nullable BlockPos anchor;

    TrainChunks(Locomotive loco) {
        this.loco = loco;
    }

    static long key(BlockPos p) {
        return (long) (p.getX() >> 4) << 32 | (p.getZ() >> 4) & 0xFFFFFFFFL;
    }

    /** Unterwegs, oder das eigene Programm läuft und kann jederzeit losfahren. */
    private boolean wanted() {
        if (!TrainSwitch.on() || !loco.chunkModule || !loco.train.onTrack()) return false;
        return loco.computer.isOn() || !loco.driver.state().equals("stopped");
    }

    void tick(ServerLevel level) {
        if (anchor != null) {
            EnetChunks.release(level, anchor, loco.owner().id(), anchor, 16);
            anchor = null;
        }
        if (!wanted()) {
            release(level);
            return;
        }
        if (loco.tickCount % (held.isEmpty() ? 20 : 2) != 0) return;
        if (!EnetChunks.claim(loco.getUUID(), loco.owner().id())) {
            release(level);
            return;
        }
        LongSet want = loco.train.chunks();
        for (long c : want) if (held.add(c)) force(level, c, true);
        for (LongIterator it = held.iterator(); it.hasNext(); ) {
            long c = it.nextLong();
            if (want.contains(c)) continue;
            force(level, c, false);
            it.remove();
        }
    }

    private void force(ServerLevel level, long c, boolean on) {
        EnetChunks.TICKETS.forceChunk(level, loco.getUUID(), (int) (c >> 32), (int) c, on, false);
    }

    void release(ServerLevel level) {
        if (held.isEmpty()) return;
        for (long c : held) force(level, c, false);
        held.clear();
        EnetChunks.release(loco.getUUID(), loco.owner().id());
    }

    int count() {
        return held.size();
    }

    int[] save() {
        int[] out = new int[held.size() * 2];
        int i = 0;
        for (long c : held) {
            out[i++] = (int) (c >> 32);
            out[i++] = (int) c;
        }
        return out;
    }

    void load(int[] d) {
        held.clear();
        for (int i = 0; i + 1 < d.length; i += 2) held.add((long) d[i] << 32 | d[i + 1] & 0xFFFFFFFFL);
    }
}
