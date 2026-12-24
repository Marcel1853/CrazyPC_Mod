package de.marcel1853.crazypc.block;

import de.marcel1853.crazypc.conduit.WiredNetworks;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.menu.ServerConsoleMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** Server-Konsole (KVM-Rack, Stufe 1) und Holo-Steuertisch (Stufe 2): am Netzwerkkabel; Rechtsklick öffnet die Serverübersicht. Braucht Strom. */
public class ServerConsoleBlock extends FacingEntityBlock implements de.marcel1853.crazypc.conduit.ConduitTarget {
    /** Holo-Steuertisch: alle Server statt höchstens {@link ServerList#BASIC_LIMIT}, Sammelbefehle. */
    public final boolean advanced;

    public ServerConsoleBlock(Properties properties, boolean advanced) {
        super(properties);
        this.advanced = advanced;
    }

    @Override
    public boolean connectsPower(BlockState state) {
        return true;
    }

    /** Auch ohne Strom: Die Konsole reicht Kabel durch und verbindet Blöcke direkt daneben. */
    @Override
    public boolean passesNetwork(BlockState state) {
        return true;
    }

    /** Neben der Konsole hat sich etwas geändert: Netze neu berechnen. */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction dir,
                                     BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
        if (!level.isClientSide()) WiredNetworks.invalidate();
        return super.updateShape(state, level, ticks, pos, dir, neighbourPos, neighbourState, random);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModBlockEntities.SERVER_CONSOLE.get(), ServerConsoleBlockEntity::serverTick);
    }

    /** Die Hologramme sind anklickbar, aber nicht fest. */
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        VoxelShape shape = BlockShapes.of(state);
        return advanced ? Shapes.or(shape, BlockShapes.get("holo_screens", state.getValue(FACING))) : shape;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return BlockShapes.of(state);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ServerConsoleBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && player instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof ServerConsoleBlockEntity) {
            sp.openMenu(new SimpleMenuProvider((id, inv, p) -> new ServerConsoleMenu(id, pos, advanced, sp), getName()), buf -> {
                buf.writeBlockPos(pos);
                buf.writeBoolean(advanced);
            });
        }
        return InteractionResult.SUCCESS;
    }
}
