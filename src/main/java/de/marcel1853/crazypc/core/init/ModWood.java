package de.marcel1853.crazypc.core.init;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.port.PortBoat;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.HangingSignItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SignItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.CeilingHangingSignBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallHangingSignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Function;

/** Gummibaumholz: alle Holzbauteile wie bei den Holzarten von Minecraft (Regale gibt es in 1.21.1 noch nicht). Der Stamm mit Harzstelle steht in ModResources. */
public final class ModWood {
    private ModWood() {
    }

    private static final BlockSetType SET = BlockSetType.register(new BlockSetType("crazypc:rubber"));
    public static final WoodType TYPE = WoodType.register(new WoodType("crazypc:rubber", SET));

    // ---- Blöcke (Werte jeweils wie bei der Schwarzeiche)
    public static final DeferredBlock<Block> STRIPPED_LOG = block("stripped_rubber_log", RotatedPillarBlock::new, Blocks.STRIPPED_DARK_OAK_LOG);
    public static final DeferredBlock<Block> WOOD = block("rubber_wood", RotatedPillarBlock::new, Blocks.DARK_OAK_WOOD);
    public static final DeferredBlock<Block> STRIPPED_WOOD = block("stripped_rubber_wood", RotatedPillarBlock::new, Blocks.STRIPPED_DARK_OAK_WOOD);
    public static final DeferredBlock<Block> PLANKS = block("rubber_planks", Block::new, Blocks.DARK_OAK_PLANKS);
    public static final DeferredBlock<Block> STAIRS = block("rubber_stairs", p -> new StairBlock(PLANKS.get().defaultBlockState(), p), Blocks.DARK_OAK_STAIRS);
    public static final DeferredBlock<Block> SLAB = block("rubber_slab", SlabBlock::new, Blocks.DARK_OAK_SLAB);
    public static final DeferredBlock<Block> FENCE = block("rubber_fence", FenceBlock::new, Blocks.DARK_OAK_FENCE);
    public static final DeferredBlock<Block> FENCE_GATE = block("rubber_fence_gate", p -> new FenceGateBlock(TYPE, p), Blocks.DARK_OAK_FENCE_GATE);
    public static final DeferredBlock<Block> DOOR = only("rubber_door", p -> new DoorBlock(SET, p), Blocks.DARK_OAK_DOOR);
    public static final DeferredBlock<Block> TRAPDOOR = block("rubber_trapdoor", p -> new TrapDoorBlock(SET, p), Blocks.DARK_OAK_TRAPDOOR);
    public static final DeferredBlock<Block> PRESSURE_PLATE = block("rubber_pressure_plate", p -> new PressurePlateBlock(SET, p), Blocks.DARK_OAK_PRESSURE_PLATE);
    public static final DeferredBlock<Block> BUTTON = block("rubber_button", p -> new ButtonBlock(SET, 30, p), Blocks.DARK_OAK_BUTTON);
    public static final DeferredBlock<Block> SIGN = only("rubber_sign", p -> new StandingSignBlock(TYPE, p), Blocks.DARK_OAK_SIGN);
    public static final DeferredBlock<Block> WALL_SIGN = wall("rubber_wall_sign", p -> new WallSignBlock(TYPE, p), Blocks.DARK_OAK_WALL_SIGN, SIGN);
    public static final DeferredBlock<Block> HANGING_SIGN = only("rubber_hanging_sign", p -> new CeilingHangingSignBlock(TYPE, p), Blocks.DARK_OAK_HANGING_SIGN);
    public static final DeferredBlock<Block> WALL_HANGING_SIGN = wall("rubber_wall_hanging_sign", p -> new WallHangingSignBlock(TYPE, p),
            Blocks.DARK_OAK_WALL_HANGING_SIGN, HANGING_SIGN);

    // ---- Boote
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, CrazyPC.MODID);
    public static final DeferredHolder<EntityType<?>, EntityType<PortBoat.Plain>> BOAT = boat("rubber_boat", (t, level) -> new PortBoat.Plain(t, level, () -> ModWood.BOAT_ITEM.get()));
    public static final DeferredHolder<EntityType<?>, EntityType<PortBoat.Chest>> CHEST_BOAT = boat("rubber_chest_boat",
            (t, level) -> new PortBoat.Chest(t, level, () -> ModWood.CHEST_BOAT_ITEM.get()));

    // ---- Gegenstände mit eigenem Verhalten
    static {
        ModItems.ITEMS.registerItem("rubber_door", p -> new DoubleHighBlockItem(DOOR.get(), p), p -> p);
        ModItems.ITEMS.registerItem("rubber_sign", p -> new SignItem(p, SIGN.get(), WALL_SIGN.get()),
                p -> p.stacksTo(16));
        ModItems.ITEMS.registerItem("rubber_hanging_sign", p -> new HangingSignItem(HANGING_SIGN.get(), WALL_HANGING_SIGN.get(), p),
                p -> p.stacksTo(16));
    }

    public static final DeferredItem<PortBoat.BoatItem> BOAT_ITEM = ModItems.ITEMS.registerItem("rubber_boat", p -> new PortBoat.BoatItem(BOAT.get(), p),
            p -> p.stacksTo(1));
    public static final DeferredItem<PortBoat.BoatItem> CHEST_BOAT_ITEM = ModItems.ITEMS.registerItem("rubber_chest_boat", p -> new PortBoat.BoatItem(CHEST_BOAT.get(), p),
            p -> p.stacksTo(1));

    private static DeferredBlock<Block> only(String name, Function<BlockBehaviour.Properties, Block> make, Block like) {
        return ModBlocks.BLOCKS.registerBlock(name, make, p -> BlockBehaviour.Properties.ofFullCopy(like).mapColor(MapColor.PODZOL));
    }

    private static DeferredBlock<Block> block(String name, Function<BlockBehaviour.Properties, Block> make, Block like) {
        DeferredBlock<Block> b = only(name, make, like);
        ModItems.ITEMS.registerSimpleBlockItem(b);
        return b;
    }

    /** Wandschild: gleiche Beute und gleicher Name wie das stehende Schild. */
    private static DeferredBlock<Block> wall(String name, Function<BlockBehaviour.Properties, Block> make, Block like, DeferredBlock<Block> standing) {
        return ModBlocks.BLOCKS.registerBlock(name, make, p -> BlockBehaviour.Properties.ofFullCopy(like).mapColor(MapColor.PODZOL).lootFrom(standing));
    }

    private static <T extends Boat> DeferredHolder<EntityType<?>, EntityType<T>> boat(String name, EntityType.EntityFactory<T> make) {
        return ENTITIES.register(name, id -> EntityType.Builder.of(make, MobCategory.MISC).sized(1.375f, 0.5625f).eyeHeight(0.5625f)
                .clientTrackingRange(10).build(id.toString()));
    }

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        bus.addListener((BlockEntityTypeAddBlocksEvent e) -> {
            e.modify(BlockEntityType.SIGN, SIGN.get(), WALL_SIGN.get());
            e.modify(BlockEntityType.HANGING_SIGN, HANGING_SIGN.get(), WALL_HANGING_SIGN.get());
        });
        bus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(() -> {
            FireBlock fire = (FireBlock) Blocks.FIRE;
            for (DeferredBlock<?> b : List.of(ModResources.RUBBER_LOG, WOOD, STRIPPED_LOG, STRIPPED_WOOD)) fire.setFlammable(b.get(), 5, 5);
            for (DeferredBlock<?> b : List.of(PLANKS, STAIRS, SLAB, FENCE, FENCE_GATE)) fire.setFlammable(b.get(), 5, 20);
            fire.setFlammable(ModResources.RUBBER_LEAVES.get(), 30, 60);
            DispenserBlock.registerBehavior(BOAT_ITEM.get(), new PortBoat.Dispense(BOAT.get()));
            DispenserBlock.registerBehavior(CHEST_BOAT_ITEM.get(), new PortBoat.Dispense(CHEST_BOAT.get()));
        }));
        // Entrinden mit der Axt, die Lage bleibt
        NeoForge.EVENT_BUS.addListener((BlockEvent.BlockToolModificationEvent e) -> {
            if (e.getItemAbility() != ItemAbilities.AXE_STRIP) return;
            BlockState s = e.getState();
            Block to = s.is(ModResources.RUBBER_LOG.get()) ? STRIPPED_LOG.get() : s.is(WOOD.get()) ? STRIPPED_WOOD.get() : null;
            if (to != null) e.setFinalState(to.defaultBlockState().setValue(RotatedPillarBlock.AXIS, s.getValue(RotatedPillarBlock.AXIS)));
        });
    }
}
