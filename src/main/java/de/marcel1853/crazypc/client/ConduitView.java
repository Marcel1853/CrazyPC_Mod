package de.marcel1853.crazypc.client;

import de.marcel1853.crazypc.conduit.ConduitBlockEntity;
import de.marcel1853.crazypc.conduit.ConduitTypes;
import de.marcel1853.crazypc.conduit.Facades;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockColor;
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
    static final BlockColor TINT = (state, level, pos, layer) -> {
        BlockState look = level == null || pos == null ? null : level.getModelData(pos).get(ConduitBlockEntity.FACADE);
        return look == null ? -1 : Minecraft.getInstance().getBlockColors().getColor(look, level, pos, layer);
    };
}
