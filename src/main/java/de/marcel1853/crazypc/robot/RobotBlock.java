package de.marcel1853.crazypc.robot;

import de.marcel1853.crazypc.block.ComputerBlock;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/** Fahrender Computer mit Gesicht. Gezeichnet wird er ganz vom RobotRenderer, weil er sich zwischen den Blöcken bewegt. */
public class RobotBlock extends ComputerBlock {
    public RobotBlock(Properties properties) {
        super(properties, Kind.ROBOT);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RobotBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, ModBlockEntities.ROBOT.get(), level.isClientSide() ? (l, p, s, be) -> be.look.tick() : RobotBlockEntity::robotTick);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && player instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof RobotBlockEntity be) {
            be.openWindow(sp);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean connectsWater(BlockState state) {
        return false;
    }
}
