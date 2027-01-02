package de.marcel1853.crazypc.core.init;

import de.marcel1853.crazypc.box.BoxBlock;
import de.marcel1853.crazypc.box.BoxKind;
import de.marcel1853.crazypc.box.PanelBoxBlock;
import de.marcel1853.crazypc.box.StackBoxBlock;
import de.marcel1853.crazypc.block.PumpBlock;
import de.marcel1853.crazypc.block.RadiatorBlock;
import de.marcel1853.crazypc.block.ServerRackBlock;
import de.marcel1853.crazypc.conduit.ConduitBlock;
import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.block.ComputerBlock;
import de.marcel1853.crazypc.block.CreativeEnergyBlock;
import de.marcel1853.crazypc.block.DiskDriveBlock;
import de.marcel1853.crazypc.block.KeyboardBlock;
import de.marcel1853.crazypc.block.MonitorBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import de.marcel1853.crazypc.enet.MastPartBlock;
import de.marcel1853.crazypc.enet.RadioBlock;
import de.marcel1853.crazypc.enet.RadioKind;

public final class ModBlocks {
    private ModBlocks() {
    }

    public static final de.marcel1853.crazypc.port.PortBlocks BLOCKS = new de.marcel1853.crazypc.port.PortBlocks(CrazyPC.MODID);

    private static BlockBehaviour.Properties machine(BlockBehaviour.Properties p) {
        return p.mapColor(MapColor.STONE).strength(2.0f, 6.0f).sound(SoundType.METAL).requiresCorrectToolForDrops()
                .noOcclusion(); // 3D-Modelle füllen den Block nicht ganz aus
    }

    public static final DeferredBlock<ComputerBlock> COMPUTER =
            BLOCKS.registerBlock("computer", p -> new ComputerBlock(p, ComputerBlock.Kind.AIO), ModBlocks::machine);
    public static final DeferredBlock<ComputerBlock> ADVANCED_COMPUTER =
            BLOCKS.registerBlock("advanced_computer", p -> new ComputerBlock(p, ComputerBlock.Kind.ADVANCED), ModBlocks::machine);
    /** Fertig bestückt mit Kreativ-Bauteilen, braucht keinen Strom. */
    public static final DeferredBlock<ComputerBlock> CREATIVE_COMPUTER =
            BLOCKS.registerBlock("creative_computer", p -> new ComputerBlock(p, ComputerBlock.Kind.CREATIVE),
                    p -> p.mapColor(MapColor.COLOR_PURPLE).strength(-1.0f, 3600000.0f).sound(SoundType.METAL).noLootTable().noOcclusion());
    public static final DeferredBlock<ComputerBlock> TOWER =
            BLOCKS.registerBlock("tower", p -> new ComputerBlock(p, ComputerBlock.Kind.TOWER), ModBlocks::machine);
    public static final DeferredBlock<de.marcel1853.crazypc.robot.RobotBlock> ROBOT =
            BLOCKS.registerBlock("robot", de.marcel1853.crazypc.robot.RobotBlock::new, ModBlocks::machine);
    public static final DeferredBlock<MonitorBlock> MONITOR =
            BLOCKS.registerBlock("monitor", p -> new MonitorBlock(p, false), ModBlocks::machine);
    public static final DeferredBlock<MonitorBlock> ADVANCED_MONITOR =
            BLOCKS.registerBlock("advanced_monitor", p -> new MonitorBlock(p, true), ModBlocks::machine);
    /** Erweiterbare Monitore: wachsen mit Nachbarn gleicher Art zu einem großen Bildschirm zusammen. */
    public static final DeferredBlock<MonitorBlock> EXPANDABLE_MONITOR =
            BLOCKS.registerBlock("expandable_monitor", p -> new MonitorBlock(p, false, true), ModBlocks::machine);
    public static final DeferredBlock<MonitorBlock> ADVANCED_EXPANDABLE_MONITOR =
            BLOCKS.registerBlock("advanced_expandable_monitor", p -> new MonitorBlock(p, true, true), ModBlocks::machine);
    public static final DeferredBlock<KeyboardBlock> KEYBOARD =
            BLOCKS.registerBlock("keyboard", KeyboardBlock::new, p -> p.mapColor(MapColor.STONE).strength(0.8f).sound(SoundType.STONE).noOcclusion());
    public static final DeferredBlock<DiskDriveBlock> DISK_DRIVE =
            BLOCKS.registerBlock("disk_drive", DiskDriveBlock::new, ModBlocks::machine);
    public static final DeferredBlock<de.marcel1853.crazypc.block.MultiDriveBlock> FLOPPY_ARRAY =
            BLOCKS.registerBlock("floppy_array", p -> new de.marcel1853.crazypc.block.MultiDriveBlock(p,
                    de.marcel1853.crazypc.block.MultiDriveBlock.Kind.ARRAY), ModBlocks::machine);
    public static final DeferredBlock<de.marcel1853.crazypc.block.MultiDriveBlock> USB_HUB =
            BLOCKS.registerBlock("usb_hub", p -> new de.marcel1853.crazypc.block.MultiDriveBlock(p,
                    de.marcel1853.crazypc.block.MultiDriveBlock.Kind.HUB), ModBlocks::machine);
    public static final DeferredBlock<BoxBlock> SPEAKER =
            BLOCKS.registerBlock("speaker", p -> new BoxBlock(p, BoxKind.SPEAKER), ModBlocks::machine);
    public static final DeferredBlock<BoxBlock> SUBWOOFER =
            BLOCKS.registerBlock("subwoofer", p -> new BoxBlock(p, BoxKind.SUBWOOFER), ModBlocks::machine);
    public static final DeferredBlock<BoxBlock> SHELF_SPEAKER = BLOCKS.registerBlock("shelf_speaker", p -> new BoxBlock(p, BoxKind.SHELF), ModBlocks::machine);
    public static final DeferredBlock<BoxBlock> STUDIO_MONITOR = BLOCKS.registerBlock("studio_monitor", p -> new BoxBlock(p, BoxKind.STUDIO), ModBlocks::machine);
    public static final DeferredBlock<PanelBoxBlock> PANEL_SPEAKER = BLOCKS.registerBlock("panel_speaker", PanelBoxBlock::new, ModBlocks::machine);
    public static final DeferredBlock<StackBoxBlock> SOUNDBAR = BLOCKS.registerBlock("soundbar", p -> new StackBoxBlock(p, BoxKind.SOUNDBAR), ModBlocks::machine);
    public static final DeferredBlock<BoxBlock> GUITAR_AMP = BLOCKS.registerBlock("guitar_amp", p -> new BoxBlock(p, BoxKind.AMP), ModBlocks::machine);
    public static final DeferredBlock<BoxBlock> HORN_SPEAKER = BLOCKS.registerBlock("horn_speaker", p -> new BoxBlock(p, BoxKind.HORN), ModBlocks::machine);
    public static final DeferredBlock<StackBoxBlock> TOWER_SPEAKER = BLOCKS.registerBlock("tower_speaker", p -> new StackBoxBlock(p, BoxKind.TOWER), ModBlocks::machine);
    public static final DeferredBlock<StackBoxBlock> LINE_ARRAY = BLOCKS.registerBlock("line_array", p -> new StackBoxBlock(p, BoxKind.ARRAY), ModBlocks::machine);
    public static final DeferredBlock<StackBoxBlock> STAGE_SPEAKER = BLOCKS.registerBlock("stage_speaker", p -> new StackBoxBlock(p, BoxKind.STAGE), ModBlocks::machine);
    public static final DeferredBlock<StackBoxBlock> STAGE_SUBWOOFER = BLOCKS.registerBlock("stage_subwoofer", p -> new StackBoxBlock(p, BoxKind.STAGE_SUB), ModBlocks::machine);
    public static final DeferredBlock<CreativeEnergyBlock> CREATIVE_ENERGY =
            BLOCKS.registerBlock("creative_energy", CreativeEnergyBlock::new,
                    p -> p.mapColor(MapColor.COLOR_PURPLE).strength(-1.0f, 3600000.0f).sound(SoundType.METAL).noLootTable().noOcclusion());
    public static final DeferredBlock<de.marcel1853.crazypc.block.ServerConsoleBlock> SERVER_CONSOLE =
            BLOCKS.registerBlock("server_console", p -> new de.marcel1853.crazypc.block.ServerConsoleBlock(p, false), ModBlocks::machine);
    public static final DeferredBlock<de.marcel1853.crazypc.block.ServerConsoleBlock> HOLO_CONSOLE =
            BLOCKS.registerBlock("holo_console", p -> new de.marcel1853.crazypc.block.ServerConsoleBlock(p, true), p -> machine(p).lightLevel(s -> 7));
    public static final DeferredBlock<de.marcel1853.crazypc.music.MusicRadioBlock> RADIO =
            BLOCKS.registerBlock("radio", de.marcel1853.crazypc.music.MusicRadioBlock::new,
                    p -> machine(p).lightLevel(s -> s.getValue(de.marcel1853.crazypc.music.MusicRadioBlock.LIT) ? 5 : 0));
    public static final DeferredBlock<ServerRackBlock> SERVER_RACK =
            BLOCKS.registerBlock("server_rack", ServerRackBlock::new, ModBlocks::machine);
    public static final DeferredBlock<PumpBlock> PUMP =
            BLOCKS.registerBlock("pump", PumpBlock::new, ModBlocks::machine);
    public static final DeferredBlock<RadiatorBlock> RADIATOR =
            BLOCKS.registerBlock("radiator", RadiatorBlock::new, ModBlocks::machine);
    public static final DeferredBlock<de.marcel1853.crazypc.block.StorageBlock> TANK =
            BLOCKS.registerBlock("tank", p -> new de.marcel1853.crazypc.block.StorageBlock(p,
                    de.marcel1853.crazypc.block.StorageBlock.Kind.TANK), p -> machine(p).sound(SoundType.GLASS));
    public static final DeferredBlock<de.marcel1853.crazypc.block.StorageBlock> POWER_CELL =
            BLOCKS.registerBlock("power_cell", p -> new de.marcel1853.crazypc.block.StorageBlock(p,
                    de.marcel1853.crazypc.block.StorageBlock.Kind.POWER_CELL), ModBlocks::machine);
    // Ender-Netz (Funk)
    public static final DeferredBlock<RadioBlock> RADIO_MODEM =
            BLOCKS.registerBlock("radio_modem", p -> new RadioBlock(p, RadioKind.MODEM), ModBlocks::machine);
    public static final DeferredBlock<RadioBlock> RADIO_ANTENNA =
            BLOCKS.registerBlock("radio_antenna", p -> new RadioBlock(p, RadioKind.ANTENNA), ModBlocks::machine);
    public static final DeferredBlock<RadioBlock> RADIO_MAST =
            BLOCKS.registerBlock("radio_mast", p -> new RadioBlock(p, RadioKind.MAST), p -> machine(p).strength(3.0f, 8.0f));
    public static final DeferredBlock<MastPartBlock> RADIO_MAST_SEGMENT =
            BLOCKS.registerBlock("radio_mast_segment", p -> new MastPartBlock(p, false), ModBlocks::machine);
    public static final DeferredBlock<MastPartBlock> RADIO_MAST_TOP =
            BLOCKS.registerBlock("radio_mast_top", p -> new MastPartBlock(p, true), p -> machine(p).lightLevel(s -> 6));
    public static final DeferredBlock<RadioBlock> ENDER_TRANSMITTER =
            BLOCKS.registerBlock("ender_transmitter", p -> new RadioBlock(p, RadioKind.ENDER),
                    p -> machine(p).mapColor(MapColor.COLOR_BLACK).strength(25.0f, 1200.0f).sound(SoundType.STONE)
                            .lightLevel(s -> s.getValue(RadioBlock.ON) ? 9 : 2));
    // Netzwerkgeräte (dasselbe Item passt auch als Einschub ins Server-Rack)
    public static final DeferredBlock<de.marcel1853.crazypc.netdev.NetDeviceBlock> NETWORK_SWITCH =
            BLOCKS.registerBlock("network_switch", p -> new de.marcel1853.crazypc.netdev.NetDeviceBlock(p, de.marcel1853.crazypc.netdev.NetDeviceKind.SWITCH), ModBlocks::machine);
    public static final DeferredBlock<de.marcel1853.crazypc.netdev.NetDeviceBlock> NETWORK_ROUTER =
            BLOCKS.registerBlock("network_router", p -> new de.marcel1853.crazypc.netdev.NetDeviceBlock(p, de.marcel1853.crazypc.netdev.NetDeviceKind.ROUTER), ModBlocks::machine);
    public static final DeferredBlock<de.marcel1853.crazypc.netdev.NetDeviceBlock> NETWORK_BRIDGE =
            BLOCKS.registerBlock("network_bridge", p -> new de.marcel1853.crazypc.netdev.NetDeviceBlock(p, de.marcel1853.crazypc.netdev.NetDeviceKind.BRIDGE), ModBlocks::machine);
    public static final DeferredBlock<de.marcel1853.crazypc.netdev.NetDeviceBlock> NETWORK_STORAGE =
            BLOCKS.registerBlock("network_storage", p -> new de.marcel1853.crazypc.netdev.NetDeviceBlock(p, de.marcel1853.crazypc.netdev.NetDeviceKind.STORAGE), ModBlocks::machine);
    /** Adapter: Block auslesen und Redstone über das Netzwerkkabel. Trotz schlanker Form „fest“, damit Schilder darauf stehen bleiben. */
    public static final DeferredBlock<de.marcel1853.crazypc.world.AdapterBlock> ADAPTER = BLOCKS.registerBlock("adapter", de.marcel1853.crazypc.world.AdapterBlock::new, p -> machine(p).forceSolidOn());
    /** Solarpanel: bis 10 × 10 Panels bilden eine Anlage. */
    public static final DeferredBlock<de.marcel1853.crazypc.block.StorageBlock> SOLAR_PANEL =
            BLOCKS.registerBlock("solar_panel", p -> new de.marcel1853.crazypc.block.StorageBlock(p,
                    de.marcel1853.crazypc.block.StorageBlock.Kind.SOLAR), ModBlocks::machine);
    /** Kohlegenerator: verbrennt Brennstoff, erzeugt FE. */
    public static final DeferredBlock<de.marcel1853.crazypc.block.GeneratorBlock> GENERATOR =
            BLOCKS.registerBlock("generator", de.marcel1853.crazypc.block.GeneratorBlock::new,
                    p -> machine(p).lightLevel(s -> s.getValue(de.marcel1853.crazypc.block.GeneratorBlock.ON) ? 11 : 0));
    /** Strom aus der Umgebung: Wärme (am besten im Nether) und offene Leere (am besten im End). */
    public static final DeferredBlock<de.marcel1853.crazypc.block.AmbientGeneratorBlock> HEAT_GENERATOR = ambient("heat_generator", de.marcel1853.crazypc.block.AmbientGeneratorBlock.Kind.HEAT, 12);
    public static final DeferredBlock<de.marcel1853.crazypc.block.AmbientGeneratorBlock> VOID_GENERATOR = ambient("void_generator", de.marcel1853.crazypc.block.AmbientGeneratorBlock.Kind.VOID, 7);

    private static DeferredBlock<de.marcel1853.crazypc.block.AmbientGeneratorBlock> ambient(String name, de.marcel1853.crazypc.block.AmbientGeneratorBlock.Kind kind, int light) {
        return BLOCKS.registerBlock(name, p -> new de.marcel1853.crazypc.block.AmbientGeneratorBlock(p, kind),
                p -> machine(p).lightLevel(s -> s.getValue(de.marcel1853.crazypc.block.AmbientGeneratorBlock.ON) ? light : 0));
    }

    /** Chunk-Anker: nicht herstellbar, nur Beute im Datenbunker. */
    public static final DeferredBlock<de.marcel1853.crazypc.block.ChunkAnchorBlock> CHUNK_ANCHOR =
            BLOCKS.registerBlock("chunk_anchor", de.marcel1853.crazypc.block.ChunkAnchorBlock::new,
                    p -> machine(p).strength(20.0f, 1200.0f).lightLevel(s -> s.getValue(de.marcel1853.crazypc.block.ChunkAnchorBlock.ON) ? 10 : 2));
    /** Sicherheitsblock: regelt, wer die Geräte in seinem Netz benutzen darf. */
    // GPS-Bodenstation
    public static final DeferredBlock<de.marcel1853.crazypc.gps.GpsFoundationBlock> GPS_FOUNDATION =
            BLOCKS.registerBlock("gps_foundation", de.marcel1853.crazypc.gps.GpsFoundationBlock::new, p -> p.mapColor(MapColor.STONE).strength(2.0f, 6.0f).requiresCorrectToolForDrops().sound(SoundType.STONE));
    public static final DeferredBlock<de.marcel1853.crazypc.gps.GpsPortBlock> GPS_PORT =
            BLOCKS.registerBlock("gps_port", de.marcel1853.crazypc.gps.GpsPortBlock::new, ModBlocks::machine);
    public static final DeferredBlock<de.marcel1853.crazypc.gps.GpsPartBlock> GPS_CLOCK =
            BLOCKS.registerBlock("gps_clock", de.marcel1853.crazypc.gps.GpsPartBlock::new, ModBlocks::machine);
    public static final DeferredBlock<de.marcel1853.crazypc.gps.GpsPartBlock> GPS_AMPLIFIER =
            BLOCKS.registerBlock("gps_amplifier", de.marcel1853.crazypc.gps.GpsPartBlock::new, ModBlocks::machine);
    public static final DeferredBlock<de.marcel1853.crazypc.gps.GpsPartBlock> GPS_RAIL =
            BLOCKS.registerBlock("gps_rail", de.marcel1853.crazypc.gps.GpsPartBlock::new, ModBlocks::machine);
    public static final DeferredBlock<de.marcel1853.crazypc.gps.GpsMastBlock> GPS_MAST =
            BLOCKS.registerBlock("gps_mast", de.marcel1853.crazypc.gps.GpsMastBlock::new, ModBlocks::machine);
    public static final DeferredBlock<de.marcel1853.crazypc.gps.GpsConsoleBlock> GPS_CONSOLE =
            BLOCKS.registerBlock("gps_console", de.marcel1853.crazypc.gps.GpsConsoleBlock::new, ModBlocks::machine);
    public static final DeferredBlock<de.marcel1853.crazypc.gps.GpsHeadBlock> GPS_HEAD =
            BLOCKS.registerBlock("gps_head", de.marcel1853.crazypc.gps.GpsHeadBlock::new, ModBlocks::machine);
    public static final DeferredBlock<de.marcel1853.crazypc.gps.GpsSegmentBlock> GPS_SEGMENT =
            BLOCKS.registerBlock("gps_segment", de.marcel1853.crazypc.gps.GpsSegmentBlock::new, ModBlocks::machine);

    public static final DeferredBlock<de.marcel1853.crazypc.security.SecurityBlock> SECURITY_BLOCK =
            BLOCKS.registerBlock("security_block", de.marcel1853.crazypc.security.SecurityBlock::new,
                    p -> machine(p).strength(10.0f, 1200.0f).lightLevel(s -> s.getValue(de.marcel1853.crazypc.security.SecurityBlock.ON) ? 5 : 0));
    /** Chat-Gerät, Sensor-Station, Stromzähler und Spieler-Lager. */
    public static final DeferredBlock<de.marcel1853.crazypc.station.StationBlock> CHAT_STATION =
            BLOCKS.registerBlock("chat_station", p -> new de.marcel1853.crazypc.station.StationBlock(p, de.marcel1853.crazypc.station.ChatStation::new, false), ModBlocks::machine);
    public static final DeferredBlock<de.marcel1853.crazypc.station.StationBlock> SENSOR_STATION =
            BLOCKS.registerBlock("sensor_station", p -> new de.marcel1853.crazypc.station.StationBlock(p, de.marcel1853.crazypc.station.SensorStation::new, false), ModBlocks::machine);
    public static final DeferredBlock<de.marcel1853.crazypc.station.StationBlock> POWER_METER =
            BLOCKS.registerBlock("power_meter", p -> new de.marcel1853.crazypc.station.StationBlock(p, de.marcel1853.crazypc.station.PowerMeter::new, true), ModBlocks::machine);
    public static final DeferredBlock<de.marcel1853.crazypc.station.StationBlock> HOLO_TABLE =
            hologram("holo_table", p -> new de.marcel1853.crazypc.station.StationBlock(p, de.marcel1853.crazypc.holo.HologramBlockEntity::new, false)),
            HOLO_PROJECTOR = hologram("holo_projector", de.marcel1853.crazypc.holo.HoloProjectorBlock::new);

    private static DeferredBlock<de.marcel1853.crazypc.station.StationBlock> hologram(String id,
            java.util.function.Function<net.minecraft.world.level.block.state.BlockBehaviour.Properties, de.marcel1853.crazypc.station.StationBlock> make) {
        return BLOCKS.registerBlock(id, make,
                p -> machine(p).lightLevel(s -> s.getValue(de.marcel1853.crazypc.station.StationBlock.ON) ? 8 : 0));
    }

    public static final DeferredBlock<de.marcel1853.crazypc.station.StationBlock> SUIT_CHARGER =
            BLOCKS.registerBlock("suit_charger", de.marcel1853.crazypc.suit.SuitChargerBlock::new,
                    p -> machine(p).lightLevel(s -> s.getValue(de.marcel1853.crazypc.station.StationBlock.ON) ? 9 : 0));
    public static final DeferredBlock<de.marcel1853.crazypc.station.StationBlock> MICROPHONE =
            BLOCKS.registerBlock("microphone", p -> new de.marcel1853.crazypc.station.StationBlock(p, de.marcel1853.crazypc.microphone.MicrophoneBlockEntity::new, false), ModBlocks::machine);
    public static final DeferredBlock<de.marcel1853.crazypc.station.StationBlock> MICROPHONE_STAND =
            BLOCKS.registerBlock("microphone_stand", p -> new de.marcel1853.crazypc.microphone.MicStandBlock(p), ModBlocks::machine);
    public static final DeferredBlock<de.marcel1853.crazypc.station.StationBlock> EXPANSION_UNIT =
            BLOCKS.registerBlock("expansion_unit", p -> new de.marcel1853.crazypc.station.StationBlock(p, de.marcel1853.crazypc.expansion.ExpansionUnit::new, false), ModBlocks::machine);
    public static final DeferredBlock<de.marcel1853.crazypc.station.StationBlock> PLAYER_LOCKER =
            BLOCKS.registerBlock("player_locker", p -> new de.marcel1853.crazypc.station.StationBlock(p, de.marcel1853.crazypc.station.PlayerLocker::new, false), ModBlocks::machine);
    /** Drucker mit Fax und Scanner. */
    public static final DeferredBlock<de.marcel1853.crazypc.station.StationBlock> PRINTER =
            BLOCKS.registerBlock("printer", p -> new de.marcel1853.crazypc.station.StationBlock(p, de.marcel1853.crazypc.print.Printer::new, false), p -> machine(p));
    /** Telefon mit eigener Nummer. */
    public static final DeferredBlock<de.marcel1853.crazypc.station.StationBlock> PHONE =
            BLOCKS.registerBlock("phone", p -> new de.marcel1853.crazypc.station.StationBlock(p, de.marcel1853.crazypc.phone.Phone::new, false), p -> machine(p));
    /** Rechen-Beschleuniger. */
    public static final DeferredBlock<de.marcel1853.crazypc.station.StationBlock> ACCELERATOR =
            BLOCKS.registerBlock("accelerator", p -> new de.marcel1853.crazypc.station.StationBlock(p, de.marcel1853.crazypc.accel.Accelerator::new, false), p -> machine(p));

    /** Eisenbahn: Weiche, Gleismelder und Signal. */
    public static final DeferredBlock<de.marcel1853.crazypc.rail.RailSwitchBlock> RAIL_SWITCH = BLOCKS.registerBlock("rail_switch", de.marcel1853.crazypc.rail.RailSwitchBlock::new, ModBlocks::rail);
    public static final DeferredBlock<de.marcel1853.crazypc.rail.RailSensorBlock> RAIL_SENSOR = BLOCKS.registerBlock("rail_sensor", de.marcel1853.crazypc.rail.RailSensorBlock::new, ModBlocks::rail);
    public static final DeferredBlock<de.marcel1853.crazypc.rail.RailStopBlock> RAIL_STOP = BLOCKS.registerBlock("rail_stop", de.marcel1853.crazypc.rail.RailStopBlock::new, ModBlocks::rail);
    public static final DeferredBlock<de.marcel1853.crazypc.station.StationBlock> RAIL_SIGNAL =
            BLOCKS.registerBlock("rail_signal", p -> new de.marcel1853.crazypc.station.StationBlock(p, de.marcel1853.crazypc.rail.RailSignal::new, false), p -> machine(p).lightLevel(s -> 4));

    /** Bahnübergang und die unsichtbare Sperre unter seinem geschlossenen Balken. */
    public static final DeferredBlock<de.marcel1853.crazypc.rail.RailCrossingBlock> RAIL_CROSSING =
            BLOCKS.registerBlock("rail_crossing", de.marcel1853.crazypc.rail.RailCrossingBlock::new, p -> machine(p).lightLevel(s -> 4));
    public static final DeferredBlock<de.marcel1853.crazypc.rail.RailCrossingArmBlock> RAIL_CROSSING_ARM =
            BLOCKS.registerBlock("rail_crossing_arm", de.marcel1853.crazypc.rail.RailCrossingArmBlock::new, p -> p.strength(-1.0f, 3600000.0f).noOcclusion()
                    .noLootTable().randomTicks());

    /** Ticketautomat und Ticketschranke. */
    public static final DeferredBlock<de.marcel1853.crazypc.ticket.TicketMachineBlock> TICKET_MACHINE =
            BLOCKS.registerBlock("ticket_machine", de.marcel1853.crazypc.ticket.TicketMachineBlock::new, p -> machine(p).lightLevel(s -> s.getValue(de.marcel1853.crazypc.station.StationBlock.ON) ? 6 : 0));
    public static final DeferredBlock<de.marcel1853.crazypc.ticket.TicketGateBlock> TICKET_GATE =
            BLOCKS.registerBlock("ticket_gate", de.marcel1853.crazypc.ticket.TicketGateBlock::new, p -> machine(p).lightLevel(s -> 4));

    private static BlockBehaviour.Properties rail(BlockBehaviour.Properties p) {
        return p.noCollission().strength(0.7f).sound(SoundType.METAL);
    }

    /** Türschlösser: Kartenleser und Nummernpad, so schwer abzubauen wie der Sicherheitsblock. */
    public static final DeferredBlock<de.marcel1853.crazypc.door.DoorLockBlock> CARD_READER =
            BLOCKS.registerBlock("card_reader", p -> new de.marcel1853.crazypc.door.DoorLockBlock(p, de.marcel1853.crazypc.door.CardReader::new), p -> machine(p).strength(10.0f, 1200.0f));
    public static final DeferredBlock<de.marcel1853.crazypc.door.DoorLockBlock> KEYPAD =
            BLOCKS.registerBlock("keypad", p -> new de.marcel1853.crazypc.door.DoorLockBlock(p, de.marcel1853.crazypc.door.Keypad::new), p -> machine(p).strength(10.0f, 1200.0f));
    /** Leitungsbündel – wird nur über die Leitungs-Items gesetzt, hat kein eigenes Item. */
    public static final DeferredBlock<ConduitBlock> CONDUIT =
            BLOCKS.registerBlock("conduit", ConduitBlock::new,
                    p -> p.mapColor(MapColor.METAL).strength(0.6f).sound(SoundType.COPPER).noOcclusion().noLootTable().dynamicShape());
}
