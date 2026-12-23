package de.marcel1853.crazypc.enet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Teil des Sendemasts: Gitterteil (rot und weiß im Wechsel, mit Leiter – man kann daran hochklettern) oder Spitze.
 * Der Mast besteht aus Sockel ({@link RadioBlock} mit {@link RadioKind#MAST}), 0–16 Gitterteilen und der Spitze.
 */
public class MastPartBlock extends Block {
    public static final BooleanProperty RED = BooleanProperty.create("red");
    private static final VoxelShape SEGMENT = Block.box(2.4, 0, 2.4, 13.6, 16, 13.6);
    /** Nur die Mittelstange ist fest, damit man im Gitter an der Leiter hochklettern kann. */
    private static final VoxelShape POLE = Block.box(6, 0, 6, 10, 16, 10);
    private static final VoxelShape TOP = Block.box(2, 0, 2, 14, 16, 14);

    public final boolean top;

    public MastPartBlock(Properties properties, boolean top) {
        super(properties);
        this.top = top;
        if (!top) registerDefaultState(stateDefinition.any().setValue(RED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        // Wird im Konstruktor von Block aufgerufen, bevor „top“ gesetzt ist: daher alle Teile mit RED
        builder.add(RED);
    }

    /** Gitterteile wechseln die Farbe: direkt über einem roten kommt ein weißes und umgekehrt. */
    private BlockState colored(BlockState state, BlockState below) {
        if (top) return state;
        boolean red = below.getBlock() instanceof MastPartBlock p && !p.top && !below.getValue(RED);
        return state.setValue(RED, red);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return colored(defaultBlockState(), ctx.getLevel().getBlockState(ctx.getClickedPos().below()));
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction dir,
                                     BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
        return dir == Direction.DOWN ? colored(state, neighbourState) : state;
    }

    /** Auch beim Setzen per Befehl oder Struktur die Farbe passend zum Teil darunter wählen. */
    @Override
    protected void onPlace(BlockState state, net.minecraft.world.level.Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        BlockState fixed = colored(state, level.getBlockState(pos.below()));
        if (!level.isClientSide() && fixed != state) level.setBlock(pos, fixed, Block.UPDATE_ALL);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return top ? TOP : SEGMENT;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return top ? TOP : POLE;
    }

    @Override
    public boolean isLadder(BlockState state, LevelReader level, BlockPos pos, LivingEntity entity) {
        return !top;
    }
}
