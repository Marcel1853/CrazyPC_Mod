package de.marcel1853.crazypc.block;

import de.marcel1853.crazypc.conduit.ConduitTarget;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;

/**
 * Radiator: gibt die Wärme des Wasserkreislaufs an die Luft ab. In kalten Biomen und mit Eis daneben
 * schafft er mehr, in Wüste und Nether weniger. Rechtsklick öffnet das Fenster des Kreislaufs.
 * Bis zu {@link #MAX_LENGTH} Radiatoren in einer waagerechten Reihe verschmelzen zu einem langen (nur längs, nie breit
 * oder hoch); das Wasser fließt durch alle hindurch.
 */
public class RadiatorBlock extends de.marcel1853.crazypc.port.PortBlock implements ConduitTarget {
    public static final int MAX_LENGTH = 3;
    /** Längsrichtung. */
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    /** Geht der Radiator im Nachbarblock weiter: nach Westen/Norden (PREV) oder Osten/Süden (NEXT)? */
    public static final BooleanProperty PREV = BooleanProperty.create("prev"), NEXT = BooleanProperty.create("next");

    public RadiatorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X).setValue(PREV, false).setValue(NEXT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS, PREV, NEXT);
    }

    // ------------------------------------------------------------------ Lange Radiatoren

    private static BooleanProperty side(Direction d) {
        return d.getAxisDirection() == Direction.AxisDirection.POSITIVE ? NEXT : PREV;
    }

    /** Geht der Radiator state in Richtung d weiter? */
    private static boolean joined(BlockState state, Direction d) {
        return state.getBlock() instanceof RadiatorBlock && state.getValue(AXIS) == d.getAxis() && state.getValue(side(d));
    }

    private static boolean single(BlockState state) {
        return !state.getValue(PREV) && !state.getValue(NEXT);
    }

    /** Alle Blöcke des Radiators an pos, von Westen/Norden an. */
    public static List<BlockPos> members(BlockGetter level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        if (!(s.getBlock() instanceof RadiatorBlock)) return List.of(pos);
        Direction next = Direction.get(Direction.AxisDirection.POSITIVE, s.getValue(AXIS)), prev = next.getOpposite();
        BlockPos p = pos;
        for (int i = 1; i < MAX_LENGTH && joined(level.getBlockState(p), prev) && joined(level.getBlockState(p.relative(prev)), next); i++) p = p.relative(prev);
        List<BlockPos> out = new ArrayList<>();
        out.add(p);
        while (out.size() < MAX_LENGTH && joined(level.getBlockState(p), next) && joined(level.getBlockState(p.relative(next)), prev)) {
            p = p.relative(next);
            out.add(p);
        }
        return out;
    }

    /** Länge des Radiators, der in Richtung d neben pos liegt und sich dort verlängern lässt; 0 = keiner. */
    private static int lengthAt(BlockGetter level, BlockPos pos, Direction d) {
        BlockState s = level.getBlockState(pos.relative(d));
        if (!(s.getBlock() instanceof RadiatorBlock) || !single(s) && s.getValue(AXIS) != d.getAxis()) return 0;
        return members(level, pos.relative(d)).size();
    }

    /** Verlängert den angeklickten Radiator, sonst einen daneben; beim Schleichen bleibt er einzeln. Die Lamellen zeigen zum Spieler. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockState single = defaultBlockState().setValue(AXIS, ctx.getHorizontalDirection().getClockWise().getAxis());
        if (ctx.isSecondaryUseActive()) return single;
        List<Direction> order = new ArrayList<>(List.of(ctx.getClickedFace().getOpposite()));
        for (Direction d : Direction.Plane.HORIZONTAL) if (d.getAxis() == single.getValue(AXIS)) order.add(d);
        for (Direction d : Direction.Plane.HORIZONTAL) order.add(d);
        return join(single, ctx.getLevel(), ctx.getClickedPos(), order);
    }

    /** Verbindet einen neuen Radiator an pos mit dem ersten passenden Nachbarn und, wenn es noch passt, mit dem gegenüber. */
    public static BlockState join(BlockState single, BlockGetter level, BlockPos pos, List<Direction> order) {
        for (Direction d : order) {
            int here = d.getAxis().isHorizontal() ? lengthAt(level, pos, d) : 0;
            if (here == 0 || here >= MAX_LENGTH) continue;
            int there = lengthAt(level, pos, d.getOpposite());
            return single.setValue(AXIS, d.getAxis()).setValue(side(d), true)
                    .setValue(side(d.getOpposite()), there > 0 && here + 1 + there <= MAX_LENGTH);
        }
        return single;
    }

    /** Der Nachbar hat sich verbunden oder ist weg. */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, LevelAccessor ticks, BlockPos pos, Direction d, BlockPos neighborPos,
                                     BlockState neighbor, RandomSource random) {
        if (!d.getAxis().isHorizontal()) return state;
        if (joined(neighbor, d.getOpposite()) && (single(state) || state.getValue(AXIS) == d.getAxis())) return state.setValue(AXIS, d.getAxis()).setValue(side(d), true);
        return state.getValue(AXIS) == d.getAxis() ? state.setValue(side(d), false) : state;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        Direction next = rotation.rotate(Direction.get(Direction.AxisDirection.POSITIVE, state.getValue(AXIS)));
        return defaultBlockState().setValue(AXIS, next.getAxis()).setValue(side(next), state.getValue(NEXT)).setValue(side(next.getOpposite()), state.getValue(PREV));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        Direction next = Direction.get(Direction.AxisDirection.POSITIVE, state.getValue(AXIS));
        return mirror.mirror(next) == next ? state : state.setValue(PREV, state.getValue(NEXT)).setValue(NEXT, state.getValue(PREV));
    }

    /** Mit einem Radiator in der Hand: anbauen statt das Fenster öffnen. */
    @Override
    protected InteractionResult portUseItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return stack.is(asItem()) && hit.getDirection().getAxis().isHorizontal() ? InteractionResult.PASS : super.portUseItemOn(stack, state, level, pos, player, hand, hit);
    }

    // ------------------------------------------------------------------ Form, Anschluss, Fenster

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return BlockShapes.get("radiator", state.getValue(AXIS) == Direction.Axis.X ? Direction.NORTH : Direction.EAST);
    }

    @Override
    public boolean connectsNetwork(BlockState state) {
        return false;
    }

    @Override
    public boolean connectsWater(BlockState state) {
        return true;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            de.marcel1853.crazypc.menu.CoolingMenu.open(sp, pos);
        }
        return InteractionResult.SUCCESS;
    }
}
