package de.marcel1853.crazypc.holo;

import de.marcel1853.crazypc.station.StationBlock;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** Hologramm-Beamer: steht am Boden, hängt an der Decke oder an der Wand. An der Wand zeigt FACING von ihr weg. */
public class HoloProjectorBlock extends StationBlock {
    public static final EnumProperty<AttachFace> MOUNT = BlockStateProperties.ATTACH_FACE;

    public HoloProjectorBlock(Properties properties) {
        super(properties, HologramBlockEntity::new, false);
        registerDefaultState(defaultBlockState().setValue(MOUNT, AttachFace.FLOOR));
    }

    /** Auch für den Hologramm-Tisch, der immer steht. */
    public static AttachFace mount(BlockState state) {
        return state.hasProperty(MOUNT) ? state.getValue(MOUNT) : AttachFace.FLOOR;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(MOUNT);
    }

    /** Wie bei einem Knopf entscheidet die angeklickte Fläche. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockState state = super.getStateForPlacement(ctx);
        Direction side = ctx.getClickedFace();
        if (side.getAxis().isHorizontal()) return state.setValue(MOUNT, AttachFace.WALL).setValue(FACING, side);
        return state.setValue(MOUNT, side == Direction.DOWN ? AttachFace.CEILING : AttachFace.FLOOR);
    }
}
