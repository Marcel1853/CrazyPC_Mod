package de.marcel1853.crazypc.client;

import de.marcel1853.crazypc.conduit.ConduitBlockEntity;
import de.marcel1853.crazypc.conduit.ConduitTypes;
import de.marcel1853.crazypc.conduit.Facades;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Was der eigene Spieler gerade von den Leitungen sieht; wechselt es, werden nur die betroffenen Blöcke neu gezeichnet. */
final class ConduitView {
    private ConduitView() {
    }

    /** Siehe {@link Facades#mask}; wird auch von den Zeichen-Threads gelesen. */
    static volatile int mask;

    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        int now = Facades.mask(mc.player), old = mask;
        if (now == old) return;
        mask = now;
        boolean lines = lines(now) != lines(old);
        Facades.LOADED.removeIf(be -> be.isRemoved() || be.getLevel() != mc.level);
        for (ConduitBlockEntity be : Facades.LOADED) {
            if (lines || be.facade() != null) mc.level.sendBlockUpdated(be.getBlockPos(), be.getBlockState(), be.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** Sichtbare Leitungen ohne Fassade; ohne Schraubenschlüssel sind das alle. */
    private static int lines(int mask) {
        return mask == 0 ? ConduitTypes.MASK : mask;
    }

    /** Färbt Gras- und Laubfassaden wie das Original. */
    static BlockTintSource tint(int layer) {
        return new BlockTintSource() {
            @Override
            public int color(BlockState state) {
                return -1;
            }

            @Override
            public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
                BlockState look = level.getModelData(pos).get(ConduitBlockEntity.FACADE);
                BlockTintSource s = look == null ? null : Minecraft.getInstance().getBlockColors().getTintSource(look, layer);
                return s == null ? -1 : s.colorInWorld(look, level, pos);
            }
        };
    }
}
