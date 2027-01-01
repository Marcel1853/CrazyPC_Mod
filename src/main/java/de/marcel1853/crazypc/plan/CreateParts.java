package de.marcel1853.crazypc.plan;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Besonderheiten der Mod Create in Bauplänen, alles nur über Namen: Ohne Create passiert hier nichts.
 * Ein Förderband hält nur als Ganzes, deshalb gehört das ganze Band zu seinem Anfangsstück.
 */
public final class CreateParts {
    private CreateParts() {
    }

    private static final int LONGEST = 1000;
    private static final @Nullable Block BELT = BuiltInRegistries.BLOCK.getOptional(id("belt")).orElse(null);
    /** Blöcke ohne eigenen Gegenstand und woraus sie entstehen. */
    private static final Map<Block, Map<Item, Integer>> MADE_OF = new HashMap<>();

    static {
        made("brass_belt_funnel", "brass_funnel");
        made("andesite_belt_funnel", "andesite_funnel");
        made("glass_fluid_pipe", "fluid_pipe");
        made("encased_fluid_pipe", "fluid_pipe", "copper_casing");
        made("metal_girder_encased_shaft", "metal_girder", "shaft");
    }

    private static ResourceLocation id(String name) {
        return ResourceLocation.fromNamespaceAndPath("create", name);
    }

    private static Item item(String name) {
        return BuiltInRegistries.ITEM.getOptional(id(name)).orElse(Items.AIR);
    }

    private static void made(String block, String... from) {
        Map<Item, Integer> all = new HashMap<>();
        for (String f : from) if (item(f) != Items.AIR) all.put(item(f), 1);
        if (all.size() == from.length) BuiltInRegistries.BLOCK.getOptional(id(block)).ifPresent(b -> MADE_OF.put(b, Map.copyOf(all)));
    }

    /** Gegenstände für einen Block, den es nicht als Gegenstand gibt; sonst leer. */
    static Map<Item, Integer> madeOf(Block b) {
        return MADE_OF.getOrDefault(b, Map.of());
    }

    public static boolean belt(BlockState s) {
        return BELT != null && s.is(BELT);
    }

    /** Der Anfang eines Förderbands; alle anderen Stücke kommen mit ihm. */
    static boolean beltStart(BlockState s) {
        return value(s, "part").equals("start");
    }

    /** Ein Stück Förderband: am Anfang der Bandverbinder, dazu je eine Welle für Anfang, Ende und Umlenkrolle. */
    static Map<Item, Integer> beltItems(BlockState s) {
        Map<Item, Integer> out = new HashMap<>();
        if (beltStart(s)) out.put(s.getBlock().asItem(), 1);
        if (!value(s, "part").equals("middle")) out.put(item("shaft"), 1);
        out.remove(Items.AIR);
        return out;
    }

    /** Alle Stücke eines Förderbands vom Anfang bis zum Ende, oder null, wenn im Bauplan eins fehlt. */
    public static @Nullable List<BlockPos> chain(PlanView view, BlockPos start) {
        List<BlockPos> out = new ArrayList<>();
        BlockPos p = start;
        while (out.size() < LONGEST) {
            BlockState s = view.state(view.kind(p.getX(), p.getY(), p.getZ()));
            if (!belt(s) || beltStart(s) != out.isEmpty()) return null;
            out.add(p);
            if (value(s, "part").equals("end")) return out;
            Direction to = s.getValue(BlockStateProperties.HORIZONTAL_FACING);
            p = switch (value(s, "slope")) {
                case "vertical" -> p.above(to.getAxisDirection().getStep());
                case "upward" -> p.relative(to).above();
                case "downward" -> p.relative(to).below();
                default -> p.relative(to);
            };
        }
        return null;
    }

    private static String value(BlockState s, String property) {
        var p = s.getBlock().getStateDefinition().getProperty(property);
        return p != null && s.getValue(p) instanceof StringRepresentable v ? v.getSerializedName() : "";
    }
}
