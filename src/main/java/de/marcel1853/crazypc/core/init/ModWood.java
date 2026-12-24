package de.marcel1853.crazypc.core.init;

import de.marcel1853.crazypc.CrazyPC;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.dispenser.BoatDispenseItemBehavior;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.entity.vehicle.boat.ChestBoat;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BoatItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.HangingSignItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.CeilingHangingSignBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.ShelfBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallHangingSignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Function;

/** Gummibaumholz: alle Holzbauteile wie bei den Holzarten von Minecraft. Der Stamm mit Harzstelle steht in ModResources. */
public final class ModWood {
    private ModWood() {
    }

    private static final BlockSetType SET = BlockSetType.register(new BlockSetType("crazypc:rubber"));
    public static final WoodType TYPE = WoodType.register(new WoodType("crazypc:rubber", SET));
    private static final ResourceKey<ContextIntProvider> BLOCK_FUEL = ContextIntProviders.COOKING_TIME_WOOD_BLOCKS;

    // ---- Blöcke (Werte jeweils wie bei der Schwarzeiche)
    public static final DeferredBlock<Block> STRIPPED_LOG = block("stripped_rubber_log", RotatedPillarBlock::new, Blocks.STRIPPED_DARK_OAK_LOG, BLOCK_FUEL);
    public static final DeferredBlock<Block> WOOD = block("rubber_wood", RotatedPillarBlock::new, Blocks.DARK_OAK_WOOD, BLOCK_FUEL);
    public static final DeferredBlock<Block> STRIPPED_WOOD = block("stripped_rubber_wood", RotatedPillarBlock::new, Blocks.STRIPPED_DARK_OAK_WOOD, BLOCK_FUEL);
    public static final DeferredBlock<Block> PLANKS = block("rubber_planks", Block::new, Blocks.DARK_OAK_PLANKS, BLOCK_FUEL);
    public static final DeferredBlock<Block> STAIRS = block("rubber_stairs", p -> new StairBlock(PLANKS.get().defaultBlockState(), p), Blocks.DARK_OAK_STAIRS, BLOCK_FUEL);
    public static final DeferredBlock<Block> SLAB = block("rubber_slab", SlabBlock::new, Blocks.DARK_OAK_SLAB, ContextIntProviders.COOKING_TIME_WOOD_SLABS);
    public static final DeferredBlock<Block> FENCE = block("rubber_fence", FenceBlock::new, Blocks.DARK_OAK_FENCE, BLOCK_FUEL);
    public static final DeferredBlock<Block> FENCE_GATE = block("rubber_fence_gate", p -> new FenceGateBlock(TYPE, p), Blocks.DARK_OAK_FENCE_GATE, BLOCK_FUEL);
    public static final DeferredBlock<Block> DOOR = only("rubber_door", p -> new DoorBlock(SET, p), Blocks.DARK_OAK_DOOR);
    public static final DeferredBlock<Block> TRAPDOOR = block("rubber_trapdoor", p -> new TrapDoorBlock(SET, p), Blocks.DARK_OAK_TRAPDOOR, BLOCK_FUEL);
    public static final DeferredBlock<Block> PRESSURE_PLATE = block("rubber_pressure_plate", p -> new PressurePlateBlock(SET, p), Blocks.DARK_OAK_PRESSURE_PLATE, BLOCK_FUEL);
    public static final DeferredBlock<Block> BUTTON = block("rubber_button", p -> new ButtonBlock(SET, 30, p), Blocks.DARK_OAK_BUTTON,
            ContextIntProviders.COOKING_TIME_WOOD_ITEMS_EXTRA_SMALL);
    public static final DeferredBlock<Block> SHELF = only("rubber_shelf", ShelfBlock::new, Blocks.DARK_OAK_SHELF);
    public static final DeferredBlock<Block> SIGN = only("rubber_sign", p -> new StandingSignBlock(TYPE, p), Blocks.DARK_OAK_SIGN);
    public static final DeferredBlock<Block> WALL_SIGN = wall("rubber_wall_sign", p -> new WallSignBlock(TYPE, p), Blocks.DARK_OAK_WALL_SIGN, SIGN);
    public static final DeferredBlock<Block> HANGING_SIGN = only("rubber_hanging_sign", p -> new CeilingHangingSignBlock(TYPE, p), Blocks.DARK_OAK_HANGING_SIGN);
    public static final DeferredBlock<Block> WALL_HANGING_SIGN = wall("rubber_wall_hanging_sign", p -> new WallHangingSignBlock(TYPE, p),
            Blocks.DARK_OAK_WALL_HANGING_SIGN, HANGING_SIGN);

    // ---- Boote
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, CrazyPC.MODID);
    public static final DeferredHolder<EntityType<?>, EntityType<Boat>> BOAT = boat("rubber_boat", (t, level) -> new Boat(t, level, () -> ModWood.BOAT_ITEM.get()));
    public static final DeferredHolder<EntityType<?>, EntityType<ChestBoat>> CHEST_BOAT = boat("rubber_chest_boat",
            (t, level) -> new ChestBoat(t, level, () -> ModWood.CHEST_BOAT_ITEM.get()));

    // ---- Gegenstände mit eigenem Verhalten
    static {
        ModItems.ITEMS.registerItem("rubber_door", p -> new DoubleHighBlockItem(DOOR.get(), p),
                p -> p.useBlockDescriptionPrefix().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_ITEMS_LARGE));
        ModItems.ITEMS.registerItem("rubber_shelf", p -> new BlockItem(SHELF.get(), p),
                p -> p.useBlockDescriptionPrefix().component(DataComponents.CONTAINER, ItemContainerContents.EMPTY).cookingFuel(BLOCK_FUEL));
        ModItems.ITEMS.registerItem("rubber_sign", p -> new StandingAndWallBlockItem(SIGN.get(), WALL_SIGN.get(), Direction.DOWN, p),
                p -> p.useBlockDescriptionPrefix().cookingFuel(ContextIntProviders.COOKING_TIME_WOOD_ITEMS_LARGE).stacksTo(16).signText());
        ModItems.ITEMS.registerItem("rubber_hanging_sign", p -> new HangingSignItem(HANGING_SIGN.get(), WALL_HANGING_SIGN.get(), p),
                p -> p.useBlockDescriptionPrefix().cookingFuel(ContextIntProviders.COOKING_TIME_HANGING_SIGNS).stacksTo(16).signText());
    }

    public static final DeferredItem<BoatItem> BOAT_ITEM = ModItems.ITEMS.registerItem("rubber_boat", p -> new BoatItem(BOAT.get(), p),
            p -> p.cookingFuel(ContextIntProviders.COOKING_TIME_BOATS).stacksTo(1));
    public static final DeferredItem<BoatItem> CHEST_BOAT_ITEM = ModItems.ITEMS.registerItem("rubber_chest_boat", p -> new BoatItem(CHEST_BOAT.get(), p),
            p -> p.cookingFuel(ContextIntProviders.COOKING_TIME_BOATS).stacksTo(1));

    private static DeferredBlock<Block> only(String name, Function<BlockBehaviour.Properties, Block> make, Block like) {
        return ModBlocks.BLOCKS.registerBlock(name, make, p -> BlockBehaviour.Properties.ofFullCopy(like).mapColor(MapColor.PODZOL));
    }

    private static DeferredBlock<Block> block(String name, Function<BlockBehaviour.Properties, Block> make, Block like, ResourceKey<ContextIntProvider> fuel) {
        DeferredBlock<Block> b = only(name, make, like);
        ModItems.ITEMS.registerSimpleBlockItem(b, p -> p.cookingFuel(fuel));
        return b;
    }

    /** Wandschild: gleiche Beute und gleicher Name wie das stehende Schild. */
    private static DeferredBlock<Block> wall(String name, Function<BlockBehaviour.Properties, Block> make, Block like, DeferredBlock<Block> standing) {
        return ModBlocks.BLOCKS.registerBlock(name, make, p -> BlockBehaviour.Properties.ofFullCopy(like).mapColor(MapColor.PODZOL)
                .overrideLootTable(standing.get().getLootTable()).overrideDescription(standing.get().getDescriptionId()));
    }

    private static <T extends AbstractBoat> DeferredHolder<EntityType<?>, EntityType<T>> boat(String name, EntityType.EntityFactory<T> make) {
        return ENTITIES.register(name, id -> EntityType.Builder.of(make, MobCategory.MISC).noLootTable().sized(1.375f, 0.5625f).eyeHeight(0.5625f)
                .clientTrackingRange(10).build(ResourceKey.create(Registries.ENTITY_TYPE, id)));
    }

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        bus.addListener((BlockEntityTypeAddBlocksEvent e) -> {
            e.modify(BlockEntityTypes.SIGN, SIGN.get(), WALL_SIGN.get());
            e.modify(BlockEntityTypes.HANGING_SIGN, HANGING_SIGN.get(), WALL_HANGING_SIGN.get());
            e.modify(BlockEntityTypes.SHELF, SHELF.get());
        });
        bus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(() -> {
            DispenserBlock.registerBehavior(BOAT_ITEM.get(), new BoatDispenseItemBehavior(BOAT.get()));
            DispenserBlock.registerBehavior(CHEST_BOAT_ITEM.get(), new BoatDispenseItemBehavior(CHEST_BOAT.get()));
        }));
    }
}
