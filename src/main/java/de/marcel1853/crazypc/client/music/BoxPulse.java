package de.marcel1853.crazypc.client.music;

import de.marcel1853.crazypc.music.BeatMap;
import de.marcel1853.crazypc.network.BoxMotionPayload;
import net.minecraft.core.BlockPos;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Client: welche Boxen spielen gerade, und wie weit stehen ihre Membranen in diesem Augenblick heraus? */
public final class BoxPulse {
    /** Der Ton kommt über Puffer und Netz etwas später an als das Paket. */
    private static final int LATE_MS = 120;

    private record Motion(List<BlockPos> boxes, byte[] beats, long start) {
    }

    private record Box(Motion motion, float strength) {
    }

    private static final Map<Integer, Motion> MOTIONS = new HashMap<>();
    private static final Map<BlockPos, Box> BOXES = new HashMap<>();

    private BoxPulse() {
    }

    public static void handle(BoxMotionPayload p) {
        Motion old = MOTIONS.remove(p.id());
        if (old != null) old.boxes().forEach(b -> BOXES.computeIfPresent(b, (k, x) -> x.motion() == old ? null : x));
        byte[] beats = p.beats().length == 0 && old != null ? old.beats() : p.beats();
        if (p.boxes().isEmpty() || beats.length == 0) return;
        Motion m = new Motion(p.boxes(), beats, System.currentTimeMillis() - p.offsetMs() + LATE_MS);
        MOTIONS.put(p.id(), m);
        for (int i = 0; i < Math.min(p.boxes().size(), p.strength().length); i++) BOXES.put(p.boxes().get(i), new Box(m, p.strength()[i] / 100f));
    }

    public static boolean moving(BlockPos pos) {
        return !BOXES.isEmpty() && BOXES.containsKey(pos);
    }

    /** Auslenkung 0–1. */
    public static float level(BlockPos pos) {
        Box b = BOXES.get(pos);
        return b == null ? 0 : b.strength() * BeatMap.level(b.motion().beats(), System.currentTimeMillis() - b.motion().start());
    }

    public static void reset() {
        MOTIONS.clear();
        BOXES.clear();
    }
}
