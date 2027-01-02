package de.marcel1853.crazypc.client;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.block.MonitorBlockEntity;
import de.marcel1853.crazypc.computer.Terminal;
import de.marcel1853.crazypc.core.init.ModBlockEntities;
import de.marcel1853.crazypc.core.init.ModMenus;
import de.marcel1853.crazypc.core.init.ModWood;
import de.marcel1853.crazypc.network.FsResponsePayload;
import de.marcel1853.crazypc.network.MonitorPayload;
import de.marcel1853.crazypc.network.KeyboardPayload;
import de.marcel1853.crazypc.network.TerminalPayload;
import io.netty.buffer.Unpooled;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.object.boat.BoatModel;
import net.minecraft.client.renderer.entity.BoatRenderer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Alles, was nur auf dem Client läuft: Bildschirme, Renderer und Paket-Empfang. */
@Mod(value = CrazyPC.MODID, dist = Dist.CLIENT)
public final class ClientSetup {
    private static final ModelLayerLocation BOAT = new ModelLayerLocation(Identifier.fromNamespaceAndPath(CrazyPC.MODID, "boat/rubber"), "main");
    private static final ModelLayerLocation CHEST_BOAT = new ModelLayerLocation(Identifier.fromNamespaceAndPath(CrazyPC.MODID, "chest_boat/rubber"), "main");

    public ClientSetup(IEventBus modBus, net.neoforged.fml.ModContainer container) {
        // Mods → CrazyPC → Konfiguration: Einstellungen im Spiel ändern
        container.registerExtensionPoint(net.neoforged.neoforge.client.gui.IConfigScreenFactory.class,
                (mod, parent) -> new de.marcel1853.crazypc.client.settings.SettingsScreen(parent));
        de.marcel1853.crazypc.Lang.setFallback(() -> net.minecraft.client.Minecraft.getInstance().getLanguageManager().getSelected());
        modBus.addListener(ClientSetup::registerScreens);
        modBus.addListener(TankLiquid::registerFluids);
        modBus.addListener(ClientSetup::registerRenderers);
        modBus.addListener(ClientSetup::registerPayloads);
        modBus.addListener(MachineRenderer::registerModels);
        modBus.addListener((net.neoforged.neoforge.client.event.ModelEvent.RegisterStandalone e) -> BoxRenderer.registerModels(e));
        modBus.addListener((net.neoforged.neoforge.client.event.ModelEvent.RegisterStandalone e) -> GpsDishRenderer.registerModel(e));
        modBus.addListener((net.neoforged.neoforge.client.event.ModelEvent.RegisterStandalone e) -> RobotRenderer.registerModels(e));
        modBus.addListener((net.neoforged.neoforge.client.event.ModelEvent.RegisterStandalone e) -> TrainModels.register(e));
        modBus.addListener((net.neoforged.neoforge.client.event.ModelEvent.RegisterStandalone e) -> CrossingRenderer.registerModels(e));
        modBus.addListener((net.neoforged.neoforge.client.event.ModelEvent.BakingCompleted e) -> HologramRenderer.forget());
        modBus.addListener(HoloLight::register);
        PrintRenderer.register(modBus);
        de.marcel1853.crazypc.client.suit.SuitClient.register(modBus);
        modBus.addListener((net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.BlockTintSources e) ->
                e.getBlockColors().register(java.util.List.of(TankLiquid.TINT), de.marcel1853.crazypc.core.init.ModBlocks.TANK.get()));
        modBus.addListener((net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.BlockTintSources e) ->
                e.getBlockColors().register(java.util.List.of(ConduitView.tint(0), ConduitView.tint(1)), de.marcel1853.crazypc.core.init.ModBlocks.CONDUIT.get()));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientTickEvent.Post e) -> ConduitView.tick());
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientTickEvent.Post e) -> TrainListing.tick());
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientTickEvent.Post e) -> de.marcel1853.crazypc.client.music.PlayerMusicFolder.tick());
        modBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions e) -> {
            e.registerLayerDefinition(BOAT, BoatModel::createBoatModel);
            e.registerLayerDefinition(CHEST_BOAT, BoatModel::createChestBoatModel);
        });
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientTickEvent.Post e) ->
                de.marcel1853.crazypc.client.music.RadioPlayer.tick());
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(ConduitOutline::extract);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(HologramRenderer::submit);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(Hologram::click);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(PlanRenderer::submit);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(PlanRenderer::frame);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(de.marcel1853.crazypc.client.plan.PlanFrame::scroll);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(de.marcel1853.crazypc.client.plan.PlanHologram::scroll);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientTickEvent.Post e) -> {
            de.marcel1853.crazypc.client.plan.PlanHologram.tick();
            de.marcel1853.crazypc.client.plan.PlanFrame.tick();
        });
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientTickEvent.Post e) -> Hologram.tick());
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RecipesReceivedEvent e) ->
                de.marcel1853.crazypc.machine.MachineRecipes.setClient(e.getRecipeMap()));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(BlockTips::add);
        de.marcel1853.crazypc.client.settings.MenuButton.register(net.neoforged.neoforge.common.NeoForge.EVENT_BUS);
        MonitorInput.register(net.neoforged.neoforge.common.NeoForge.EVENT_BUS);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(TrainLookScreen::scroll);
        TypingPause.register(net.neoforged.neoforge.common.NeoForge.EVENT_BUS);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut e) ->
                {
                    de.marcel1853.crazypc.client.music.RadioPlayer.reset();
                    de.marcel1853.crazypc.client.music.BoxPulse.reset();
                    de.marcel1853.crazypc.client.os.Recent.clear();
                    de.marcel1853.crazypc.client.plan.PlanHologram.reset();
                    de.marcel1853.crazypc.client.plan.PlanFrame.reset();
                });   // eigene Musik beim Verlassen stoppen
        modBus.addListener((net.neoforged.neoforge.client.event.RegisterBlockStateModels e) -> e.registerModel(
                net.minecraft.resources.Identifier.fromNamespaceAndPath(CrazyPC.MODID, "conduit"), ConduitModel.Unbaked.CODEC));
        modBus.addListener((net.neoforged.neoforge.client.event.RegisterBlockStateModels e) -> e.registerModel(
                net.minecraft.resources.Identifier.fromNamespaceAndPath(CrazyPC.MODID, "server_rack"), ServerRackModel.Unbaked.CODEC));
        modBus.addListener((net.neoforged.neoforge.client.event.RegisterBlockStateModels e) -> e.registerModel(
                net.minecraft.resources.Identifier.fromNamespaceAndPath(CrazyPC.MODID, "monitor"), MonitorModel.Unbaked.CODEC));
        modBus.addListener((net.neoforged.neoforge.client.event.RegisterBlockStateModels e) -> e.registerModel(
                net.minecraft.resources.Identifier.fromNamespaceAndPath(CrazyPC.MODID, "multi_drive"), MultiDriveModel.Unbaked.CODEC));
        modBus.addListener((net.neoforged.neoforge.client.event.RegisterBlockStateModels e) -> e.registerModel(
                net.minecraft.resources.Identifier.fromNamespaceAndPath(CrazyPC.MODID, "storage"), StorageModel.Unbaked.CODEC));
    }

    private static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.COMPUTER.get(), ComputerPartsScreen::new);
        event.register(ModMenus.GENERATOR.get(), GeneratorScreen::new);
        event.register(ModMenus.AMBIENT_GENERATOR.get(), AmbientGeneratorScreen::new);
        event.register(ModMenus.MACHINE.get(), MachineScreen::new);
        event.register(ModMenus.SMELTER.get(), SmelterScreen::new);
        event.register(ModMenus.STORAGE.get(), StorageScreen::new);
        event.register(ModMenus.RADIO_STATUS.get(), RadioStatusScreen::new);
        event.register(ModMenus.COOLING.get(), CoolingScreen::new);
        event.register(ModMenus.ENDER.get(), EnderScreen::new);
        event.register(ModMenus.SERVER_CONSOLE.get(), ServerConsoleScreen::new);
        event.register(ModMenus.RADIO.get(), RadioScreen::new);
        event.register(ModMenus.NET_DEVICE.get(), NetDeviceScreen::new);
        event.register(ModMenus.SECURITY.get(), SecurityScreen::new);
        event.register(ModMenus.CHUNK_ANCHOR.get(), ChunkAnchorScreen::new);
        event.register(ModMenus.LOCKER.get(), LockerScreen::new);
        event.register(ModMenus.ROBOT.get(), RobotScreen::new);
        event.register(ModMenus.LOCOMOTIVE.get(), LocoScreen::new);
        event.register(ModMenus.EXPANSION.get(), ExpansionScreen::new);
        event.register(ModMenus.DOOR.get(), DoorScreen::new);
        event.register(ModMenus.PRINTER.get(), PrinterScreen::new);
        event.register(ModMenus.PHONE.get(), PhoneScreen::new);
        event.register(ModMenus.DEVICE.get(), DeviceScreen::new);
        event.register(ModMenus.CONDUIT.get(), ConduitScreen::new);
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.MONITOR.get(), MonitorRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.MACHINE.get(), MachineRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.HOLOGRAM.get(), HoloRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.ROBOT.get(), RobotRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.GPS_HEAD.get(), GpsDishRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.RAIL_CROSSING.get(), CrossingRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.SPEAKER.get(), BoxRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.SUBWOOFER.get(), BoxRenderer::new);
        event.registerEntityRenderer(ModWood.BOAT.get(), c -> new BoatRenderer(c, BOAT));
        event.registerEntityRenderer(de.marcel1853.crazypc.core.init.ModEntities.LOCOMOTIVE.get(), LocomotiveRenderer::new);
        event.registerEntityRenderer(de.marcel1853.crazypc.core.init.ModEntities.AUTO_LOCOMOTIVE.get(), LocomotiveRenderer::new);
        event.registerEntityRenderer(de.marcel1853.crazypc.core.init.ModEntities.WAGON.get(), WagonRenderer::new);
        event.registerEntityRenderer(ModWood.CHEST_BOAT.get(), c -> new BoatRenderer(c, CHEST_BOAT));
    }

    private static final net.minecraft.client.gui.components.toasts.SystemToast.SystemToastId TOAST = new net.minecraft.client.gui.components.toasts.SystemToast.SystemToastId(8000L);

    private static void registerPayloads(RegisterClientPayloadHandlersEvent event) {
        event.register(TerminalPayload.TYPE, (p, ctx) -> ClientComputer.handle(p));
        event.register(de.marcel1853.crazypc.network.PlanPartPayload.TYPE, (p, ctx) -> de.marcel1853.crazypc.client.plan.ClientPlans.receive(p));
        event.register(de.marcel1853.crazypc.network.RobotLogPayload.TYPE, (p, ctx) -> de.marcel1853.crazypc.robot.LogMenu.handle(ctx.player(), p));
        event.register(MonitorPayload.TYPE, ClientSetup::handleMonitor);
        event.register(de.marcel1853.crazypc.holo.HoloPayload.TYPE, (p, ctx) -> {
            var level = Minecraft.getInstance().level;
            if (level != null && level.isLoaded(p.pos()) && level.getBlockEntity(p.pos()) instanceof de.marcel1853.crazypc.holo.HologramBlockEntity h) h.receive(p.view());
        });
        event.register(KeyboardPayload.TYPE, (p, ctx) -> ClientComputer.startTyping(p.pos(), p.slot()));
        event.register(de.marcel1853.crazypc.phone.PhoneStatePayload.TYPE, (p, ctx) -> PhoneScreen.receive(p));
        event.register(de.marcel1853.crazypc.station.DevicePanel.State.TYPE, (p, ctx) -> DeviceScreen.receive(p));
        event.register(de.marcel1853.crazypc.door.DoorStatePayload.TYPE, (p, ctx) -> DoorScreen.receive(p));
        event.register(de.marcel1853.crazypc.security.SecurityListPayload.TYPE, (p, ctx) -> SecurityScreen.receive(p));
        event.register(de.marcel1853.crazypc.network.ConsoleListPayload.TYPE, (p, ctx) -> ServerConsoleScreen.receive(p));
        event.register(de.marcel1853.crazypc.network.RadioPayload.TYPE, (p, ctx) -> de.marcel1853.crazypc.client.music.RadioPlayer.handle(p));
        event.register(de.marcel1853.crazypc.network.BoxMotionPayload.TYPE, (p, ctx) -> de.marcel1853.crazypc.client.music.BoxPulse.handle(p));
        event.register(de.marcel1853.crazypc.network.SettingsPayloads.State.TYPE, (p, ctx) -> de.marcel1853.crazypc.client.settings.SettingsScreen.receive(p));
        event.register(de.marcel1853.crazypc.network.TrackDataPayload.TYPE, (p, ctx) -> de.marcel1853.crazypc.client.music.TrackCache.receive(p));
        event.register(de.marcel1853.crazypc.network.PlayerMusicPayloads.Request.TYPE, (p, ctx) -> de.marcel1853.crazypc.client.music.PlayerMusicFolder.request(p));
        event.register(de.marcel1853.crazypc.station.ToastPayload.TYPE, (p, ctx) -> net.minecraft.client.gui.components.toasts.SystemToast.add(
                Minecraft.getInstance().gui.toastManager(), TOAST, net.minecraft.network.chat.Component.literal(p.title()), net.minecraft.network.chat.Component.literal(p.text())));
        event.register(FsResponsePayload.TYPE, (p, ctx) -> {
            if (Minecraft.getInstance().gui.screen() instanceof FileReceiver r) r.receiveFile(p);
        });
    }

    private static void handleMonitor(MonitorPayload p, IPayloadContext ctx) {
        var level = Minecraft.getInstance().level;
        if (level == null || !level.isLoaded(p.pos())) return;
        if (!(level.getBlockEntity(p.pos()) instanceof MonitorBlockEntity m) || !m.isOrigin()) return;
        if (m.terminal == null) m.terminal = new Terminal(1, 1, m.isAdvanced());
        de.marcel1853.crazypc.block.MonitorSync.apply(m.terminal, p.term());
    }

    /** Für Bildschirme, die Dateien vom Computer laden (CrazyOS-Desktop). */
    public interface FileReceiver {
        void receiveFile(FsResponsePayload payload);
    }
}
