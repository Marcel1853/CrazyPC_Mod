package de.marcel1853.crazypc.core.init;

import de.marcel1853.crazypc.machine.MachineUpgrade;
import de.marcel1853.crazypc.conduit.ConduitItem;
import de.marcel1853.crazypc.conduit.ConduitTypes;
import de.marcel1853.crazypc.item.ServerBladeItem;
import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.computer.PartKind;
import de.marcel1853.crazypc.item.Media;
import de.marcel1853.crazypc.item.ManualItem;
import de.marcel1853.crazypc.item.MediaItem;
import de.marcel1853.crazypc.item.PartItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

public final class ModItems {
    private ModItems() {
    }

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CrazyPC.MODID);

    /** Alle Computerteile, je PartKind ein Item (z. B. crazypc:cpu_1, crazypc:nvme). */
    public static final Map<PartKind, DeferredItem<PartItem>> PARTS = new EnumMap<>(PartKind.class);

    static {
        for (PartKind k : PartKind.values()) {
            PARTS.put(k, ITEMS.registerItem(k.name().toLowerCase(Locale.ROOT), p -> new PartItem(k, p),
                    p -> p.stacksTo(16).rarity(k.creative() ? Rarity.EPIC : k.tier >= 3 ? Rarity.RARE : k.tier == 2 ? Rarity.UNCOMMON : Rarity.COMMON)));
        }
    }

    /** Kühlflüssigkeit: in den Tank füllen; eine Pumpe daran kühlt stärker. */
    public static final DeferredItem<Item> COOLANT = ITEMS.registerItem("coolant", Item::new, p -> p.stacksTo(16));
    public static final DeferredItem<ManualItem> MANUAL = ITEMS.registerItem("manual", ManualItem::new, p -> p.stacksTo(1));
    public static final DeferredItem<MediaItem> FLOPPY_DISK = ITEMS.registerItem("floppy_disk", p -> new MediaItem(p, Media.FLOPPY), p -> p.stacksTo(1));
    public static final DeferredItem<MediaItem> USB_STICK_1 = ITEMS.registerItem("usb_stick_1", p -> new MediaItem(p, Media.USB_1), p -> p.stacksTo(1));
    public static final DeferredItem<MediaItem> USB_STICK_2 = ITEMS.registerItem("usb_stick_2", p -> new MediaItem(p, Media.USB_2), p -> p.stacksTo(1).rarity(Rarity.UNCOMMON));
    public static final DeferredItem<MediaItem> USB_STICK_3 = ITEMS.registerItem("usb_stick_3", p -> new MediaItem(p, Media.USB_3), p -> p.stacksTo(1).rarity(Rarity.RARE));
    public static final DeferredItem<Item> BROKEN_PART = ITEMS.registerSimpleItem("broken_part");
    /** Durchgebrannte Teile je Art; ein Prozessor wird zu {@link #BROKEN_PART}. */
    private static final Map<String, DeferredItem<Item>> BROKEN = new java.util.LinkedHashMap<>();

    static {
        for (String s : new String[]{"ram", "hdd", "ssd", "nvme", "gpu", "sound_card", "fan", "heatsink", "water_block"})
            BROKEN.put(s, ITEMS.registerSimpleItem("broken_" + s));
    }

    /** Was von einem Teil übrig bleibt, z. B. ram_2 → broken_ram. */
    public static Item broken(PartKind kind) {
        DeferredItem<Item> i = BROKEN.get(kind.luaName().replaceAll("_\\d$", ""));
        return i == null ? BROKEN_PART.get() : i.get();
    }

    public static final DeferredItem<de.marcel1853.crazypc.item.MonitorStandItem> MONITOR_STAND =
            ITEMS.registerItem("monitor_stand", de.marcel1853.crazypc.item.MonitorStandItem::new);

    public static final DeferredItem<BlockItem> COMPUTER = ITEMS.registerSimpleBlockItem(ModBlocks.COMPUTER);
    public static final DeferredItem<BlockItem> ADVANCED_COMPUTER = ITEMS.registerSimpleBlockItem(ModBlocks.ADVANCED_COMPUTER,
            p -> p.rarity(Rarity.UNCOMMON));
    public static final DeferredItem<BlockItem> CREATIVE_COMPUTER = ITEMS.registerSimpleBlockItem(ModBlocks.CREATIVE_COMPUTER,
            p -> p.rarity(Rarity.EPIC));
    public static final DeferredItem<BlockItem> TOWER = ITEMS.registerSimpleBlockItem(ModBlocks.TOWER);
    public static final DeferredItem<BlockItem> MONITOR = ITEMS.registerSimpleBlockItem(ModBlocks.MONITOR);
    public static final DeferredItem<BlockItem> ADVANCED_MONITOR = ITEMS.registerSimpleBlockItem(ModBlocks.ADVANCED_MONITOR);
    public static final DeferredItem<BlockItem> EXPANDABLE_MONITOR = ITEMS.registerSimpleBlockItem(ModBlocks.EXPANDABLE_MONITOR);
    public static final DeferredItem<BlockItem> ADVANCED_EXPANDABLE_MONITOR =
            ITEMS.registerSimpleBlockItem(ModBlocks.ADVANCED_EXPANDABLE_MONITOR);
    public static final DeferredItem<BlockItem> KEYBOARD = ITEMS.registerSimpleBlockItem(ModBlocks.KEYBOARD);
    public static final DeferredItem<BlockItem> DISK_DRIVE = ITEMS.registerSimpleBlockItem(ModBlocks.DISK_DRIVE);
    public static final DeferredItem<BlockItem> FLOPPY_ARRAY = ITEMS.registerSimpleBlockItem(ModBlocks.FLOPPY_ARRAY,
            p -> p.rarity(Rarity.UNCOMMON));
    public static final DeferredItem<BlockItem> USB_HUB = ITEMS.registerSimpleBlockItem(ModBlocks.USB_HUB,
            p -> p.rarity(Rarity.UNCOMMON));
    public static final DeferredItem<BlockItem> SPEAKER = ITEMS.registerSimpleBlockItem(ModBlocks.SPEAKER);
    public static final DeferredItem<BlockItem> SUBWOOFER = ITEMS.registerSimpleBlockItem(ModBlocks.SUBWOOFER);
    public static final DeferredItem<BlockItem> SHELF_SPEAKER = ITEMS.registerSimpleBlockItem(ModBlocks.SHELF_SPEAKER);
    public static final DeferredItem<BlockItem> STUDIO_MONITOR = ITEMS.registerSimpleBlockItem(ModBlocks.STUDIO_MONITOR);
    public static final DeferredItem<BlockItem> PANEL_SPEAKER = ITEMS.registerSimpleBlockItem(ModBlocks.PANEL_SPEAKER);
    public static final DeferredItem<BlockItem> SOUNDBAR = ITEMS.registerSimpleBlockItem(ModBlocks.SOUNDBAR);
    public static final DeferredItem<BlockItem> GUITAR_AMP = ITEMS.registerSimpleBlockItem(ModBlocks.GUITAR_AMP);
    public static final DeferredItem<BlockItem> HORN_SPEAKER = ITEMS.registerSimpleBlockItem(ModBlocks.HORN_SPEAKER);
    public static final DeferredItem<BlockItem> TOWER_SPEAKER = ITEMS.registerSimpleBlockItem(ModBlocks.TOWER_SPEAKER);
    public static final DeferredItem<BlockItem> LINE_ARRAY = ITEMS.registerSimpleBlockItem(ModBlocks.LINE_ARRAY);
    public static final DeferredItem<BlockItem> STAGE_SPEAKER = ITEMS.registerSimpleBlockItem(ModBlocks.STAGE_SPEAKER);
    public static final DeferredItem<BlockItem> STAGE_SUBWOOFER = ITEMS.registerSimpleBlockItem(ModBlocks.STAGE_SUBWOOFER);
    public static final DeferredItem<BlockItem> SERVER_CONSOLE = ITEMS.registerSimpleBlockItem(ModBlocks.SERVER_CONSOLE);
    public static final DeferredItem<BlockItem> HOLO_CONSOLE = ITEMS.registerSimpleBlockItem(ModBlocks.HOLO_CONSOLE);
    public static final DeferredItem<BlockItem> RADIO = ITEMS.registerSimpleBlockItem(ModBlocks.RADIO);
    public static final DeferredItem<BlockItem> SERVER_RACK = ITEMS.registerSimpleBlockItem(ModBlocks.SERVER_RACK);
    /** Oberflächen-Sticks: Startseite, Schreibtisch, Kommandozentrale. */
    public static final java.util.List<DeferredItem<de.marcel1853.crazypc.item.InterfaceItem>> INTERFACE_STICKS = java.util.stream.IntStream.range(0, 3)
            .mapToObj(i -> ITEMS.registerItem("interface_stick_" + (i + 1), de.marcel1853.crazypc.item.InterfaceItem::new,
                    p -> p.stacksTo(1).rarity(i == 2 ? Rarity.RARE : i == 1 ? Rarity.UNCOMMON : Rarity.COMMON)
                            .component(ModComponents.INTERFACES.get(), 1 << i))).toList();
    /** Blaues Papier, nur darauf druckt der Drucker Baupläne; nimmt auch Bauwerke auf. */
    public static final DeferredItem<de.marcel1853.crazypc.plan.PlanPaperItem> PLAN_PAPER = ITEMS.registerItem("plan_paper", de.marcel1853.crazypc.plan.PlanPaperItem::new);
    /** Schaltet auf einem Computer die App „Baupläne“ frei. */
    public static final DeferredItem<de.marcel1853.crazypc.item.InterfaceItem> PLAN_STICK = ITEMS.registerItem("plan_stick", de.marcel1853.crazypc.item.InterfaceItem::new,
            p -> p.stacksTo(1).rarity(Rarity.EPIC).component(ModComponents.INTERFACES.get(), de.marcel1853.crazypc.computer.Interfaces.PLANS));
    public static final DeferredItem<ServerBladeItem> SERVER_BLADE = ITEMS.registerItem("server_blade", ServerBladeItem::new, p -> p.stacksTo(1));
    // Netzwerkgeräte: hinstellen oder ins Server-Rack stecken
    public static final DeferredItem<BlockItem> NETWORK_SWITCH = ITEMS.registerSimpleBlockItem(ModBlocks.NETWORK_SWITCH, p -> p.stacksTo(16));
    public static final DeferredItem<BlockItem> NETWORK_ROUTER = ITEMS.registerSimpleBlockItem(ModBlocks.NETWORK_ROUTER, p -> p.stacksTo(16));
    public static final DeferredItem<BlockItem> NETWORK_BRIDGE = ITEMS.registerSimpleBlockItem(ModBlocks.NETWORK_BRIDGE, p -> p.stacksTo(16));
    public static final DeferredItem<BlockItem> NETWORK_STORAGE = ITEMS.registerSimpleBlockItem(ModBlocks.NETWORK_STORAGE, p -> p.stacksTo(16));
    public static final DeferredItem<BlockItem> ADAPTER = ITEMS.registerSimpleBlockItem(ModBlocks.ADAPTER);
    public static final DeferredItem<BlockItem> PUMP = ITEMS.registerSimpleBlockItem(ModBlocks.PUMP);
    public static final DeferredItem<BlockItem> RADIATOR = ITEMS.registerSimpleBlockItem(ModBlocks.RADIATOR);
    public static final DeferredItem<BlockItem> TANK = ITEMS.registerSimpleBlockItem(ModBlocks.TANK);
    public static final DeferredItem<BlockItem> POWER_CELL = ITEMS.registerSimpleBlockItem(ModBlocks.POWER_CELL,
            p -> p.rarity(Rarity.UNCOMMON));

    public static final DeferredItem<BlockItem> RADIO_MODEM = ITEMS.registerSimpleBlockItem(ModBlocks.RADIO_MODEM);
    public static final DeferredItem<BlockItem> RADIO_ANTENNA = ITEMS.registerSimpleBlockItem(ModBlocks.RADIO_ANTENNA,
            p -> p.rarity(Rarity.UNCOMMON));
    public static final DeferredItem<BlockItem> RADIO_MAST = ITEMS.registerSimpleBlockItem(ModBlocks.RADIO_MAST,
            p -> p.rarity(Rarity.UNCOMMON));
    public static final DeferredItem<BlockItem> RADIO_MAST_SEGMENT = ITEMS.registerSimpleBlockItem(ModBlocks.RADIO_MAST_SEGMENT);
    public static final DeferredItem<BlockItem> RADIO_MAST_TOP = ITEMS.registerSimpleBlockItem(ModBlocks.RADIO_MAST_TOP,
            p -> p.rarity(Rarity.UNCOMMON));
    public static final DeferredItem<BlockItem> ENDER_TRANSMITTER = ITEMS.registerSimpleBlockItem(ModBlocks.ENDER_TRANSMITTER,
            p -> p.rarity(Rarity.EPIC));

    public static final DeferredItem<BlockItem> GENERATOR = ITEMS.registerSimpleBlockItem(ModBlocks.GENERATOR);
    public static final DeferredItem<BlockItem> HEAT_GENERATOR = ITEMS.registerSimpleBlockItem(ModBlocks.HEAT_GENERATOR);
    public static final DeferredItem<BlockItem> VOID_GENERATOR = ITEMS.registerSimpleBlockItem(ModBlocks.VOID_GENERATOR);
    public static final DeferredItem<BlockItem> SOLAR_PANEL = ITEMS.registerSimpleBlockItem(ModBlocks.SOLAR_PANEL);
    public static final DeferredItem<BlockItem> CHUNK_ANCHOR = ITEMS.registerSimpleBlockItem(ModBlocks.CHUNK_ANCHOR,
            p -> p.rarity(Rarity.EPIC));

    public static final DeferredItem<BlockItem> SECURITY_BLOCK = ITEMS.registerSimpleBlockItem(ModBlocks.SECURITY_BLOCK,
            p -> p.rarity(Rarity.UNCOMMON));

    public static final DeferredItem<BlockItem> GPS_FOUNDATION = ITEMS.registerSimpleBlockItem(ModBlocks.GPS_FOUNDATION);
    public static final DeferredItem<BlockItem> GPS_PORT = ITEMS.registerSimpleBlockItem(ModBlocks.GPS_PORT);
    public static final DeferredItem<BlockItem> GPS_CONSOLE = ITEMS.registerSimpleBlockItem(ModBlocks.GPS_CONSOLE);
    public static final DeferredItem<BlockItem> GPS_CLOCK = ITEMS.registerSimpleBlockItem(ModBlocks.GPS_CLOCK);
    public static final DeferredItem<BlockItem> GPS_AMPLIFIER = ITEMS.registerItem("gps_amplifier",
            p -> new de.marcel1853.crazypc.gps.GpsColumnItem(ModBlocks.GPS_AMPLIFIER.get(), p.useBlockDescriptionPrefix()));
    public static final DeferredItem<BlockItem> GPS_RAIL = ITEMS.registerItem("gps_rail",
            p -> new de.marcel1853.crazypc.gps.GpsColumnItem(ModBlocks.GPS_RAIL.get(), p.useBlockDescriptionPrefix()));
    public static final DeferredItem<BlockItem> GPS_MAST = ITEMS.registerSimpleBlockItem(ModBlocks.GPS_MAST);
    public static final DeferredItem<BlockItem> GPS_HEAD = ITEMS.registerSimpleBlockItem(ModBlocks.GPS_HEAD);
    public static final DeferredItem<BlockItem> GPS_SEGMENT = ITEMS.registerSimpleBlockItem(ModBlocks.GPS_SEGMENT);
    public static final DeferredItem<BlockItem> CHAT_STATION = ITEMS.registerSimpleBlockItem(ModBlocks.CHAT_STATION);
    public static final DeferredItem<BlockItem> SENSOR_STATION = ITEMS.registerSimpleBlockItem(ModBlocks.SENSOR_STATION);
    public static final DeferredItem<BlockItem> HOLO_TABLE = ITEMS.registerSimpleBlockItem(ModBlocks.HOLO_TABLE);
    public static final DeferredItem<BlockItem> HOLO_PROJECTOR = ITEMS.registerSimpleBlockItem(ModBlocks.HOLO_PROJECTOR);
    public static final DeferredItem<BlockItem> POWER_METER = ITEMS.registerSimpleBlockItem(ModBlocks.POWER_METER);
    public static final DeferredItem<BlockItem> MICROPHONE = ITEMS.registerSimpleBlockItem(ModBlocks.MICROPHONE);
    public static final DeferredItem<BlockItem> MICROPHONE_STAND = ITEMS.registerSimpleBlockItem(ModBlocks.MICROPHONE_STAND);
    public static final DeferredItem<BlockItem> EXPANSION_UNIT = ITEMS.registerSimpleBlockItem(ModBlocks.EXPANSION_UNIT);
    public static final DeferredItem<BlockItem> PLAYER_LOCKER = ITEMS.registerSimpleBlockItem(ModBlocks.PLAYER_LOCKER);

    public static final DeferredItem<BlockItem> PRINTER = ITEMS.registerSimpleBlockItem(ModBlocks.PRINTER);
    /** Ausdruck: Karte mit Bild und Text, für Rahmen oder direkt an die Wand. */
    public static final DeferredItem<de.marcel1853.crazypc.print.PrintoutItem> PRINTOUT = ITEMS.registerItem("printout", de.marcel1853.crazypc.print.PrintoutItem::new);
    /** Bauplan für ein Bauwerk, kommt aus dem Drucker. */
    public static final DeferredItem<de.marcel1853.crazypc.plan.BuildPlanItem> BUILDING_PLAN = ITEMS.registerItem("building_plan", de.marcel1853.crazypc.plan.BuildPlanItem::new);
    public static final DeferredItem<BlockItem> PHONE = ITEMS.registerSimpleBlockItem(ModBlocks.PHONE);
    public static final DeferredItem<BlockItem> ACCELERATOR = ITEMS.registerSimpleBlockItem(ModBlocks.ACCELERATOR);
    public static final DeferredItem<BlockItem> RAIL_SWITCH = ITEMS.registerSimpleBlockItem(ModBlocks.RAIL_SWITCH);
    public static final DeferredItem<BlockItem> RAIL_SENSOR = ITEMS.registerSimpleBlockItem(ModBlocks.RAIL_SENSOR);
    public static final DeferredItem<BlockItem> RAIL_STOP = ITEMS.registerSimpleBlockItem(ModBlocks.RAIL_STOP);
    public static final DeferredItem<BlockItem> RAIL_SIGNAL = ITEMS.registerSimpleBlockItem(ModBlocks.RAIL_SIGNAL);
    public static final DeferredItem<BlockItem> RAIL_CROSSING = ITEMS.registerSimpleBlockItem(ModBlocks.RAIL_CROSSING);
    public static final DeferredItem<BlockItem> TICKET_MACHINE = ITEMS.registerSimpleBlockItem(ModBlocks.TICKET_MACHINE);
    public static final DeferredItem<BlockItem> TICKET_GATE = ITEMS.registerSimpleBlockItem(ModBlocks.TICKET_GATE);
    /** Fahrscheine druckt nur der Ticketautomat. */
    public static final DeferredItem<de.marcel1853.crazypc.ticket.TicketItem> TICKET_SINGLE = ITEMS.registerItem("ticket_single", de.marcel1853.crazypc.ticket.TicketItem::new, p -> p);
    public static final DeferredItem<de.marcel1853.crazypc.ticket.TicketItem> TICKET_DAY = ITEMS.registerItem("ticket_day", de.marcel1853.crazypc.ticket.TicketItem::new, p -> p);
    public static final DeferredItem<BlockItem> SUIT_CHARGER = ITEMS.registerSimpleBlockItem(ModBlocks.SUIT_CHARGER);
    /** Technik-Rüstung mit zwei Helmen zur Auswahl. */
    public static final DeferredItem<de.marcel1853.crazypc.suit.SuitItem> VISOR_HELMET = suit("visor_helmet", net.minecraft.world.item.equipment.ArmorType.HELMET, false);
    public static final DeferredItem<de.marcel1853.crazypc.suit.SuitItem> SCREEN_HELMET = suit("screen_helmet", net.minecraft.world.item.equipment.ArmorType.HELMET, true);
    public static final DeferredItem<de.marcel1853.crazypc.suit.SuitItem> SUIT_CHESTPLATE = suit("suit_chestplate", net.minecraft.world.item.equipment.ArmorType.CHESTPLATE, false);
    public static final DeferredItem<de.marcel1853.crazypc.suit.SuitItem> SUIT_LEGGINGS = suit("suit_leggings", net.minecraft.world.item.equipment.ArmorType.LEGGINGS, false);
    public static final DeferredItem<de.marcel1853.crazypc.suit.SuitItem> SUIT_BOOTS = suit("suit_boots", net.minecraft.world.item.equipment.ArmorType.BOOTS, false);

    /** Module der Rüstung; die Elytra kommt aus Minecraft. */
    public static final java.util.Map<de.marcel1853.crazypc.suit.SuitModule, DeferredItem<de.marcel1853.crazypc.suit.SuitModuleItem>> SUIT_MODULES = suitModules();

    private static java.util.Map<de.marcel1853.crazypc.suit.SuitModule, DeferredItem<de.marcel1853.crazypc.suit.SuitModuleItem>> suitModules() {
        var all = new java.util.EnumMap<de.marcel1853.crazypc.suit.SuitModule, DeferredItem<de.marcel1853.crazypc.suit.SuitModuleItem>>(de.marcel1853.crazypc.suit.SuitModule.class);
        for (var m : de.marcel1853.crazypc.suit.SuitModule.ALL)
            if (m != de.marcel1853.crazypc.suit.SuitModule.GLIDER) all.put(m, ITEMS.registerItem("suit_" + m.id, p -> new de.marcel1853.crazypc.suit.SuitModuleItem(p, m), p -> p.stacksTo(1)));
        return all;
    }

    private static DeferredItem<de.marcel1853.crazypc.suit.SuitItem> suit(String name, net.minecraft.world.item.equipment.ArmorType type, boolean screen) {
        return ITEMS.registerItem(name, p -> new de.marcel1853.crazypc.suit.SuitItem(p, type.getSlot(), screen), p -> de.marcel1853.crazypc.suit.Suit.properties(p, type));
    }

    /** Tablet: Bildschirm eines gekoppelten Computers für unterwegs. */
    public static final DeferredItem<de.marcel1853.crazypc.tablet.TabletItem> TABLET = ITEMS.registerItem("tablet", de.marcel1853.crazypc.tablet.TabletItem::new, p -> p.stacksTo(1));
    public static final DeferredItem<de.marcel1853.crazypc.keyboard.WirelessKeyboardItem> WIRELESS_KEYBOARD =
            ITEMS.registerItem("wireless_keyboard", de.marcel1853.crazypc.keyboard.WirelessKeyboardItem::new, p -> p.stacksTo(1));
    public static final DeferredItem<BlockItem> CARD_READER = ITEMS.registerSimpleBlockItem(ModBlocks.CARD_READER);
    public static final DeferredItem<BlockItem> KEYPAD = ITEMS.registerSimpleBlockItem(ModBlocks.KEYPAD);
    public static final DeferredItem<de.marcel1853.crazypc.door.KeycardItem> KEYCARD = ITEMS.registerItem("keycard", de.marcel1853.crazypc.door.KeycardItem::new, p -> p.stacksTo(16));
    public static final DeferredItem<BlockItem> ROBOT = ITEMS.registerSimpleBlockItem(ModBlocks.ROBOT, p -> p.rarity(Rarity.UNCOMMON));
    public static final DeferredItem<de.marcel1853.crazypc.robot.RobotModuleItem> ROBOT_BATTERY = ITEMS.registerItem("robot_battery",
            p -> new de.marcel1853.crazypc.robot.RobotModuleItem(p, de.marcel1853.crazypc.robot.RobotModule.BATTERY), p -> p.stacksTo(16));
    public static final DeferredItem<de.marcel1853.crazypc.robot.RobotModuleItem> ROBOT_RADIO = ITEMS.registerItem("robot_radio",
            p -> new de.marcel1853.crazypc.robot.RobotModuleItem(p, de.marcel1853.crazypc.robot.RobotModule.RADIO), p -> p.stacksTo(16));
    public static final DeferredItem<de.marcel1853.crazypc.robot.RobotModuleItem> ROBOT_CHUNKS = ITEMS.registerItem("robot_chunks",
            p -> new de.marcel1853.crazypc.robot.RobotModuleItem(p, de.marcel1853.crazypc.robot.RobotModule.CHUNKS), p -> p.stacksTo(16));
    public static final DeferredItem<de.marcel1853.crazypc.robot.RobotModuleItem> ROBOT_SENSOR = ITEMS.registerItem("robot_sensor",
            p -> new de.marcel1853.crazypc.robot.RobotModuleItem(p, de.marcel1853.crazypc.robot.RobotModule.SENSOR), p -> p.stacksTo(16));
    /** Karte für den Sicherheitsblock, an einen Spieler gebunden. */
    public static final DeferredItem<de.marcel1853.crazypc.security.SecurityCardItem> SECURITY_CARD = ITEMS.registerItem("security_card", de.marcel1853.crazypc.security.SecurityCardItem::new, p -> p.stacksTo(16));
    public static final DeferredItem<de.marcel1853.crazypc.item.DimensionShardItem> DIMENSION_SHARD = ITEMS.registerItem("dimension_shard", de.marcel1853.crazypc.item.DimensionShardItem::new, p -> p);

    /** Schraubenschlüssel: Anschlüsse der Leitungen einstellen, Leitungen einzeln abbauen. */
    public static final DeferredItem<de.marcel1853.crazypc.conduit.WrenchItem> WRENCH =
            ITEMS.registerItem("wrench", de.marcel1853.crazypc.conduit.WrenchItem::new, p -> p.stacksTo(1));

    /** Fassade: verdeckt Leitungen mit dem Aussehen eines Blocks. */
    public static final DeferredItem<de.marcel1853.crazypc.conduit.FacadeItem> FACADE = ITEMS.registerItem("facade", de.marcel1853.crazypc.conduit.FacadeItem::new);

    /** Verbindet zwei Netzwerkkabel verschiedener Farbe an der Blockkante. */
    public static final DeferredItem<de.marcel1853.crazypc.conduit.AdapterItem> CABLE_ADAPTER =
            ITEMS.registerItem("cable_adapter", de.marcel1853.crazypc.conduit.AdapterItem::new);

    /** Upgrades für Leitungsanschlüsse: 4-, 16- und 64-fache Menge bei Items und Wasser, 1,5-, 2- und 3-faches Tempo beim Strom. */
    public static final java.util.List<DeferredItem<Item>> CONDUIT_UPGRADES = java.util.stream.IntStream.rangeClosed(1, 3)
            .mapToObj(i -> ITEMS.registerItem("conduit_upgrade_" + i, Item::new,
                    p -> p.stacksTo(16).rarity(i == 3 ? Rarity.RARE : i == 2 ? Rarity.UNCOMMON : Rarity.COMMON))).toList();

    /** Upgrades für Mahlwerk, Presse, Harzpresse, Montageautomat und Schmelzofen. */
    public static final Map<MachineUpgrade, DeferredItem<Item>> MACHINE_UPGRADES = new java.util.EnumMap<>(MachineUpgrade.class);

    static {
        for (MachineUpgrade u : MachineUpgrade.values()) {
            MACHINE_UPGRADES.put(u, ITEMS.registerItem(u.id, Item::new, p -> p.stacksTo(16).rarity(Rarity.UNCOMMON)));
        }
    }

    /** Mini-PC: steckt im Upgrade-Platz einer Item-Pipe und lässt Computer die Pipe steuern. */
    public static final DeferredItem<Item> PIPE_COMPUTER = ITEMS.registerItem("pipe_computer", Item::new, p -> p.stacksTo(16).rarity(Rarity.UNCOMMON));

    /** Leitungen: 0–15 Netzwerkkabel je Farbe, 16 Wasserleitung, 17 Stromkabel, 18 Items, 19 Redstone (siehe ConduitTypes). */
    public static final Map<Integer, DeferredItem<ConduitItem>> CONDUITS = new java.util.LinkedHashMap<>();

    static {
        for (int t : new int[]{16, 17, 18, 19, 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15}) {
            CONDUITS.put(t, ITEMS.registerItem(ConduitTypes.itemName(t), p -> new ConduitItem(p, t)));
        }
    }

    public static final DeferredItem<BlockItem> CREATIVE_ENERGY = ITEMS.registerSimpleBlockItem(ModBlocks.CREATIVE_ENERGY,
            p -> p.rarity(Rarity.EPIC));
}
