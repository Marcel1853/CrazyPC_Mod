package de.marcel1853.crazypc.core.init;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.machine.MachineBlock;
import de.marcel1853.crazypc.machine.MachineKind;
import de.marcel1853.crazypc.nature.ResinKnifeItem;
import de.marcel1853.crazypc.nature.RubberLogBlock;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.random.WeightedList;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.UntintedParticleLeavesBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** Rohstoffe und Herstellung: Erze, Gummibaum, Zwischenteile und Maschinen. */
public final class ModResources {
    private ModResources() {
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(CrazyPC.MODID, path);
    }

    // ---- Erze (Zinn häufig und weit oben, Silber selten und tief, Nickel dazwischen, Titan sehr selten und ganz unten)
    public static final DeferredBlock<Block> TIN_ORE = ore("tin_ore", Blocks.IRON_ORE);
    public static final DeferredBlock<Block> DEEPSLATE_TIN_ORE = ore("deepslate_tin_ore", Blocks.DEEPSLATE_IRON_ORE);
    public static final DeferredBlock<Block> SILVER_ORE = ore("silver_ore", Blocks.IRON_ORE);
    public static final DeferredBlock<Block> DEEPSLATE_SILVER_ORE = ore("deepslate_silver_ore", Blocks.DEEPSLATE_IRON_ORE);
    public static final DeferredBlock<Block> NICKEL_ORE = ore("nickel_ore", Blocks.IRON_ORE);
    public static final DeferredBlock<Block> DEEPSLATE_NICKEL_ORE = ore("deepslate_nickel_ore", Blocks.DEEPSLATE_IRON_ORE);
    public static final DeferredBlock<Block> TITANIUM_ORE = ore("titanium_ore", Blocks.DIAMOND_ORE);
    public static final DeferredBlock<Block> DEEPSLATE_TITANIUM_ORE = ore("deepslate_titanium_ore", Blocks.DEEPSLATE_DIAMOND_ORE);

    // ---- Gummibaum
    private static final TreeGrower RUBBER_GROWER = new TreeGrower("crazypc_rubber",
            WeightedList.of(ResourceKey.create(Registries.FEATURE, id("rubber_tree"))), WeightedList.of(), WeightedList.of(),
            ResourceKey.create(Registries.FEATURE, id("rubber_tree_plain")));
    public static final DeferredBlock<RubberLogBlock> RUBBER_LOG = ModBlocks.BLOCKS.registerBlock("rubber_log", RubberLogBlock::new,
            p -> BlockBehaviour.Properties.ofFullCopy(Blocks.DARK_OAK_LOG).mapColor(MapColor.PODZOL).randomTicks());
    public static final DeferredBlock<Block> RUBBER_LEAVES = ModBlocks.BLOCKS.registerBlock("rubber_leaves",
            p -> new UntintedParticleLeavesBlock(0, ParticleTypes.PALE_OAK_LEAVES, net.minecraft.world.level.block.sounds.AmbientLeavesBlockSoundPlayer.noAmbientSound(), p),
            p -> BlockBehaviour.Properties.ofFullCopy(Blocks.JUNGLE_LEAVES));
    public static final DeferredBlock<SaplingBlock> RUBBER_SAPLING = ModBlocks.BLOCKS.registerBlock("rubber_sapling",
            p -> new SaplingBlock(RUBBER_GROWER, p), p -> BlockBehaviour.Properties.ofFullCopy(Blocks.JUNGLE_SAPLING));

    // ---- Maschinen
    public static final Map<MachineKind, DeferredBlock<MachineBlock>> MACHINES = new EnumMap<>(MachineKind.class);
    public static final Map<MachineKind, DeferredItem<BlockItem>> MACHINE_ITEMS = new EnumMap<>(MachineKind.class);

    static {
        for (MachineKind kind : MachineKind.values()) {
            DeferredBlock<MachineBlock> block = ModBlocks.BLOCKS.registerBlock(kind.getSerializedName(), p -> new MachineBlock(p, kind),
                    p -> p.mapColor(MapColor.METAL).strength(2.0f, 6.0f).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()
                            .lightLevel(s -> s.getValue(MachineBlock.ON) ? 6 : 0));
            MACHINES.put(kind, block);
            MACHINE_ITEMS.put(kind, ModItems.ITEMS.registerSimpleBlockItem(block));
        }
        for (DeferredBlock<? extends Block> b : java.util.List.of(TIN_ORE, DEEPSLATE_TIN_ORE, SILVER_ORE, DEEPSLATE_SILVER_ORE, NICKEL_ORE, DEEPSLATE_NICKEL_ORE, TITANIUM_ORE, DEEPSLATE_TITANIUM_ORE, RUBBER_LOG, RUBBER_LEAVES, RUBBER_SAPLING)) {
            ModItems.ITEMS.registerSimpleBlockItem(b);
        }
    }

    // ---- Werkzeug, Rohstoffe und Zwischenteile
    public static final DeferredItem<Item> RESIN_KNIFE = ModItems.ITEMS.registerItem("resin_knife", ResinKnifeItem::new, p -> p.durability(128).enchantable(14));
    public static final DeferredItem<Item> RUBBER_RESIN = ModItems.ITEMS.registerSimpleItem("rubber_resin");
    /** Alle einfachen Zwischenteile nach Namen. */
    public static final Map<String, DeferredItem<Item>> MATERIALS = new LinkedHashMap<>();

    static {
        for (String name : new String[]{"rubber", "raw_tin", "raw_silver", "tin_ingot", "silver_ingot", "tin_nugget", "silver_nugget", "iron_dust", "copper_dust", "gold_dust",
                "tin_dust", "silver_dust", "coal_dust", "quartz_dust", "silicon", "silicon_wafer", "plastic_granulate", "plastic_sheet",
                "iron_plate", "copper_wire", "solder", "small_parts", "microchip", "circuit_board_1", "circuit_board_2", "circuit_board_3",
                "raw_nickel", "nickel_ingot", "nickel_nugget", "nickel_dust", "electromagnet", "electric_motor", "current_collector",
                "raw_titanium", "titanium_ingot", "titanium_nugget", "titanium_dust", "titanium_plate", "armor_plate", "helmet_screen"}) {
            MATERIALS.put(name, ModItems.ITEMS.registerSimpleItem(name));
        }
        // Der Silberbarren hieß früher „silber“ – in alten Welten bleibt er so erhalten
        ModItems.ITEMS.addAlias(id("silber"), id("silver_ingot"));
    }

    private static DeferredBlock<Block> ore(String name, Block like) {
        return ModBlocks.BLOCKS.registerBlock(name, p -> new DropExperienceBlock(ConstantInt.of(0), p), p -> BlockBehaviour.Properties.ofFullCopy(like));
    }

    /** Lädt die Klasse, damit alles vor dem Registrieren angemeldet ist. */
    public static void init() {
    }
}
