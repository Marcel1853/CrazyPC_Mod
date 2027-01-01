package de.marcel1853.crazypc.plan;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.Fluids;
import org.jspecify.annotations.Nullable;

import java.util.Set;

/** Setzt einen Block so, wie er im Bauplan steht. */
public final class PlanPlacer {
    private PlanPlacer() {
    }

    /**
     * Nur diese Eigenschaften kommen aus dem Plan: Richtung, Form und Einstellungen. Alles andere beginnt wie frisch gesetzt,
     * sonst gäbe es reife Felder, volle Komposter oder geladene Anker geschenkt.
     */
    private static final Set<String> KEPT = Set.of("facing", "axis", "half", "type", "rotation", "hinge", "face", "part", "layers", "candles", "pickles",
            "orientation", "attachment", "flower_amount", "segment_amount", "eggs", "open", "in_wall", "hanging", "inverted", "mode", "delay", "shape",
            "north", "east", "south", "west", "up", "down", "vertical_direction", "slope");

    /** Der Zustand, der hier entstehen soll, oder null, wenn der Block hier nicht hält. */
    public static @Nullable BlockState prepare(ServerLevel level, BlockPos pos, BlockState want) {
        BlockState s = want.getBlock().defaultBlockState();
        for (Property<?> p : want.getProperties()) {
            if (KEPT.contains(p.getName()) || p.getName().equals("level") && want.getBlock() instanceof LayeredCauldronBlock) s = copy(s, want, p);
        }
        if (s.hasProperty(BlockStateProperties.PERSISTENT)) s = s.setValue(BlockStateProperties.PERSISTENT, true);   // Laub soll nicht verwelken
        if (s.hasProperty(BlockStateProperties.WATERLOGGED)) s = s.setValue(BlockStateProperties.WATERLOGGED, level.getFluidState(pos).is(Fluids.WATER));
        BlockState fitted = Block.updateFromNeighbourShapes(s, level, pos);   // Zäune und Mauern verbinden sich
        if (!fitted.isAir()) s = fitted;   // Türen und Betten vermissen hier noch ihre zweite Hälfte
        return s.canSurvive(level, pos) ? s : null;
    }

    private static <T extends Comparable<T>> BlockState copy(BlockState to, BlockState from, Property<T> p) {
        return to.setValue(p, from.getValue(p));
    }

    /** Wo die zweite Hälfte von Tür, Bett oder hoher Pflanze hinkommt; null = der Block braucht nur einen Platz. */
    public static @Nullable BlockPos second(BlockPos pos, BlockState s) {
        if (s.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) && s.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.LOWER) return pos.above();
        return s.hasProperty(BlockStateProperties.BED_PART) ? pos.relative(s.getValue(BlockStateProperties.HORIZONTAL_FACING)) : null;
    }

    /** Setzt den vorbereiteten Block; {@code item} ist der Gegenstand dazu, etwa eine gefüllte Shulkerkiste. false = es ging nicht. */
    public static boolean place(ServerLevel level, BlockPos pos, BlockState s, ItemStack item, Player player) {
        BlockState before = level.getBlockState(pos);
        if (item.getItem() instanceof BucketItem bucket && s.getBlock() instanceof LiquidBlock) return bucket.emptyContents(player, level, pos, null);
        if (!before.isAir() && before.getFluidState().isEmpty()) level.destroyBlock(pos, true);   // Gras, Schnee …
        if (!level.setBlock(pos, s, Block.UPDATE_ALL_IMMEDIATE)) return false;
        BlockState now = level.getBlockState(pos);
        if (now.is(s.getBlock())) {
            if (item.getItem() instanceof BlockItem b && b.getBlock() == s.getBlock()) {
                BlockItem.updateCustomBlockEntityTag(level, player, pos, item);
                var be = level.getBlockEntity(pos);
                if (be != null) {
                    be.applyComponentsFromItemStack(item);
                    be.setChanged();
                }
            }
            now.getBlock().setPlacedBy(level, pos, now, player, item);
        }
        var sound = s.getSoundType(level, pos, player);
        level.playSound(null, pos, sound.getPlaceSound(), SoundSource.BLOCKS, (sound.getVolume() + 1) / 2, sound.getPitch() * 0.8f);
        return true;
    }
}
