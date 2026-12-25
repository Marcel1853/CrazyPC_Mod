package de.marcel1853.crazypc.port;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import org.jspecify.annotations.Nullable;

/** Schiene mit den Methoden neuerer Minecraft-Versionen (für gerade Schienen). */
public abstract class PortRailBlock extends BaseRailBlock {
    protected PortRailBlock(boolean straight, Properties p) {
        super(straight, p);
    }

    @Override
    protected MapCodec<? extends BaseRailBlock> codec() {
        return MapCodec.unit(this);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        if (!state.is(now.getBlock()) && level.getBlockEntity(pos) instanceof SideEffects s) s.preRemoveSideEffects(pos, state);
        super.onRemove(state, level, pos, now, moved);
        if (!state.is(now.getBlock()) && state.hasBlockEntity()) level.removeBlockEntity(pos);
    }

    @Override
    protected final void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        entityInside(state, level, pos, entity, null, false);
    }

    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, @Nullable InsideBlockEffectApplier effects, boolean precise) {
    }

    protected static RailShape rotate(RailShape s, Rotation r) {
        if (r == Rotation.NONE) return s;
        if (r == Rotation.CLOCKWISE_180) return switch (s) {
            case ASCENDING_EAST -> RailShape.ASCENDING_WEST;
            case ASCENDING_WEST -> RailShape.ASCENDING_EAST;
            case ASCENDING_NORTH -> RailShape.ASCENDING_SOUTH;
            case ASCENDING_SOUTH -> RailShape.ASCENDING_NORTH;
            default -> s;
        };
        boolean cw = r == Rotation.CLOCKWISE_90;
        return switch (s) {
            case NORTH_SOUTH -> RailShape.EAST_WEST;
            case EAST_WEST -> RailShape.NORTH_SOUTH;
            case ASCENDING_EAST -> cw ? RailShape.ASCENDING_SOUTH : RailShape.ASCENDING_NORTH;
            case ASCENDING_WEST -> cw ? RailShape.ASCENDING_NORTH : RailShape.ASCENDING_SOUTH;
            case ASCENDING_NORTH -> cw ? RailShape.ASCENDING_EAST : RailShape.ASCENDING_WEST;
            case ASCENDING_SOUTH -> cw ? RailShape.ASCENDING_WEST : RailShape.ASCENDING_EAST;
            default -> s;
        };
    }

    protected static RailShape mirror(RailShape s, Mirror m) {
        boolean x = m == Mirror.FRONT_BACK, z = m == Mirror.LEFT_RIGHT;
        return switch (s) {
            case ASCENDING_EAST -> x ? RailShape.ASCENDING_WEST : s;
            case ASCENDING_WEST -> x ? RailShape.ASCENDING_EAST : s;
            case ASCENDING_NORTH -> z ? RailShape.ASCENDING_SOUTH : s;
            case ASCENDING_SOUTH -> z ? RailShape.ASCENDING_NORTH : s;
            default -> s;
        };
    }
}
