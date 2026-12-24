package de.marcel1853.crazypc.conduit;

import de.marcel1853.crazypc.core.init.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Leitungsbündel (wie die Conduits von Ender IO): bis zu 9 Leitungen in einem Block – Netzwerkkabel in 16 Farben
 * und Wasserleitungen. Rechtsklick mit einer Leitung fügt sie hinzu, Schleichen + Rechtsklick mit einer Leitung
 * nimmt sie wieder heraus, Rechtsklick mit leerer Hand klemmt ein Gerät an dieser Seite ab oder wieder an.
 */
public class ConduitBlock extends BaseEntityBlock {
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
                de.marcel1853.crazypc.core.init.ModBlockEntities.CONDUIT.get(), ConduitBlockEntity::serverTick);
    }

    /** Arme und Anschlussplatten aus der Welt berechnen. */
    public static ConduitGeometry.@Nullable Arms arms(BlockGetter level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof ConduitBlockEntity be) || be.isEmpty()) return null;
        return ConduitGeometry.arms(be.types(), be.disabled(), be.slots(), new ConduitGeometry.Neighbours() {
            @Override
            public int conduitTypes(Direction d) {
                return level.getBlockEntity(pos.relative(d)) instanceof ConduitBlockEntity o ? o.types() : 0;
            }

            @Override
            public BlockState state(Direction d) {
                return level.getBlockState(pos.relative(d));
            }
        });
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        ConduitGeometry.Arms arms = arms(level, pos);
        return arms == null ? EMPTY_SHAPE : ConduitGeometry.shape(arms);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction dir,
                                     BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
        // Ein Gerät oder Bündel daneben kam hinzu oder fiel weg: Netze neu berechnen
        if (!level.isClientSide()) WiredNetworks.invalidate();
        return state;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                          InteractionHand hand, BlockHitResult hit) {
        // Leitungen in der Hand: das erledigt ConduitItem#useOn (Hinzufügen bzw. mit Schleichen Herausnehmen)
        if (stack.getItem() instanceof ConduitItem) return InteractionResult.PASS;
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof ConduitBlockEntity be)) return InteractionResult.PASS;
        Vec3 local = hit.getLocation().subtract(pos.getX(), pos.getY(), pos.getZ());
        Direction face = ConduitGeometry.faceNear(local.x, local.y, local.z);
        if (face == null) face = hit.getDirection();
        BlockState other = level.getBlockState(pos.relative(face));
        if (!(other.getBlock() instanceof ConduitTarget)) return InteractionResult.PASS;
        if (!level.isClientSide()) {
            boolean on = be.toggleFace(face);
            level.playSound(null, pos, SoundEvents.COPPER_BULB_TURN_ON, SoundSource.BLOCKS, 0.6f, on ? 1.2f : 0.8f);
            if (player instanceof ServerPlayer sp) {
                sp.sendOverlayMessage(Component.translatable(on ? "message.crazypc.conduit_connected" : "message.crazypc.conduit_disconnected",
                        other.getBlock().getName()));
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** Mittlere Maustaste: die Leitung, auf die der Spieler zielt (das Bündel selbst hat kein Item). */
    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData, Player player) {
        ConduitGeometry.Arms arms = arms(level, pos);
        if (arms == null) return ItemStack.EMPTY;
        Vec3 eye = player.getEyePosition().subtract(pos.getX(), pos.getY(), pos.getZ());
        int type = ConduitGeometry.hitType(arms, eye, eye.add(player.getViewVector(1).scale(player.blockInteractionRange() + 2)));
        return new ItemStack(ModItems.CONDUITS.get(type < 0 ? arms.types()[0] : type).get());
    }

    /** Ohne Spieler (z. B. andere Mods): die erste Leitung im Bündel. */
    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        return level.getBlockEntity(pos) instanceof ConduitBlockEntity be && !be.isEmpty()
                ? new ItemStack(ModItems.CONDUITS.get(ConduitTypes.ordered(be.types())[0]).get()) : ItemStack.EMPTY;
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (player.isCreative() && level.getBlockEntity(pos) instanceof ConduitBlockEntity be) be.noDrops = true;
        return super.playerWillDestroy(level, pos, state, player);
    }

    /**
     * Stromkabel: ab und zu ein kleiner Funke an einer Stelle, wo das Kabel weiterführt (nur Optik, nur Client).
     * Nur an Kabeln, die mit etwas verbunden sind – lose Enden bleiben ruhig.
     */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, net.minecraft.util.RandomSource random) {
        if (random.nextInt(45) != 0 || !(level.getBlockEntity(pos) instanceof ConduitBlockEntity be) || !be.has(ConduitTypes.POWER)) return;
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
