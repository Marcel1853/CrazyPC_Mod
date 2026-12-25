package de.marcel1853.crazypc.port;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** Aufräumen, bevor ein Block verschwindet (z. B. Inhalt fallen lassen). */
public interface SideEffects {
    void preRemoveSideEffects(BlockPos pos, BlockState state);
}
