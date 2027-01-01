package de.marcel1853.crazypc.conduit;

import de.marcel1853.crazypc.core.init.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Leitungsbündel (wie die Conduits von Ender IO): bis zu 4 Leitungen in einem Block – Netzwerkkabel in 16 Farben
 * und Wasserleitungen. Rechtsklick mit einer Leitung fügt sie hinzu, Schleichen + Rechtsklick mit einer Leitung
 * nimmt sie wieder heraus. Rechtsklick auf einen Geräteanschluss (leere Hand oder Schraubenschlüssel) öffnet sein Fenster.
 */
public class ConduitBlock extends de.marcel1853.crazypc.port.PortEntityBlock {
    private static final VoxelShape EMPTY_SHAPE = Block.box(6, 6, 6, 10, 10, 10);

    public ConduitBlock(Properties properties) {
        super(properties);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ConduitBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> net.minecraft.world.level.block.entity.@Nullable BlockEntityTicker<T> getTicker(
            Level level, BlockState state, net.minecraft.world.level.block.entity.BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type,
                de.marcel1853.crazypc.core.init.ModBlockEntities.CONDUIT.get(), ConduitTicker::tick);
    }

    /** Arme und Anschlussplatten aus der Welt berechnen. */
    public static ConduitGeometry.@Nullable Arms arms(BlockGetter level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof ConduitBlockEntity be) || be.isEmpty()) return null;
        return ConduitGeometry.arms(be.types(), be.blocked(), be.slots(), new ConduitGeometry.Neighbours() {
            @Override
            public int conduitTypes(Direction d) {
                return level.getBlockEntity(pos.relative(d)) instanceof ConduitBlockEntity o ? o.types() : 0;
            }

            @Override
            public BlockState state(Direction d) {
                return level.getBlockState(pos.relative(d));
            }

            @Override
            public int handlerSides() {
                return be.handlerSides();
            }

            @Override
            public long adapters() {
                return be.adapters();
            }
        });
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        ConduitGeometry.Arms all = arms(level, pos);
        if (all == null) return EMPTY_SHAPE;
        int mask = Facades.mask(ctx);
        if (mask == 0 && facade(level, pos) != null) return Shapes.block();
        ConduitGeometry.Arms arms = Facades.only(all, mask);
        return arms == null ? Shapes.empty() : ConduitGeometry.shape(arms);   // ausgeblendete Leitungen trifft man auch nicht
    }

    /** Laufen kann man immer auf dem, was wirklich da ist – egal, was der Schraubenschlüssel zeigt. */
    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return getShape(state, level, pos, CollisionContext.empty());
    }

    private static @Nullable BlockState facade(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof ConduitBlockEntity be ? be.facade() : null;
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, LevelAccessor ticks, BlockPos pos, Direction dir,
                                     BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
        // Ein Gerät oder Bündel daneben kam hinzu oder fiel weg: Netze neu berechnen
        if (!level.isClientSide()) {
            WiredNetworks.invalidate();
            if (level.getBlockEntity(pos) instanceof ConduitBlockEntity be) be.refreshSides();
        }
        return state;
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
                                   de.marcel1853.crazypc.port.@Nullable Orientation orientation, boolean movedByPiston) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof ConduitBlockEntity be) {
            be.redstoneDirty = be.redstone.dirty = true;
            be.checkSignal();
        }
    }

    // Redstone-Leitung: gibt ihr Signal weich und stark ab, wie Computer auch
    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    protected boolean shouldRedstoneWireConnectTo(BlockState state, BlockGetter level, BlockPos pos, @Nullable Direction direction) {
        return direction != null && level.getBlockEntity(pos) instanceof ConduitBlockEntity be && be.has(ConduitTypes.REDSTONE);
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return RedstoneNetworks.output(level, pos, direction.getOpposite());
    }

    @Override
    protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return RedstoneNetworks.direct(level, pos, direction.getOpposite());
    }

    @Override
    protected InteractionResult portUseItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        // Leitungen in der Hand: das erledigt ConduitItem#useOn (Dazulegen bzw. mit Schleichen daneben setzen)
        if (stack.getItem() instanceof ConduitItem) return InteractionResult.PASS;
        return de.marcel1853.crazypc.port.PortBlock.TRY_WITH_EMPTY_HAND;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof ConduitBlockEntity be) || Facades.hides(level, pos, player)) return InteractionResult.PASS;
        ItemStack held = player.getMainHandItem();
        if (!held.isEmpty() && !held.is(ModItems.WRENCH.get())) return InteractionResult.PASS;   // Leitung in der Hand: dazulegen
        Vec3 local = hit.getLocation().subtract(pos.getX(), pos.getY(), pos.getZ());
        Direction face = ConduitGeometry.faceNear(local.x, local.y, local.z);
        if (face == null) face = hit.getDirection();
        boolean none = ConduitMenu.lines(be, face).length == 0;
        // Schraubenschlüssel auf die Redstone-Leitung: auch an Blöcke anschließen, die sie nicht von selbst erkennt
        if (!held.isEmpty() && (none || aimed(level, pos, player) == ConduitTypes.REDSTONE)) {
            if (attachRedstone(level, be, face, player)) return InteractionResult.SUCCESS;
            // Der Block liegt meist hinter der Leitung, seine Seite sieht man nicht
            if (none && attachRedstone(level, be, hit.getDirection().getOpposite(), player)) return InteractionResult.SUCCESS;
        }
        if (none) return InteractionResult.PASS;   // kein Gerät an dieser Seite
        if (player instanceof ServerPlayer sp) ConduitMenu.open(sp, be, face, aimed(level, pos, player));
        return InteractionResult.SUCCESS;
    }

    /** Schließt die Redstone-Leitung an Seite d von Hand an; false, wenn das dort nicht geht. */
    static boolean attachRedstone(Level level, ConduitBlockEntity be, Direction d, Player player) {
        if (!be.canAttachRedstone(d)) return false;
        if (!level.isClientSide()) be.attachRedstone(d);
        level.playSound(player, be.getBlockPos(), net.minecraft.sounds.SoundEvents.COPPER_PLACE, net.minecraft.sounds.SoundSource.BLOCKS, 0.8f, 1.1f);
        return true;
    }

    /** Mittlere Maustaste: die Leitung, auf die der Spieler zielt (das Bündel selbst hat kein Item). */
    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData, Player player) {
        if (Facades.hides(level, pos, player)) return Facades.stack(facade(level, pos));
        int type = aimed(level, pos, player);
        return type < 0 ? ItemStack.EMPTY : new ItemStack(ModItems.CONDUITS.get(type).get());
    }

    /** Leitung, auf die der Spieler zielt (bei Kasten oder Platte die nächstgelegene), oder −1 bei leerem Bündel. */
    public static int aimed(BlockGetter level, BlockPos pos, Player player) {
        ConduitGeometry.Arms arms = Facades.only(arms(level, pos), Facades.mask(player));
        if (arms == null) return -1;
        Vec3 eye = player.getEyePosition().subtract(pos.getX(), pos.getY(), pos.getZ());
        return ConduitGeometry.hitType(arms, eye, eye.add(player.getViewVector(1).scale(player.blockInteractionRange() + 2)));
    }

    /**
     * Eigener Name statt „block.crazypc.conduit“: Diesen Schlüssel gibt es in den Sprachdateien absichtlich nicht. Anzeigen
     * wie Jade nehmen dann den Namen der angezielten Leitung aus {@link #getCloneItemStack} statt „Leitungsbündel“.
     */
    @Override
    public MutableComponent getName() {
        return Component.translatable("block.crazypc.conduit_bundle");
    }

    /** Ohne Spieler (z. B. andere Mods): die erste Leitung im Bündel. */
    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        return level.getBlockEntity(pos) instanceof ConduitBlockEntity be && !be.isEmpty()
                ? new ItemStack(ModItems.CONDUITS.get(ConduitTypes.ordered(be.types())[0]).get()) : ItemStack.EMPTY;
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (player.hasInfiniteMaterials() && level.getBlockEntity(pos) instanceof ConduitBlockEntity be && be.count() <= 1 && !Facades.hides(level, pos, player)) be.noDrops = true;
        return super.playerWillDestroy(level, pos, state, player);
    }

    /** Abbauen nimmt erst die Fassade ab, dann nur die angezielte Leitung heraus; erst mit der letzten verschwindet der Block. */
    @Override
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, ItemStack tool, boolean willHarvest, FluidState fluid) {
        if (Facades.hides(level, pos, player)) {   // zuerst nur die Fassade
            if (!level.isClientSide() && level.getBlockEntity(pos) instanceof ConduitBlockEntity be) {
                if (!player.hasInfiniteMaterials()) Block.popResource(level, pos, Facades.stack(be.facade()));
                be.setFacade(null);
            }
            return false;
        }
        if (!(level.getBlockEntity(pos) instanceof ConduitBlockEntity be) || be.count() <= 1) {
            return super.onDestroyedByPlayer(state, level, pos, player, tool, willHarvest, fluid);
        }
        if (!level.isClientSide()) {   // der Client bekommt den neuen Inhalt vom Server
            int type = aimed(level, pos, player);
            if (type < 0) return false;
            be.remove(type);
            if (!player.hasInfiniteMaterials()) Block.popResource(level, pos, new ItemStack(ModItems.CONDUITS.get(type).get()));
        }
        return false;
    }

    /**
     * Stromkabel: ab und zu ein kleiner Funke an einer Stelle, wo das Kabel weiterführt (nur Optik, nur Client).
     * Nur an Kabeln, die mit etwas verbunden sind – lose Enden bleiben ruhig.
     */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, net.minecraft.util.RandomSource random) {
        if (random.nextInt(45) != 0 || !(level.getBlockEntity(pos) instanceof ConduitBlockEntity be) || !be.has(ConduitTypes.POWER) || be.facade() != null) return;
        ConduitGeometry.Arms arms = arms(level, pos);
        if (arms == null) return;
        for (int i = 0; i < arms.types().length; i++) {
            if (arms.types()[i] != ConduitTypes.POWER || arms.slots()[i] < 0 || arms.masks()[i] == 0) continue;
            float[] p = ConduitGeometry.point(arms.slots()[i]);
            Direction[] dirs = Direction.values();
            Direction d = dirs[random.nextInt(dirs.length)];
            if ((arms.masks()[i] & (1 << d.ordinal())) == 0) d = null;
            double t = d == null ? 0 : 0.15 + random.nextDouble() * 0.3;    // irgendwo auf dem Arm oder am Knoten
            double x = (p[0] / 16) + (d == null ? 0 : d.getStepX() * t), y = (p[1] / 16) + (d == null ? 0 : d.getStepY() * t),
                    z = (p[2] / 16) + (d == null ? 0 : d.getStepZ() * t);
            level.addParticle(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK, pos.getX() + x, pos.getY() + y, pos.getZ() + z,
                    (random.nextDouble() - 0.5) * 0.05, 0.02, (random.nextDouble() - 0.5) * 0.05);
        }
    }
}
