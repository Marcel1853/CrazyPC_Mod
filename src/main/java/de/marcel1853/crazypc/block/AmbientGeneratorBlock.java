package de.marcel1853.crazypc.block;

import de.marcel1853.crazypc.conduit.ConduitTarget;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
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

/** Wärmegenerator und Leere-Generator (siehe {@link AmbientGeneratorBlockEntity}); Rechtsklick öffnet das Fenster. */
public class AmbientGeneratorBlock extends FacingEntityBlock implements ConduitTarget {
    public enum Kind { HEAT, VOID }

    public static final BooleanProperty ON = BooleanProperty.create("on");
    public final Kind kind;

    public AmbientGeneratorBlock(Properties properties, Kind kind) {
        super(properties);
        this.kind = kind;
        registerDefaultState(defaultBlockState().setValue(ON, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(ON);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AmbientGeneratorBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModBlockEntities.AMBIENT_GENERATOR.get(), AmbientGeneratorBlockEntity::serverTick);
    }

    @Override
    public boolean connectsPower(BlockState state) {
        return true;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof AmbientGeneratorBlockEntity be) be.openMenu(sp);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    /** Komparator: Füllstand des Strompuffers (0–15). */
    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
        if (!(level.getBlockEntity(pos) instanceof AmbientGeneratorBlockEntity be)) return 0;
        return 15 * be.energy.getAmountAsInt() / AmbientGeneratorBlockEntity.CAPACITY;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(ON)) return;
        double x = pos.getX() + 0.25 + random.nextDouble() * 0.5, z = pos.getZ() + 0.25 + random.nextDouble() * 0.5;
        if (kind == Kind.VOID) level.addParticle(ParticleTypes.PORTAL, x, pos.getY() - 0.3, z, 0, -0.6, 0);
        else if (random.nextInt(3) == 0) level.addParticle(ParticleTypes.SMALL_FLAME, x, pos.getY() + 1.02, z, 0, 0.01, 0);
    }
}
