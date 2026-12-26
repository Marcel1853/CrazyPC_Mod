package de.marcel1853.crazypc.api;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** Der Block hinter eigenen Befehlen, immer im aktuellen Zustand. Steht er nicht mehr da, fliegt eine {@link LuaApiException}. */
public interface BlockAccess {
    Level level();

    BlockPos pos();

    /** Seite des Blocks, an der der Computer oder Adapter sitzt. */
    Direction side();

    default BlockState state() {
        return level().getBlockState(pos());
    }

    default @Nullable BlockEntity entity() {
        return level().getBlockEntity(pos());
    }
}
