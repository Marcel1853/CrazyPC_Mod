package de.marcel1853.crazypc.block;

import de.marcel1853.crazypc.conduit.ConduitTarget;
import de.marcel1853.crazypc.keyboard.KeyboardLink;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Tastatur: Rechtsklick startet den Tippmodus für einen Computer in der Nähe (direkt angrenzend,
 * über einen angrenzenden Monitor, bis 2 Blöcke weit oder über Netzwerkkabel). Die Tasten gehen an den Computer,
 * das Bild sieht man live auf dem Monitor in der Welt. Schleichen + Rechtsklick öffnet das normale Fenster.
 */
public class KeyboardBlock extends de.marcel1853.crazypc.port.PortBlock implements ConduitTarget {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

    public KeyboardBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return BlockShapes.of(state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide() || !(player instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;
        ComputerUnit computer = findComputer(level, pos);
        if (computer != null && player.isShiftKeyDown()) computer.openTerminal(sp);
        else if (computer != null) KeyboardLink.start(sp, computer, pos);
        else sp.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.crazypc.no_computer"), true);
        return InteractionResult.SUCCESS;
    }

    public static ComputerUnit findComputer(Level level, BlockPos pos) {
        for (Direction d : Direction.values()) {
            if (level.getBlockEntity(pos.relative(d)) instanceof ComputerBlockEntity c) return c.unit();
        }
        for (Direction d : Direction.values()) {
            if (level.getBlockEntity(pos.relative(d)) instanceof MonitorBlockEntity m) {
                // auch Server-Einschübe, die den Monitor über ein Netzwerkkabel ansteuern
                for (var c : m.getAttachedComputers()) if (c.host instanceof ComputerUnit u) return u;
            }
        }
        // zwei Blöcke weit (Tastatur vor dem Monitor auf dem Tisch)
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-2, -1, -2), pos.offset(2, 1, 2))) {
            if (level.getBlockEntity(p) instanceof ComputerBlockEntity c) return c.unit();
        }
        return KeyboardLink.wired(level, pos);
    }
}
