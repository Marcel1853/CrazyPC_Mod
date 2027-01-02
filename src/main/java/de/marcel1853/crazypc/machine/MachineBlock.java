package de.marcel1853.crazypc.machine;

import de.marcel1853.crazypc.block.FacingEntityBlock;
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

/** Maschine zur Herstellung von Bauteilen (siehe {@link MachineBlockEntity}); Rechtsklick öffnet das Fenster. */
public class MachineBlock extends FacingEntityBlock implements ConduitTarget {
    public static final BooleanProperty ON = BooleanProperty.create("on");
    /** Lämpchen vorn: welche Upgrades stecken drin? */
    public static final BooleanProperty SPEED = BooleanProperty.create("speed"), FACTORY = BooleanProperty.create("factory"), ECO = BooleanProperty.create("eco");
    public final MachineKind kind;

    public MachineBlock(Properties properties, MachineKind kind) {
        super(properties);
        this.kind = kind;
        registerDefaultState(defaultBlockState().setValue(ON, false).setValue(SPEED, false).setValue(FACTORY, false).setValue(ECO, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(ON, SPEED, FACTORY, ECO);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return super.getStateForPlacement(ctx).setValue(ON, false);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MachineBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModBlockEntities.MACHINE.get(), MachineBlockEntity::serverTick);
    }

    @Override
    public boolean connectsPower(BlockState state) {
        return true;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof MachineBlockEntity be) be.openMenu(sp);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    /** Komparator: Füllstand der Plätze, wie bei Truhe und Ofen; Upgrades zählen nicht mit. */
    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
        return level.getBlockEntity(pos) instanceof MachineBlockEntity be ? be.signal() : 0;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(ON)) return;
        double x = pos.getX() + 0.5, y = pos.getY(), z = pos.getZ() + 0.5;
        if (kind == MachineKind.CRUSHER) {
            level.addParticle(ParticleTypes.WHITE_SMOKE, x + (random.nextDouble() - 0.5) * 0.4, y + 1.0, z + (random.nextDouble() - 0.5) * 0.4, 0, 0.01, 0);
        } else if (kind == MachineKind.ASSEMBLER && random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, x, y + 0.5, z, (random.nextDouble() - 0.5) * 0.2, 0.05, (random.nextDouble() - 0.5) * 0.2);
        }
        if (kind == MachineKind.EXTRACTOR && random.nextInt(4) == 0) {
            level.addParticle(ParticleTypes.FALLING_HONEY, x + (random.nextDouble() - 0.5) * 0.4, y + 0.72, z + (random.nextDouble() - 0.5) * 0.4, 0, 0, 0);
        }
        if (random.nextInt(12) == 0) {
            level.playLocalSound(x, y + 0.5, z, switch (kind) {
                case CRUSHER -> SoundEvents.GRINDSTONE_USE;
                case PRESS -> SoundEvents.PISTON_EXTEND;
                case ASSEMBLER -> SoundEvents.COPPER_PLACE;
                case EXTRACTOR -> SoundEvents.HONEY_BLOCK_SLIDE;
            }, SoundSource.BLOCKS, 0.25f, 0.7f + random.nextFloat() * 0.2f, false);
        }
    }
}
