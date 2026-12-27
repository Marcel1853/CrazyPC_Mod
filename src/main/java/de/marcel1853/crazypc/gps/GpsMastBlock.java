package de.marcel1853.crazypc.gps;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Gitterteil des GPS-Masts, stehend oder als Querstrebe; stehende Teile kann man hochklettern. */
public class GpsMastBlock extends de.marcel1853.crazypc.port.PortPillarBlock {
    private static final VoxelShape X = Block.box(0, 2, 2, 16, 14, 14), Y = Block.box(2, 0, 2, 14, 16, 14), Z = Block.box(2, 2, 0, 14, 14, 16);
    /** Beim Klettern steht der Spieler im Gitter, fest ist nur der Kern. */
    private static final VoxelShape CORE = Block.box(6, 0, 6, 10, 16, 10);

    public GpsMastBlock(Properties p) {
        super(p);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return switch (state.getValue(AXIS)) {
            case X -> X;
            case Y -> Y;
            case Z -> Z;
        };
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(AXIS) == Direction.Axis.Y ? CORE : getShape(state, level, pos, ctx);
    }

    @Override
    public boolean isLadder(BlockState state, LevelReader level, BlockPos pos, LivingEntity entity) {
        return state.getValue(AXIS) == Direction.Axis.Y;
    }
}
