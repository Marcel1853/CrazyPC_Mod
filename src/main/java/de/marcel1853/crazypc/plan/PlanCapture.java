package de.marcel1853.crazypc.plan;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/** Nimmt ein Bauwerk aus der Welt auf. Läuft auf Server und Client, gelesen werden nur geladene Gegenden. */
public final class PlanCapture {
    private PlanCapture() {
    }

    /** Anders als {@link Level#hasChunkAt} stimmt das auch im Client, dort gilt sonst alles als geladen. */
    public static boolean loaded(Level level, BlockPos p) {
        return level.getChunkSource().hasChunk(p.getX() >> 4, p.getZ() >> 4);
    }

    /** Passt der Bereich in einen Bauplan? Beide Ecken gehören dazu. */
    public static boolean fits(BlockPos a, BlockPos b) {
        long w = side(a.getX(), b.getX()), h = side(a.getY(), b.getY()), l = side(a.getZ(), b.getZ());
        return Math.max(w, Math.max(h, l)) <= BuildPlan.MAX_SIDE && w * h * l <= BuildPlan.MAX_VOLUME;
    }

    private static int side(int a, int b) {
        return Math.abs(a - b) + 1;
    }

    public static BuildPlan read(Level level, BlockPos a, BlockPos b) throws PlanException {
        if (!fits(a, b)) throw new PlanException("Das Bauwerk ist zu groß");
        int x0 = Math.min(a.getX(), b.getX()), y0 = Math.min(a.getY(), b.getY()), z0 = Math.min(a.getZ(), b.getZ());
        BuildPlan.Builder out = new BuildPlan.Builder(side(a.getX(), b.getX()), side(a.getY(), b.getY()), side(a.getZ(), b.getZ()));
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = x0 >> 4; x <= x0 + out.width - 1 >> 4; x++) for (int z = z0 >> 4; z <= z0 + out.length - 1 >> 4; z++) {
            if (!loaded(level, m.set(x << 4, y0, z << 4))) throw new PlanException("Ein Teil ist zu weit weg, geh näher heran");
        }
        for (int y = 0; y < out.height; y++) for (int z = 0; z < out.length; z++) for (int x = 0; x < out.width; x++) {
            out.set(x, y, z, level.getBlockState(m.set(x0 + x, y0 + y, z0 + z)));
        }
        if (out.empty()) throw new PlanException("In diesem Bereich steht nichts");
        return out.build();
    }
}
