package de.marcel1853.crazypc.nature;

import de.marcel1853.crazypc.core.init.ModResources;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Stamm des Gummibaums. Gewachsene Stämme haben manchmal eine Harzstelle: Mit dem Zapfmesser holt man das Harz heraus,
 * danach läuft es langsam nach. Selbst gesetzte Stämme haben keine Harzstelle.
 */
public class RubberLogBlock extends de.marcel1853.crazypc.port.PortPillarBlock {
    public enum Resin implements StringRepresentable {
        NONE, EMPTY, FULL;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final EnumProperty<Resin> RESIN = EnumProperty.create("resin", Resin.class);
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Im Mittel alle 68 s ein Zufallstick, also läuft das Harz nach etwa 7 Minuten nach. */
    private static final int REFILL_CHANCE = 6;

    public RubberLogBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(RESIN, Resin.NONE).setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(RESIN, FACING);
    }

    @Override
    protected InteractionResult portUseItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(ModResources.RESIN_KNIFE.get()) || state.getValue(RESIN) != Resin.FULL) {
            return super.portUseItemOn(stack, state, level, pos, player, hand, hit);
        }
        if (level instanceof ServerLevel sl) {
            sl.setBlock(pos, state.setValue(RESIN, Resin.EMPTY), Block.UPDATE_ALL);
            popResourceFromFace(sl, pos, state.getValue(FACING), new ItemStack(ModResources.RUBBER_RESIN.get(), amount(sl, stack)));
            sl.playSound(null, pos, SoundEvents.HONEY_BLOCK_BREAK, SoundSource.BLOCKS, 1, 0.9f);
            stack.hurtAndBreak(1, player, net.minecraft.world.entity.LivingEntity.getSlotForHand(hand));
        }
        return InteractionResult.SUCCESS;
    }

    /** 1 bis 3 Harz, mit Glück je Stufe bis zu eins mehr. */
    private static int amount(ServerLevel level, ItemStack knife) {
        var fortune = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE);
        return 1 + level.getRandom().nextInt(3) + level.getRandom().nextInt(EnchantmentHelper.getItemEnchantmentLevel(fortune, knife) + 1);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(RESIN) == Resin.EMPTY;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(REFILL_CHANCE) == 0) refill(state, level, pos);
    }

    /** Harz nachlaufen lassen (auch für die Spieltests). */
    public static void refill(BlockState state, ServerLevel level, BlockPos pos) {
        if (state.getValue(RESIN) == Resin.EMPTY) level.setBlock(pos, state.setValue(RESIN, Resin.FULL), Block.UPDATE_ALL);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return super.rotate(state, rotation).setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }
}
