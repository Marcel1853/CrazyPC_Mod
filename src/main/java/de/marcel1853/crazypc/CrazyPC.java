package de.marcel1853.crazypc;

import com.mojang.logging.LogUtils;
import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.config.CrazyConfig;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.core.init.ModItems;
import de.marcel1853.crazypc.core.init.ModMenus;
import de.marcel1853.crazypc.core.init.ModSounds;
import de.marcel1853.crazypc.core.init.ModTabs;
import de.marcel1853.crazypc.network.ModNetwork;
import de.marcel1853.crazypc.block.ComputerBlock;
import de.marcel1853.crazypc.block.ServerRackBlock;
import net.minecraft.util.TriState;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.transfer.energy.InfiniteEnergyHandler;
import org.slf4j.Logger;

@Mod(CrazyPC.MODID)
public class CrazyPC {

    public static final String MODID = "crazypc";
    public static final Logger LOGGER = LogUtils.getLogger();

    public CrazyPC(IEventBus modEventBus, ModContainer container) {
        de.marcel1853.crazypc.core.init.ModResources.init();
        de.marcel1853.crazypc.core.init.ModWood.register(modEventBus);
        de.marcel1853.crazypc.core.init.ModEntities.register(modEventBus);
        de.marcel1853.crazypc.core.init.ModTrains.register(modEventBus);
        ModBlocks.BLOCKS.register(modEventBus);
        de.marcel1853.crazypc.core.init.ModFluids.register(modEventBus);
        de.marcel1853.crazypc.core.init.ModRecipes.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ModComponents.COMPONENTS.register(modEventBus);
        ModSounds.SOUNDS.register(modEventBus);
        de.marcel1853.crazypc.core.init.ModTriggers.register(modEventBus);
        ModMenus.MENUS.register(modEventBus);
        ModTabs.TABS.register(modEventBus);

        modEventBus.addListener(ModNetwork::register);
        modEventBus.addListener(CrazyPC::registerCapabilities);
        modEventBus.addListener(de.marcel1853.crazypc.enet.EnetChunks::register);
        NeoForge.EVENT_BUS.addListener(de.marcel1853.crazypc.enet.EnetFuel::register);
        container.registerConfig(ModConfig.Type.SYNCED, CrazyConfig.SPEC);
        container.registerConfig(ModConfig.Type.CLIENT, de.marcel1853.crazypc.config.OsSettings.SPEC);

        NeoForge.EVENT_BUS.addListener((ServerStoppingEvent e) -> Computer.killAll());
        de.marcel1853.crazypc.core.WorldMemory.register(NeoForge.EVENT_BUS);
        de.marcel1853.crazypc.security.Security.register();
        de.marcel1853.crazypc.conduit.WiredNetworks.register();
        de.marcel1853.crazypc.station.ChatStation.register();
        NeoForge.EVENT_BUS.addListener(de.marcel1853.crazypc.machine.MachineRecipes::sync);
        NeoForge.EVENT_BUS.addListener(CrazyPC::sneakUse);
        de.marcel1853.crazypc.showcase.ShowcaseCommand.register(NeoForge.EVENT_BUS);
        de.marcel1853.crazypc.music.VoiceCommand.register(NeoForge.EVENT_BUS);
        de.marcel1853.crazypc.web.WebCommand.register(NeoForge.EVENT_BUS);
        NeoForge.EVENT_BUS.addListener(de.marcel1853.crazypc.music.TrackServer::tick);
        de.marcel1853.crazypc.music.PlayerMusic.register(NeoForge.EVENT_BUS);
        de.marcel1853.crazypc.music.SoundMix.register(NeoForge.EVENT_BUS);
        de.marcel1853.crazypc.gps.GpsTablet.register(NeoForge.EVENT_BUS);
        de.marcel1853.crazypc.suit.SuitPower.register(NeoForge.EVENT_BUS);
    }

    /**
     * Schleichen + Rechtsklick mit Item in der Hand überspringt in Minecraft die Block-Benutzung.
     * Bei Computer und Server-Rack soll sich das Teile-Fenster trotzdem öffnen (z. B. mit einer Grafikkarte in der Hand).
     */
    private static void sneakUse(PlayerInteractEvent.RightClickBlock event) {
        if (!event.getEntity().isSecondaryUseActive()) return;
        Block b = event.getLevel().getBlockState(event.getPos()).getBlock();
        if (event.getItemStack().is(ModItems.TABLET) || event.getItemStack().is(ModItems.WIRELESS_KEYBOARD)) return;   // koppelt Tablet oder Funktastatur
        if (b instanceof ComputerBlock || b instanceof ServerRackBlock) event.setUseBlock(TriState.TRUE);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, ModBlockEntities.TANK.get(), (be, side) -> be.fluids);
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, ModBlockEntities.PUMP.get(), (be, side) -> be.content);
        event.registerBlockEntity(Capabilities.Energy.BLOCK, ModBlockEntities.COMPUTER.get(), (be, side) -> be.energy);
        event.registerBlockEntity(Capabilities.Energy.BLOCK, ModBlockEntities.ROBOT.get(), (be, side) -> be.energy);
        event.registerBlockEntity(Capabilities.Energy.BLOCK, ModBlockEntities.SERVER_RACK.get(), (be, side) -> be.energy);
        event.registerBlockEntity(Capabilities.Energy.BLOCK, ModBlockEntities.PUMP.get(), (be, side) -> be.energy);
        event.registerBlockEntity(Capabilities.Energy.BLOCK, ModBlockEntities.POWER_CELL.get(), (be, side) -> be.battery);
        event.registerBlockEntity(Capabilities.Energy.BLOCK, ModBlockEntities.RADIO.get(), (be, side) -> be.energy);
        event.registerBlockEntity(Capabilities.Energy.BLOCK, ModBlockEntities.MUSIC_RADIO.get(), (be, side) -> be.energy);
        event.registerBlockEntity(Capabilities.Energy.BLOCK, ModBlockEntities.GPS_PORT.get(), (be, side) -> be.energy);
        event.registerBlockEntity(Capabilities.Energy.BLOCK, ModBlockEntities.CHUNK_ANCHOR.get(), (be, side) -> be.energy);
        event.registerBlockEntity(Capabilities.Energy.BLOCK, ModBlockEntities.SERVER_CONSOLE.get(), (be, side) -> be.energy);
        event.registerBlockEntity(Capabilities.Energy.BLOCK, ModBlockEntities.NET_DEVICE.get(), (be, side) -> be.device().kind.usage > 0 ? be.energy : null);
        event.registerBlockEntity(Capabilities.Energy.BLOCK, ModBlockEntities.SECURITY.get(), (be, side) -> be.energy);
        event.registerBlockEntity(Capabilities.Energy.BLOCK, ModBlockEntities.SOLAR_PANEL.get(), (be, side) -> be.array);
        event.registerBlockEntity(Capabilities.Energy.BLOCK, ModBlockEntities.GENERATOR.get(), (be, side) -> be.energy);
        event.registerBlockEntity(Capabilities.Energy.BLOCK, ModBlockEntities.AMBIENT_GENERATOR.get(), (be, side) -> be.energy);
        event.registerBlockEntity(Capabilities.Energy.BLOCK, ModBlockEntities.MACHINE.get(), (be, side) -> be.energy);
        event.registerBlockEntity(Capabilities.Energy.BLOCK, ModBlockEntities.POWER_METER.get(), (be, side) -> be.energy(side));
        event.registerBlockEntity(Capabilities.Energy.BLOCK, ModBlockEntities.SUIT_CHARGER.get(), (be, side) -> be.energy);
        event.registerBlockEntity(Capabilities.Item.BLOCK, ModBlockEntities.PLAYER_LOCKER.get(), (be, side) -> be.items);
        event.registerBlockEntity(Capabilities.Item.BLOCK, ModBlockEntities.PRINTER.get(), (be, side) -> be.items());
        // Item-Leitungen: Maschinen und Generator wie jeder andere Behälter
        event.registerBlockEntity(Capabilities.Item.BLOCK, ModBlockEntities.MACHINE.get(), net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper::new);
        // Schmelzofen: alles über den Anschluss, Gegenstände auch direkt am Ofenkern
        event.registerBlockEntity(Capabilities.Energy.BLOCK, ModBlockEntities.SMELTER_PORT.get(), (be, side) -> be.core() == null || be.core().tier().burns() ? null : be.core().energy);
        event.registerBlockEntity(Capabilities.Item.BLOCK, ModBlockEntities.SMELTER_PORT.get(), (be, side) -> be.core() == null ? null : new net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper(be.core(), side));
        event.registerBlockEntity(Capabilities.Item.BLOCK, ModBlockEntities.SMELTER.get(), (be, side) -> be.formed() ? new net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper(be, side) : null);
        event.registerBlockEntity(Capabilities.Item.BLOCK, ModBlockEntities.GENERATOR.get(), net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper::new);
        event.registerBlockEntity(Capabilities.Energy.BLOCK, ModBlockEntities.CREATIVE_ENERGY.get(),
                (be, side) -> InfiniteEnergyHandler.INSTANCE);
    }
}
