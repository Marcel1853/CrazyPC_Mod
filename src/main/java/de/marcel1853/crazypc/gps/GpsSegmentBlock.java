package de.marcel1853.crazypc.gps;

import de.marcel1853.crazypc.block.BlockShapes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Teil der Schüssel. Ist die Station fertig, wird es unsichtbar und der Drehkopf zeichnet die ganze Schüssel. */
public class GpsSegmentBlock extends de.marcel1853.crazypc.port.PortBlock {
    public static final BooleanProperty FORMED = BooleanProperty.create("formed");

    public GpsSegmentBlock(Properties p) {
        super(p);
        registerDefaultState(defaultBlockState().setValue(FORMED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FORMED);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return BlockShapes.of(state);
    }
}
