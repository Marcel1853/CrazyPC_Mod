package de.marcel1853.crazypc.smelter;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** Setzt für den Ofenkern die acht Blöcke zum Ofen zusammen, nimmt sie wieder auseinander und verbindet den Anschluss. */
final class SmelterFrame {
    /** Blöcke ändern, ohne dass die Nachbarn im Würfel sich gegenseitig prüfen. */
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private final SmelterBlockEntity core;
    private SmelterShape.@Nullable Plan plan;

    SmelterFrame(SmelterBlockEntity core) {
        this.core = core;
    }

    @Nullable BlockPos port() {
        return plan == null ? null : plan.port();
    }

    /** Ein Block fehlt, der Anschluss weiß davon aber noch nichts. */
    boolean broken() {
        return plan != null && !core.formed();
    }

    /** Steht der Ofen noch, oder ist er gerade fertig geworden? Ungeladene Chunks ändern nichts. */
    void inspect(ServerLevel level, boolean on) {
        SmelterShape.Plan now = SmelterShape.find(level, core.getBlockPos(), core.getBlockState());
        if (!now.loaded() && core.formed()) return;
        boolean whole = now.complete(core.tier());
        if (!whole || plan != null && !now.cells()[0].equals(plan.cells()[0])) release(level);
        if (!whole) return;
        plan = now;
        light(level, on);
        if (now.port() != null && level.getBlockEntity(now.port()) instanceof SmelterPort p) p.link(core);
    }

    /** Alle acht Blöcke zeigen ihren Teil des Ofens, an oder aus. */
    void light(ServerLevel level, boolean on) {
        if (plan == null) return;
        Direction facing = core.getBlockState().getValue(SmelterBlock.FACING);
        for (int i = 0; i < SmelterShape.CELLS; i++) put(level, plan.cells()[i], i + 1, facing, on);
    }

    private static void put(ServerLevel level, BlockPos pos, int cell, Direction facing, boolean on) {
        if (!level.isLoaded(pos)) return;
        BlockState s = level.getBlockState(pos);
        if (!(s.getBlock() instanceof SmelterBlock)) return;
        BlockState n = s.setValue(SmelterBlock.CELL, cell).setValue(SmelterBlock.FACING, facing).setValue(SmelterBlock.ON, on);
        if (n != s) level.setBlock(pos, n, QUIET);
    }

    /** Der Ofen steht nicht mehr: Anschluss abmelden, übrige Blöcke wieder einzeln. */
    private void release(ServerLevel level) {
        BlockState own = core.getBlockState();
        if (plan == null) {
            if (core.formed()) put(level, core.getBlockPos(), 0, own.getValue(SmelterBlock.FACING), false);
            return;
        }
        SmelterShape.Plan old = plan;
        plan = null;
        for (int i = 0; i < SmelterShape.CELLS; i++) {
            BlockPos p = old.cells()[i];
            BlockState s = level.isLoaded(p) ? level.getBlockState(p) : null;
            if (s != null && s.getBlock() instanceof SmelterBlock && s.getValue(SmelterBlock.CELL) == i + 1) put(level, p, 0, s.getValue(SmelterBlock.FACING), false);
        }
        if (old.port() != null && level.isLoaded(old.port()) && level.getBlockEntity(old.port()) instanceof SmelterPort p) p.release(core);
    }
}
