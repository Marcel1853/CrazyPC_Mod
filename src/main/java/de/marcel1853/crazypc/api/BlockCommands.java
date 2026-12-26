package de.marcel1853.crazypc.api;

import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Zusätzliche Lua-Befehle für Blöcke, die einem nicht gehören, angemeldet mit {@link CrazyPcApi#registerBlockCommands}.
 * Sie kommen zu denen dazu, die CrazyPC schon kennt (Inventar, Tank, Strom …).
 */
public interface BlockCommands {
    /** Gilt für diesen Block? Wird oft gefragt, sollte also schnell sein. */
    boolean matches(BlockState state, @Nullable BlockEntity entity);

    void methods(BlockAccess block, LuaMethods methods);
}
