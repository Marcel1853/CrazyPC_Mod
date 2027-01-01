package de.marcel1853.crazypc.smelter;

import de.marcel1853.crazypc.block.FacingEntityBlock;
import de.marcel1853.crazypc.conduit.ConduitTarget;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** Ofenwand, Ofenkern und Ofen-Anschluss. Steht der Ofen ({@link SmelterShape}), zeigt jeder Block seinen Teil des großen Modells. */
public class SmelterBlock extends FacingEntityBlock implements ConduitTarget {
    public enum Part {WALL, CORE, PORT}

    /** Stelle im fertigen Ofen, 0 = einzelner Block. */
    public static final IntegerProperty CELL = IntegerProperty.create("cell", 0, SmelterShape.CELLS);
    public static final BooleanProperty ON = BooleanProperty.create("on");
    public final SmelterTier tier;
    public final Part part;

    public SmelterBlock(Properties properties, SmelterTier tier, Part part) {
        super(properties);
        this.tier = tier;
        this.part = part;
        registerDefaultState(defaultBlockState().setValue(CELL, 0).setValue(ON, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(CELL, ON);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return Shapes.block();
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return switch (part) {
            case WALL -> null;
            case CORE -> new SmelterBlockEntity(pos, state);
            case PORT -> new SmelterPort(pos, state);
        };
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() || part != Part.CORE ? null : createTickerHelper(type, ModBlockEntities.SMELTER.get(), SmelterBlockEntity::serverTick);
    }

    @Override
    public boolean connectsNetwork(BlockState state) {
        return part == Part.PORT;
    }

    @Override
    public boolean connectsPower(BlockState state) {
        return part == Part.PORT && !tier.burns();
    }

    @Override
    public boolean connectsRedstone(BlockState state) {
        return part == Part.PORT;
    }

    /** Fehlt innen ein Nachbar, zerfällt der Ofen; das läuft von Block zu Block durch den ganzen Würfel. */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction dir,
                                     BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
        int cell = state.getValue(CELL);
        if (cell == 0) return state;
        int next = SmelterShape.next(cell, state.getValue(FACING), dir);
        boolean fits = next == 0 || neighbourState.getBlock() instanceof SmelterBlock b && b.tier == tier
                && neighbourState.getValue(CELL) == next && neighbourState.getValue(FACING) == state.getValue(FACING);
        return fits ? state : state.setValue(CELL, 0).setValue(ON, false);
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        int cell = state.getValue(CELL);
        BlockState s = super.mirror(state, mirror);
        return cell == 0 || mirror == Mirror.NONE ? s : s.setValue(CELL, (cell - 1 ^ 1) + 1);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean moved) {
        if (part == Part.WALL || level.isClientSide()) return;
        SmelterBlockEntity be = SmelterShape.core(level, pos, state);
        if (be != null) be.readSignal();
    }

    @Override
    protected boolean shouldRedstoneWireConnectTo(BlockState state, BlockGetter level, BlockPos pos, @Nullable Direction direction) {
        return part != Part.WALL && direction != null;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(CELL) == 0 && part == Part.WALL) return InteractionResult.PASS;
        if (player instanceof ServerPlayer sp) {
            SmelterBlockEntity be = SmelterShape.core(level, pos, state);
            if (be != null) be.openMenu(sp);
            else sp.sendOverlayMessage(part == Part.CORE ? missing(level, pos, state) : Component.translatable("message.crazypc.smelter_core"));
        }
        return InteractionResult.SUCCESS;
    }

    /** Was fehlt noch bis zum fertigen Ofen? */
    private Component missing(Level level, BlockPos pos, BlockState state) {
        SmelterShape.Plan p = SmelterShape.find(level, pos, state);
        if (p.found() < SmelterShape.CELLS) return Component.translatable("message.crazypc.smelter_missing", p.found(), SmelterShape.CELLS);
        return Component.translatable(p.ports() > 1 ? "message.crazypc.smelter_ports" : "message.crazypc.smelter_port");
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return part != Part.WALL;
    }

    /** Komparator am Kern oder Anschluss: wie voll sind die Reihen? */
    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
        SmelterBlockEntity be = SmelterShape.core(level, pos, state);
        return be == null ? 0 : be.comparator();
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(ON)) return;
        int cell = state.getValue(CELL);
        double x = pos.getX() + random.nextDouble(), y = pos.getY() + 1.02, z = pos.getZ() + random.nextDouble();
        if (SmelterShape.bit(cell, Direction.Axis.Y) == 1 && random.nextInt(4) == 0) level.addParticle(ParticleTypes.SMOKE, x, y, z, 0, 0.02, 0);
        if (part != Part.CORE) return;
        if (random.nextInt(10) == 0) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, tier.burns() ? SoundEvents.FURNACE_FIRE_CRACKLE : SoundEvents.BLASTFURNACE_FIRE_CRACKLE,
                    SoundSource.BLOCKS, 0.8f, 1, false);
        }
        if (!tier.burns()) return;
        Direction f = state.getValue(FACING), side = f.getClockWise();
        double across = (random.nextDouble() - 0.5) * 0.5;   // Flammen im Feuerloch
        level.addParticle(random.nextBoolean() ? ParticleTypes.FLAME : ParticleTypes.SMOKE, pos.getX() + 0.5 + f.getStepX() * 0.35 + side.getStepX() * across,
                pos.getY() + 0.25 + random.nextDouble() * 0.2, pos.getZ() + 0.5 + f.getStepZ() * 0.35 + side.getStepZ() * across, 0, 0, 0);
    }
}
