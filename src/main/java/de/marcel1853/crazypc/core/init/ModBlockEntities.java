package de.marcel1853.crazypc.core.init;

import de.marcel1853.crazypc.block.PumpBlockEntity;
import de.marcel1853.crazypc.block.ServerRackBlockEntity;
import de.marcel1853.crazypc.conduit.ConduitBlockEntity;
import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.block.CreativeEnergyBlockEntity;
import de.marcel1853.crazypc.block.DiskDriveBlockEntity;
import de.marcel1853.crazypc.block.MonitorBlockEntity;
import de.marcel1853.crazypc.block.SpeakerBlockEntity;
import de.marcel1853.crazypc.smelter.SmelterBlock;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    private ModBlockEntities() {
    }

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CrazyPC.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ComputerBlockEntity>> COMPUTER =
            BLOCK_ENTITIES.register("computer", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(ComputerBlockEntity::new,
                    ModBlocks.COMPUTER.get(), ModBlocks.ADVANCED_COMPUTER.get(), ModBlocks.TOWER.get(), ModBlocks.CREATIVE_COMPUTER.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<de.marcel1853.crazypc.robot.RobotBlockEntity>> ROBOT =
            BLOCK_ENTITIES.register("robot", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(de.marcel1853.crazypc.robot.RobotBlockEntity::new, ModBlocks.ROBOT.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MonitorBlockEntity>> MONITOR =
            BLOCK_ENTITIES.register("monitor", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(MonitorBlockEntity::new,
                    ModBlocks.MONITOR.get(), ModBlocks.ADVANCED_MONITOR.get(), ModBlocks.EXPANDABLE_MONITOR.get(),
                    ModBlocks.ADVANCED_EXPANDABLE_MONITOR.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DiskDriveBlockEntity>> DISK_DRIVE =
            BLOCK_ENTITIES.register("disk_drive", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(DiskDriveBlockEntity::new, ModBlocks.DISK_DRIVE.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<de.marcel1853.crazypc.block.MultiDriveBlockEntity>> MULTI_DRIVE =
            BLOCK_ENTITIES.register("multi_drive", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(de.marcel1853.crazypc.block.MultiDriveBlockEntity::new,
                    ModBlocks.FLOPPY_ARRAY.get(), ModBlocks.USB_HUB.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SpeakerBlockEntity>> SPEAKER =
            BLOCK_ENTITIES.register("speaker", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(SpeakerBlockEntity::new, ModBlocks.SPEAKER.get(),
                    ModBlocks.SHELF_SPEAKER.get(), ModBlocks.STUDIO_MONITOR.get(), ModBlocks.PANEL_SPEAKER.get(), ModBlocks.SOUNDBAR.get(), ModBlocks.GUITAR_AMP.get(), ModBlocks.HORN_SPEAKER.get(), ModBlocks.TOWER_SPEAKER.get(), ModBlocks.LINE_ARRAY.get(), ModBlocks.STAGE_SPEAKER.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<de.marcel1853.crazypc.block.SubwooferBlockEntity>> SUBWOOFER =
            BLOCK_ENTITIES.register("subwoofer", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(de.marcel1853.crazypc.block.SubwooferBlockEntity::new, ModBlocks.SUBWOOFER.get(), ModBlocks.STAGE_SUBWOOFER.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CreativeEnergyBlockEntity>> CREATIVE_ENERGY =
            BLOCK_ENTITIES.register("creative_energy", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(CreativeEnergyBlockEntity::new, ModBlocks.CREATIVE_ENERGY.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<de.marcel1853.crazypc.block.ServerConsoleBlockEntity>> SERVER_CONSOLE =
            BLOCK_ENTITIES.register("server_console", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(de.marcel1853.crazypc.block.ServerConsoleBlockEntity::new,
                    ModBlocks.SERVER_CONSOLE.get(), ModBlocks.HOLO_CONSOLE.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<de.marcel1853.crazypc.music.MusicRadioBlockEntity>> MUSIC_RADIO =
            BLOCK_ENTITIES.register("music_radio", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(de.marcel1853.crazypc.music.MusicRadioBlockEntity::new, ModBlocks.RADIO.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ServerRackBlockEntity>> SERVER_RACK =
            BLOCK_ENTITIES.register("server_rack", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(ServerRackBlockEntity::new, ModBlocks.SERVER_RACK.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<de.marcel1853.crazypc.netdev.NetDeviceBlockEntity>> NET_DEVICE =
            BLOCK_ENTITIES.register("net_device", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(de.marcel1853.crazypc.netdev.NetDeviceBlockEntity::new, ModBlocks.NETWORK_SWITCH.get(),
                    ModBlocks.NETWORK_ROUTER.get(), ModBlocks.NETWORK_BRIDGE.get(), ModBlocks.NETWORK_STORAGE.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<de.marcel1853.crazypc.world.AdapterBlockEntity>> ADAPTER =
            BLOCK_ENTITIES.register("adapter", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(de.marcel1853.crazypc.world.AdapterBlockEntity::new, ModBlocks.ADAPTER.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PumpBlockEntity>> PUMP =
            BLOCK_ENTITIES.register("pump", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(PumpBlockEntity::new, ModBlocks.PUMP.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<de.marcel1853.crazypc.block.TankBlockEntity>> TANK =
            BLOCK_ENTITIES.register("tank", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(de.marcel1853.crazypc.block.TankBlockEntity::new, ModBlocks.TANK.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<de.marcel1853.crazypc.block.PowerCellBlockEntity>> POWER_CELL =
            BLOCK_ENTITIES.register("power_cell", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(de.marcel1853.crazypc.block.PowerCellBlockEntity::new, ModBlocks.POWER_CELL.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<de.marcel1853.crazypc.enet.RadioBlockEntity>> RADIO =
            BLOCK_ENTITIES.register("radio", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(de.marcel1853.crazypc.enet.RadioBlockEntity::new,
                    ModBlocks.RADIO_MODEM.get(), ModBlocks.RADIO_ANTENNA.get(), ModBlocks.RADIO_MAST.get(), ModBlocks.ENDER_TRANSMITTER.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<de.marcel1853.crazypc.block.SolarPanelBlockEntity>> SOLAR_PANEL =
            BLOCK_ENTITIES.register("solar_panel", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(de.marcel1853.crazypc.block.SolarPanelBlockEntity::new,
                    ModBlocks.SOLAR_PANEL.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<de.marcel1853.crazypc.block.AmbientGeneratorBlockEntity>> AMBIENT_GENERATOR =
            BLOCK_ENTITIES.register("ambient_generator", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(de.marcel1853.crazypc.block.AmbientGeneratorBlockEntity::new,
                    ModBlocks.HEAT_GENERATOR.get(), ModBlocks.VOID_GENERATOR.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<de.marcel1853.crazypc.block.GeneratorBlockEntity>> GENERATOR =
            BLOCK_ENTITIES.register("generator", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(de.marcel1853.crazypc.block.GeneratorBlockEntity::new,
                    ModBlocks.GENERATOR.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<de.marcel1853.crazypc.machine.MachineBlockEntity>> MACHINE =
            BLOCK_ENTITIES.register("machine", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(de.marcel1853.crazypc.machine.MachineBlockEntity::new,
                    ModResources.MACHINES.values().stream().map(DeferredBlock::get).toArray(Block[]::new)));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<de.marcel1853.crazypc.smelter.SmelterBlockEntity>> SMELTER =
            BLOCK_ENTITIES.register("smelter", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(de.marcel1853.crazypc.smelter.SmelterBlockEntity::new, ModResources.smelterBlocks(SmelterBlock.Part.CORE)));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<de.marcel1853.crazypc.smelter.SmelterPort>> SMELTER_PORT =
            BLOCK_ENTITIES.register("smelter_port", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(de.marcel1853.crazypc.smelter.SmelterPort::new, ModResources.smelterBlocks(SmelterBlock.Part.PORT)));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<de.marcel1853.crazypc.block.ChunkAnchorBlockEntity>> CHUNK_ANCHOR =
            BLOCK_ENTITIES.register("chunk_anchor", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(de.marcel1853.crazypc.block.ChunkAnchorBlockEntity::new,
                    ModBlocks.CHUNK_ANCHOR.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<de.marcel1853.crazypc.gps.GpsConsoleBlockEntity>> GPS_CONSOLE =
            BLOCK_ENTITIES.register("gps_console", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(de.marcel1853.crazypc.gps.GpsConsoleBlockEntity::new, ModBlocks.GPS_CONSOLE.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<de.marcel1853.crazypc.gps.GpsPortBlockEntity>> GPS_PORT =
            BLOCK_ENTITIES.register("gps_port", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(de.marcel1853.crazypc.gps.GpsPortBlockEntity::new, ModBlocks.GPS_PORT.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<de.marcel1853.crazypc.gps.GpsHeadBlockEntity>> GPS_HEAD =
            BLOCK_ENTITIES.register("gps_head", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(de.marcel1853.crazypc.gps.GpsHeadBlockEntity::new, ModBlocks.GPS_HEAD.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<de.marcel1853.crazypc.security.SecurityBlockEntity>> SECURITY =
            BLOCK_ENTITIES.register("security_block", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(de.marcel1853.crazypc.security.SecurityBlockEntity::new,
                    ModBlocks.SECURITY_BLOCK.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<de.marcel1853.crazypc.station.ChatStation>> CHAT_STATION =
            BLOCK_ENTITIES.register("chat_station", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(de.marcel1853.crazypc.station.ChatStation::new, ModBlocks.CHAT_STATION.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<de.marcel1853.crazypc.station.SensorStation>> SENSOR_STATION =
            BLOCK_ENTITIES.register("sensor_station", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(de.marcel1853.crazypc.station.SensorStation::new, ModBlocks.SENSOR_STATION.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<de.marcel1853.crazypc.holo.HologramBlockEntity>> HOLOGRAM =
            BLOCK_ENTITIES.register("hologram", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(de.marcel1853.crazypc.holo.HologramBlockEntity::new, ModBlocks.HOLO_TABLE.get(), ModBlocks.HOLO_PROJECTOR.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<de.marcel1853.crazypc.station.PowerMeter>> POWER_METER =
            BLOCK_ENTITIES.register("power_meter", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(de.marcel1853.crazypc.station.PowerMeter::new, ModBlocks.POWER_METER.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<de.marcel1853.crazypc.suit.SuitCharger>> SUIT_CHARGER =
            BLOCK_ENTITIES.register("suit_charger", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(de.marcel1853.crazypc.suit.SuitCharger::new, ModBlocks.SUIT_CHARGER.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<de.marcel1853.crazypc.microphone.MicrophoneBlockEntity>> MICROPHONE =
            BLOCK_ENTITIES.register("microphone", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(de.marcel1853.crazypc.microphone.MicrophoneBlockEntity::new, ModBlocks.MICROPHONE.get(), ModBlocks.MICROPHONE_STAND.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<de.marcel1853.crazypc.expansion.ExpansionUnit>> EXPANSION_UNIT =
            BLOCK_ENTITIES.register("expansion_unit", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(de.marcel1853.crazypc.expansion.ExpansionUnit::new, ModBlocks.EXPANSION_UNIT.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<de.marcel1853.crazypc.station.PlayerLocker>> PLAYER_LOCKER =
            BLOCK_ENTITIES.register("player_locker", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(de.marcel1853.crazypc.station.PlayerLocker::new, ModBlocks.PLAYER_LOCKER.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<de.marcel1853.crazypc.print.Printer>> PRINTER =
            BLOCK_ENTITIES.register("printer", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(de.marcel1853.crazypc.print.Printer::new, ModBlocks.PRINTER.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<de.marcel1853.crazypc.phone.Phone>> PHONE =
            BLOCK_ENTITIES.register("phone", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(de.marcel1853.crazypc.phone.Phone::new, ModBlocks.PHONE.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<de.marcel1853.crazypc.accel.Accelerator>> ACCELERATOR =
            BLOCK_ENTITIES.register("accelerator", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(de.marcel1853.crazypc.accel.Accelerator::new, ModBlocks.ACCELERATOR.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<de.marcel1853.crazypc.rail.RailSwitch>> RAIL_SWITCH =
            BLOCK_ENTITIES.register("rail_switch", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(de.marcel1853.crazypc.rail.RailSwitch::new, ModBlocks.RAIL_SWITCH.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<de.marcel1853.crazypc.rail.RailSensor>> RAIL_SENSOR =
            BLOCK_ENTITIES.register("rail_sensor", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(de.marcel1853.crazypc.rail.RailSensor::new, ModBlocks.RAIL_SENSOR.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<de.marcel1853.crazypc.rail.RailStop>> RAIL_STOP =
            BLOCK_ENTITIES.register("rail_stop", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(de.marcel1853.crazypc.rail.RailStop::new, ModBlocks.RAIL_STOP.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<de.marcel1853.crazypc.rail.RailSignal>> RAIL_SIGNAL =
            BLOCK_ENTITIES.register("rail_signal", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(de.marcel1853.crazypc.rail.RailSignal::new, ModBlocks.RAIL_SIGNAL.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<de.marcel1853.crazypc.rail.RailCrossing>> RAIL_CROSSING =
            BLOCK_ENTITIES.register("rail_crossing", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(de.marcel1853.crazypc.rail.RailCrossing::new, ModBlocks.RAIL_CROSSING.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<de.marcel1853.crazypc.ticket.TicketMachine>> TICKET_MACHINE =
            BLOCK_ENTITIES.register("ticket_machine", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(de.marcel1853.crazypc.ticket.TicketMachine::new, ModBlocks.TICKET_MACHINE.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<de.marcel1853.crazypc.ticket.TicketGate>> TICKET_GATE =
            BLOCK_ENTITIES.register("ticket_gate", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(de.marcel1853.crazypc.ticket.TicketGate::new, ModBlocks.TICKET_GATE.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<de.marcel1853.crazypc.door.CardReader>> CARD_READER =
            BLOCK_ENTITIES.register("card_reader", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(de.marcel1853.crazypc.door.CardReader::new, ModBlocks.CARD_READER.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<de.marcel1853.crazypc.door.Keypad>> KEYPAD =
            BLOCK_ENTITIES.register("keypad", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(de.marcel1853.crazypc.door.Keypad::new, ModBlocks.KEYPAD.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ConduitBlockEntity>> CONDUIT =
            BLOCK_ENTITIES.register("conduit", () -> de.marcel1853.crazypc.port.PortUtil.blockEntity(ConduitBlockEntity::new, ModBlocks.CONDUIT.get()));
}
