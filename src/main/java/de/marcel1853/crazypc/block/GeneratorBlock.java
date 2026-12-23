package de.marcel1853.crazypc.block;

import de.marcel1853.crazypc.conduit.ConduitTarget;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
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

/** Kohlegenerator (siehe {@link GeneratorBlockEntity}); Rechtsklick öffnet das Fenster, im Betrieb raucht der Schornstein. */
public class GeneratorBlock extends FacingEntityBlock implements ConduitTarget {
    public static final BooleanProperty ON = BooleanProperty.create("on");

    public GeneratorBlock(Properties properties) {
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
        return new GeneratorBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModBlockEntities.GENERATOR.get(), GeneratorBlockEntity::serverTick);
    }

    @Override
    public boolean connectsPower(BlockState state) {
        return true;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof GeneratorBlockEntity be) be.openMenu(sp);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    /** Komparator: Füllstand des Strompuffers (0–15). */
    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
        if (!(level.getBlockEntity(pos) instanceof GeneratorBlockEntity be)) return 0;
        return (int) Math.floor(15.0 * be.energy.getAmountAsInt() / GeneratorBlockEntity.CAPACITY);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(ON)) return;
        // Schornstein im Modell (Blick nach Norden) bei x 11,5 / z 10,5 – mit der Blickrichtung drehen
        double dx = 11.5 / 16 - 0.5, dz = 10.5 / 16 - 0.5;
        double[] r = switch (state.getValue(FACING)) {
            case EAST -> new double[]{-dz, dx};
            case SOUTH -> new double[]{-dx, -dz};
            case WEST -> new double[]{dz, -dx};
            default -> new double[]{dx, dz};
        };
        double x = pos.getX() + 0.5 + r[0], y = pos.getY() + 1.2, z = pos.getZ() + 0.5 + r[1];
        level.addParticle(ParticleTypes.SMOKE, x, y, z, 0, 0.04, 0);
        if (random.nextInt(4) == 0) level.addParticle(ParticleTypes.LARGE_SMOKE, x, y + 0.05, z, 0, 0.02, 0);
        if (random.nextInt(40) == 0) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.FURNACE_FIRE_CRACKLE,
                    SoundSource.BLOCKS, 0.8f, 0.9f, false);
        }
    }
}
