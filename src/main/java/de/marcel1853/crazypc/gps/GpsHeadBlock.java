package de.marcel1853.crazypc.gps;

import de.marcel1853.crazypc.block.BlockShapes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Drehkopf auf dem Mast: trägt die Schüssel (formed) und dreht sie, solange die Station sendet (on). */
public class GpsHeadBlock extends de.marcel1853.crazypc.port.PortEntityBlock {
    public static final BooleanProperty FORMED = GpsSegmentBlock.FORMED, ON = BooleanProperty.create("on");

    public GpsHeadBlock(Properties p) {
        super(p);
        registerDefaultState(defaultBlockState().setValue(FORMED, false).setValue(ON, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FORMED, ON);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GpsHeadBlockEntity(pos, state);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return BlockShapes.of(state);
    }
}
