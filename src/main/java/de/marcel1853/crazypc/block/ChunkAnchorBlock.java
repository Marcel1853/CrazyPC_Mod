package de.marcel1853.crazypc.block;

import de.marcel1853.crazypc.conduit.ConduitTarget;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.menu.ChunkAnchorMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/** Chunk-Anker (siehe {@link ChunkAnchorBlockEntity}); Rechtsklick öffnet das Fenster. */
public class ChunkAnchorBlock extends FacingEntityBlock implements ConduitTarget {
    public static final BooleanProperty ON = BooleanProperty.create("on");

    public ChunkAnchorBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(ON, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(ON);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return super.getStateForPlacement(ctx).setValue(ON, false);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ChunkAnchorBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModBlockEntities.CHUNK_ANCHOR.get(), ChunkAnchorBlockEntity::serverTick);
    }

    @Override
    public boolean connectsPower(BlockState state) {
        return true;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof ChunkAnchorBlockEntity be) {
            ChunkAnchorMenu.open(sp, be);
        }
        return InteractionResult.SUCCESS;
    }
}
