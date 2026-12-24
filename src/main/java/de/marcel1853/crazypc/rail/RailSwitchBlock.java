package de.marcel1853.crazypc.rail;

import de.marcel1853.crazypc.conduit.ConduitTarget;
import de.marcel1853.crazypc.security.PlayerRef;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Weiche: Von der Spitze aus geht es geradeaus oder auf den Abzweig. Wer von hinten kommt, fährt immer zur Spitze durch.
 * Solange eine Lore darauf ist, bleibt sie verriegelt und stellt sich erst danach um.
 */
public class RailSwitchBlock extends BaseRailBlock implements EntityBlock, ConduitTarget {
    /** Fahrtrichtung geradeaus, von der Spitze weg. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty LEFT = BooleanProperty.create("left");
    /** Auf den Abzweig gestellt? */
    public static final BooleanProperty BRANCH = BooleanProperty.create("branch");
    /** Minecraft schreibt hier beim Verbinden der Nachbarn hinein; das echte Gleis kommt aus den Werten oben. */
    private static final EnumProperty<RailShape> SHAPE = EnumProperty.create("shape", RailShape.class, RailShape.NORTH_SOUTH, RailShape.EAST_WEST);

    public RailSwitchBlock(Properties properties) {
        super(true, properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LEFT, false).setValue(BRANCH, false)
                .setValue(SHAPE, RailShape.NORTH_SOUTH).setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LEFT, BRANCH, SHAPE, WATERLOGGED);
    }

    @Override
    public Property<RailShape> getShapeProperty() {
        return SHAPE;
    }

    @Override
    public boolean canMakeSlopes(BlockState state, BlockGetter level, BlockPos pos) {
        return false;
    }

    static Direction branchSide(BlockState s) {
        Direction f = s.getValue(FACING);
        return s.getValue(LEFT) ? f.getCounterClockWise() : f.getClockWise();
    }

    private static RailShape straight(BlockState s) {
        return s.getValue(FACING).getAxis() == Direction.Axis.Z ? RailShape.NORTH_SOUTH : RailShape.EAST_WEST;
    }

    private static RailShape curve(BlockState s) {
        Direction a = s.getValue(FACING).getOpposite(), b = branchSide(s);
        Direction ns = a.getAxis() == Direction.Axis.Z ? a : b, ew = ns == a ? b : a;
        if (ns == Direction.NORTH) return ew == Direction.EAST ? RailShape.NORTH_EAST : RailShape.NORTH_WEST;
        return ew == Direction.EAST ? RailShape.SOUTH_EAST : RailShape.SOUTH_WEST;
    }

    /** Der Weg für jemanden, der von dieser Seite kommt. */
    static RailShape shapeFrom(BlockState s, Direction from) {
        if (from == branchSide(s)) return curve(s);
        return from == s.getValue(FACING) || !s.getValue(BRANCH) ? straight(s) : curve(s);
    }

    @Override
    public RailShape getRailDirection(BlockState s, BlockGetter level, BlockPos pos, @Nullable AbstractMinecart cart) {
        if (cart != null) {
            Vec3 at = cart.position().subtract(pos.getX() + 0.5, 0, pos.getZ() + 0.5), v = cart.getDeltaMovement();
            Direction f = s.getValue(FACING), b = branchSide(s);
            if (at.x * b.getStepX() + at.z * b.getStepZ() > 0.02) return curve(s);   // steht schon auf dem Bogen
            boolean toPoint = v.x * f.getStepX() + v.z * f.getStepZ() < -1.0e-4;
            if (toPoint || at.x * f.getStepX() + at.z * f.getStepZ() > 0.02) return straight(s);
        }
        return s.getValue(BRANCH) ? curve(s) : straight(s);
    }

    @Override
    protected BlockState updateDir(Level level, BlockPos pos, BlockState state, boolean first) {
        return state;   // Nachbarn verdrehen die Weiche nicht
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction f = ctx.getHorizontalDirection();
        Level l = ctx.getLevel();
        BlockPos p = ctx.getClickedPos();
        boolean left = !isRail(l, p.relative(f.getClockWise())) && isRail(l, p.relative(f.getCounterClockWise()));
        return super.getStateForPlacement(ctx).setValue(FACING, f).setValue(LEFT, left);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
        super.setPlacedBy(level, pos, state, by, stack);
        if (by instanceof ServerPlayer p && level.getBlockEntity(pos) instanceof RailSwitch be) be.setOwner(PlayerRef.of(p));
    }

    /** Rechtsklick stellt die Weiche, mit Schleichen wechselt der Abzweig die Seite. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(player instanceof ServerPlayer p) || !(level.getBlockEntity(pos) instanceof RailSwitch be)) return InteractionResult.SUCCESS;
        if (!Track.carts(level, pos).isEmpty()) {
            p.sendOverlayMessage(Component.translatable("message.crazypc.rail_switch_locked"));
        } else if (p.isSecondaryUseActive()) {
            level.setBlock(pos, state.cycle(LEFT), Block.UPDATE_ALL);
            RailSignal.trackChanged();
        } else {
            be.want(!state.getValue(BRANCH));
            p.sendOverlayMessage(Component.translatable("message.crazypc.rail_switch_" + (be.branch() ? "branch" : "straight")));
        }
        return InteractionResult.SUCCESS;
    }

    /** Redstone an = Abzweig, aus = geradeaus; zählt nur, wenn sich das Signal ändert. */
    @Override
    protected void updateState(BlockState state, Level level, BlockPos pos, Block block) {
        if (level.getBlockEntity(pos) instanceof RailSwitch be) be.redstone(level.hasNeighborSignal(pos));
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof RailSwitch be) be.apply();
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RailSwitch(pos, state);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return mirror == Mirror.NONE ? state : state.setValue(FACING, mirror.mirror(state.getValue(FACING))).cycle(LEFT);
    }
}
