package de.marcel1853.crazypc.core.init;

import de.marcel1853.crazypc.station.StationBlock;
import de.marcel1853.crazypc.train.CartLoader;
import de.marcel1853.crazypc.train.CouplerItem;
import de.marcel1853.crazypc.train.LocomotiveItem;
import de.marcel1853.crazypc.train.StationRail;
import de.marcel1853.crazypc.train.StationRailBlock;
import de.marcel1853.crazypc.train.Train;
import de.marcel1853.crazypc.train.TrainControl;
import de.marcel1853.crazypc.train.TrainSwitch;
import de.marcel1853.crazypc.train.WagonItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import de.marcel1853.crazypc.port.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/** Elektrische Züge: Lok, Kupplung, Schienen mit Strom, Bahnhof, Zugleitstelle, Belader und Entlader. */
public final class ModTrains {
    private ModTrains() {
    }

    public static final DeferredBlock<StationRailBlock> STATION_RAIL = ModBlocks.BLOCKS.registerBlock("station_rail", StationRailBlock::new, ModTrains::rail);
    public static final DeferredBlock<RailBlock> ELECTRIC_RAIL = ModBlocks.BLOCKS.registerBlock("electric_rail", RailBlock::new, ModTrains::rail);
    public static final DeferredBlock<RailBlock> FAST_RAIL = ModBlocks.BLOCKS.registerBlock("fast_rail", RailBlock::new, ModTrains::rail);
    public static final DeferredBlock<StationBlock> TRAIN_CONTROL = ModBlocks.BLOCKS.registerBlock("train_control", p -> new StationBlock(p, TrainControl::new, false), ModTrains::device);
    public static final DeferredBlock<StationBlock> CART_LOADER = ModBlocks.BLOCKS.registerBlock("cart_loader",
            p -> new StationBlock(p, (pos, s) -> new CartLoader(pos, s, true), false), ModTrains::device);
    public static final DeferredBlock<StationBlock> CART_UNLOADER = ModBlocks.BLOCKS.registerBlock("cart_unloader",
            p -> new StationBlock(p, (pos, s) -> new CartLoader(pos, s, false), false), ModTrains::device);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StationRail>> STATION_RAIL_BE =
            ModBlockEntities.BLOCK_ENTITIES.register("station_rail", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(StationRail::new, STATION_RAIL.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TrainControl>> TRAIN_CONTROL_BE =
            ModBlockEntities.BLOCK_ENTITIES.register("train_control", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(TrainControl::new, TRAIN_CONTROL.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CartLoader>> CART_LOADER_BE =
            ModBlockEntities.BLOCK_ENTITIES.register("cart_loader", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity((pos, s) -> new CartLoader(pos, s, true), CART_LOADER.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CartLoader>> CART_UNLOADER_BE =
            ModBlockEntities.BLOCK_ENTITIES.register("cart_unloader", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity((pos, s) -> new CartLoader(pos, s, false), CART_UNLOADER.get()));

    public static final DeferredItem<Item> LOCOMOTIVE = ModItems.ITEMS.registerItem("locomotive", p -> new LocomotiveItem(p, false), p -> p.stacksTo(1));
    public static final DeferredItem<Item> AUTO_LOCOMOTIVE = ModItems.ITEMS.registerItem("auto_locomotive", p -> new LocomotiveItem(p, true), p -> p.stacksTo(1));
    public static final DeferredItem<Item> WAGON = ModItems.ITEMS.registerItem("wagon", WagonItem::new, p -> p.stacksTo(1));
    public static final DeferredItem<Item> COUPLER = ModItems.ITEMS.registerItem("coupler", CouplerItem::new, p -> p.stacksTo(1));

    static {
        for (DeferredBlock<? extends Block> b : java.util.List.of(STATION_RAIL, ELECTRIC_RAIL, FAST_RAIL, TRAIN_CONTROL, CART_LOADER, CART_UNLOADER)) {
            DeferredItem<BlockItem> ignored = ModItems.ITEMS.registerSimpleBlockItem(b);
        }
    }

    private static BlockBehaviour.Properties rail(BlockBehaviour.Properties p) {
        return p.noCollission().strength(0.7f).sound(SoundType.METAL);
    }

    private static BlockBehaviour.Properties device(BlockBehaviour.Properties p) {
        return p.mapColor(net.minecraft.world.level.material.MapColor.METAL).strength(2.0f, 6.0f).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion();
    }

    /** Muss vor dem Anmelden der Register laufen. */
    public static void register(net.neoforged.bus.api.IEventBus bus) {
        TrainSwitch.register(bus);
        bus.addListener(ModTrains::capabilities);
        NeoForge.EVENT_BUS.addListener(Train::onTick);
        NeoForge.EVENT_BUS.addListener(CouplerItem::onUse);
    }

    private static void capabilities(RegisterCapabilitiesEvent event) {
        Capabilities.register(event, Capabilities.Energy.BLOCK, STATION_RAIL_BE.get(), (be, side) -> be.energy);
        Capabilities.register(event, Capabilities.Item.BLOCK, CART_LOADER_BE.get(), (be, side) -> be.items);
        Capabilities.register(event, Capabilities.Item.BLOCK, CART_UNLOADER_BE.get(), (be, side) -> be.items);
    }
}
