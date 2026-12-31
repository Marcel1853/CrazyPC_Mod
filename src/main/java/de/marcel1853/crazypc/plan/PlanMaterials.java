package de.marcel1853.crazypc.plan;

import net.minecraft.world.item.GameMasterBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** Welche Gegenstände braucht ein Bauplan? Doppelte Stufen zählen zweimal, obere Türhälften und Bettenden gar nicht. */
public final class PlanMaterials {
    private PlanMaterials() {
    }

    /** Eigenschaften, die sagen, wie viele Stück in einem Block stecken. */
    private static final Set<String> AMOUNTS = Set.of("candles", "pickles", "eggs", "layers", "flower_amount", "segment_amount");

    private static final Set<Block> CREATIVE = Set.of(Blocks.LIGHT, Blocks.BARRIER, Blocks.BEDROCK, Blocks.SPAWNER, Blocks.TRIAL_SPAWNER, Blocks.VAULT,
            Blocks.END_PORTAL_FRAME, Blocks.REINFORCED_DEEPSLATE, Blocks.BUDDING_AMETHYST);

    /** Gegenstände für einen Block. Leer = kommt von selbst mit oder lässt sich nicht bauen (siehe {@link #possible}). */
    public static Map<Item, Integer> of(BlockState s) {
        if (CreateParts.belt(s)) return CreateParts.beltItems(s);
        if (s.isAir() || second(s)) return Map.of();
        Block b = s.getBlock();
        if (b instanceof LiquidBlock) {
            if (!s.getFluidState().isSource()) return Map.of();
            return bucket(s);
        }
        if (b instanceof FlowerPotBlock pot && pot != Blocks.FLOWER_POT) {
            Item plant = pot.getPotted().asItem();
            return plant == Items.AIR ? Map.of(Items.FLOWER_POT, 1) : Map.of(Items.FLOWER_POT, 1, plant, 1);
        }
        if (b == Blocks.WATER_CAULDRON) return Map.of(Items.CAULDRON, 1, Items.WATER_BUCKET, 1);
        if (b == Blocks.LAVA_CAULDRON) return Map.of(Items.CAULDRON, 1, Items.LAVA_BUCKET, 1);
        if (b == Blocks.POWDER_SNOW_CAULDRON) return Map.of(Items.CAULDRON, 1, Items.POWDER_SNOW_BUCKET, 1);
        Item item = b.asItem();
        if (item == Items.AIR) return CreateParts.madeOf(b);
        int n = 1;
        if (s.hasProperty(BlockStateProperties.SLAB_TYPE) && s.getValue(BlockStateProperties.SLAB_TYPE) == SlabType.DOUBLE) n = 2;
        if (b instanceof MultifaceBlock) n = Math.max(1, MultifaceBlock.availableFaces(s).size());   // Leuchtflechten: ein Stück je Seite
        for (Property<?> p : s.getProperties()) if (p instanceof IntegerProperty i && AMOUNTS.contains(p.getName())) n = s.getValue(i);
        return Map.of(item, n);
    }

    private static Map<Item, Integer> bucket(BlockState s) {
        Item bucket = s.getFluidState().getType().getBucket();
        return bucket == Items.AIR ? Map.of() : Map.of(bucket, 1);
    }

    /** Zweite Hälfte von Tür, Bett oder hoher Pflanze, Kolbenkopf, fließendes Wasser: entsteht von selbst. */
    public static boolean second(BlockState s) {
        if (s.is(Blocks.PISTON_HEAD) || s.is(Blocks.MOVING_PISTON) || s.is(Blocks.BUBBLE_COLUMN)) return true;
        if (s.getBlock() instanceof LiquidBlock) return !s.getFluidState().isSource();
        if (CreateParts.belt(s)) return !CreateParts.beltStart(s);
        if (s.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) && s.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER) return true;
        return s.hasProperty(BlockStateProperties.BED_PART) && s.getValue(BlockStateProperties.BED_PART) == BedPart.HEAD;
    }

    /** Gibt es für diesen Block einen Gegenstand? Feuer und Portale zum Beispiel nicht. */
    public static boolean possible(BlockState s) {
        return s.isAir() || second(s) || !of(s).isEmpty();
    }

    /** Gibt es diesen Block nur im Kreativmodus, zum Beispiel Lichtblöcke und Barrieren? */
    public static boolean creativeOnly(BlockState s) {
        return CREATIVE.contains(s.getBlock()) || s.getBlock().asItem() instanceof GameMasterBlockItem;
    }

    /** Alles, was der Plan braucht, das Meiste zuerst. */
    public static Map<Item, Integer> of(BuildPlan plan) {
        Map<Item, Integer> sum = new HashMap<>(), out = new LinkedHashMap<>();
        plan.count().forEach((state, n) -> of(state).forEach((item, per) -> sum.merge(item, per * n, Integer::sum)));
        sum.entrySet().stream().sorted(Map.Entry.<Item, Integer>comparingByValue().reversed()).forEach(e -> out.put(e.getKey(), e.getValue()));
        return out;
    }
}
