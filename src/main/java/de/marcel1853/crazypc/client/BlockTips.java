package de.marcel1853.crazypc.client;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.Lang;
import de.marcel1853.crazypc.block.*;
import de.marcel1853.crazypc.enet.RadioKind;
import de.marcel1853.crazypc.machine.MachineBlockEntity;
import de.marcel1853.crazypc.machine.MachineKind;
import de.marcel1853.crazypc.smelter.SmelterTier;
import de.marcel1853.crazypc.music.MusicRadioBlockEntity;
import de.marcel1853.crazypc.netdev.NetDeviceBlockEntity;
import de.marcel1853.crazypc.netdev.NetDeviceKind;
import de.marcel1853.crazypc.security.SecurityBlockEntity;
import de.marcel1853.crazypc.station.PowerMeter;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.locale.Language;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Hinweise an der Maus: Strom-Werte der Blöcke und mit gehaltener Strg-Taste eine Kurzbeschreibung. */
final class BlockTips {
    private BlockTips() {
    }

    private static final int WIDTH = 210;
    private static final Map<String, List<Line>> POWER = new HashMap<>();

    /** Speicher, Eingang, Ausgang, Erzeugung und Verbrauch; 0 = steht nicht da. */
    private static void put(String id, int store, int in, int out, int make, Object use) {
        List<Line> l = new ArrayList<>();
        if (store > 0) l.add(line("store", store));
        if (make > 0) l.add(line("make", make));
        if (in > 0) l.add(line("in", in));
        if (out > 0) l.add(line("out", out));
        if (!use.equals("")) l.add(line("use", use));
        POWER.put(id, l);
    }

    /** Zahlen erst beim Anzeigen schreiben: Die Sprache steht beim Laden der Klasse noch nicht fest und kann wechseln. */
    private record Line(String key, Object value) {
        Component text() {
            Object v = value instanceof Integer n ? String.format(Lang.locale(), "%,d", n) : value;
            return Component.translatable("tooltip.crazypc.power_" + key, v).withStyle(ChatFormatting.GRAY);
        }
    }

    private static Line line(String key, Object value) {
        return new Line(key, value);
    }

    static {
        put("power_cell", PowerCellBlockEntity.CAPACITY, PowerCellBlockEntity.RATE, PowerCellBlockEntity.RATE, 0, "");
        put("solar_panel", SolarPanelBlockEntity.CAPACITY, 0, SolarPanelBlockEntity.OUTPUT, SolarPanelBlockEntity.PER_PANEL, "");
        put("generator", GeneratorBlockEntity.CAPACITY, 0, GeneratorBlockEntity.OUTPUT, GeneratorBlockEntity.RATE, "");
        for (String s : List.of("heat_generator", "void_generator"))
            put(s, AmbientGeneratorBlockEntity.CAPACITY, 0, AmbientGeneratorBlockEntity.OUTPUT, AmbientGeneratorBlockEntity.MAX_RATE, "");
        for (MachineKind k : MachineKind.values()) put(k.getSerializedName(), MachineBlockEntity.CAPACITY, MachineBlockEntity.INPUT, 0, 0, k.usage);
        for (SmelterTier t : SmelterTier.values()) if (!t.burns()) put("smelter_port_" + t.number(), SmelterTier.CAPACITY, SmelterTier.INPUT, 0, 0, t.use + "–" + t.rows * t.use);
        for (String s : List.of("computer", "advanced_computer", "tower")) put(s, ComputerBlockEntity.ENERGY_CAPACITY, 2_000, 0, 0, "");
        put("robot", de.marcel1853.crazypc.robot.RobotBlockEntity.CAPACITY, 2_000, 0, 0, "");
        put("robot_battery", de.marcel1853.crazypc.robot.RobotModule.BATTERY_ENERGY, 0, 0, 0, "");
        put("robot_radio", 0, 0, 0, 0, de.marcel1853.crazypc.robot.RobotRadio.USE);
        put("robot_chunks", 0, 0, 0, 0, de.marcel1853.crazypc.robot.RobotModule.CHUNKS_USE);
        put("server_rack", ServerRackBlockEntity.ENERGY_CAPACITY, 8_000, 0, 0, "");
        put("pump", PumpBlockEntity.ENERGY_CAPACITY, 1_000, 0, 0, PumpBlockEntity.FE_PER_TICK);
        put("server_console", ServerConsoleBlockEntity.CAPACITY, ServerConsoleBlockEntity.CAPACITY / 4, 0, 0, ServerConsoleBlockEntity.BASE_BASIC);
        put("holo_console", ServerConsoleBlockEntity.CAPACITY, ServerConsoleBlockEntity.CAPACITY / 4, 0, 0, ServerConsoleBlockEntity.BASE_HOLO);
        put("chunk_anchor", ChunkAnchorBlockEntity.CAPACITY, ChunkAnchorBlockEntity.CAPACITY / 20, 0, 0, "");
        POWER.get("chunk_anchor").add(line("chunk", ChunkAnchorBlockEntity.PER_CHUNK));
        put("gps_port", de.marcel1853.crazypc.gps.GpsPortBlockEntity.CAPACITY, de.marcel1853.crazypc.gps.GpsPortBlockEntity.INPUT, 0, 0, de.marcel1853.crazypc.gps.GpsConsoleBlockEntity.RUN_USE + "–" + de.marcel1853.crazypc.gps.GpsConsoleBlockEntity.WARM_USE);
        put("security_block", SecurityBlockEntity.CAPACITY, SecurityBlockEntity.CAPACITY / 4, 0, 0, SecurityBlockEntity.USAGE);
        put("radio", MusicRadioBlockEntity.CAPACITY, 0, 0, 0, MusicRadioBlockEntity.USE);
        for (NetDeviceKind k : NetDeviceKind.values()) put(k.type, NetDeviceBlockEntity.CAPACITY, NetDeviceBlockEntity.CAPACITY / 4, 0, 0, k.usage);
        for (RadioKind k : RadioKind.values()) put(k.type, k.capacity(), k.capacity() / 20, 0, 0, k.drain);
        put("suit_charger", de.marcel1853.crazypc.suit.SuitCharger.CAPACITY, de.marcel1853.crazypc.suit.SuitCharger.INPUT, 0, 0, "");
        put("suit_chestplate", de.marcel1853.crazypc.suit.Suit.CAPACITY, 0, 0, 0, "1–29");
        put("power_meter", 0, PowerMeter.MAX, PowerMeter.MAX, 0, "");
        // Diese Geräte bekommen ihren Strom vom angeschlossenen Computer
        for (String s : List.of("microphone", "microphone_stand")) POWER.put(s, new ArrayList<>(List.of(line("bus", "1"))));
        POWER.put("holo_table", new ArrayList<>(List.of(line("bus", "2"))));
        POWER.put("holo_projector", new ArrayList<>(List.of(line("bus", "4–19"))));
        Map.of("chat_station", "2", "sensor_station", "3", "player_locker", "1", "expansion_unit", "1", "printer", "1–8", "accelerator", "2–40", "card_reader", "1", "keypad", "1")
                .forEach((id, use) -> POWER.put(id, new ArrayList<>(List.of(line("bus", use)))));
    }

    static void add(ItemTooltipEvent e) {
        var id = BuiltInRegistries.ITEM.getKey(e.getItemStack().getItem());
        if (!id.getNamespace().equals(CrazyPC.MODID)) return;
        List<Component> tip = e.getToolTip();
        int at = Math.min(1, tip.size());
        String key = "desc.crazypc." + id.getPath();
        if (Language.getInstance().has(key)) {
            Minecraft mc = Minecraft.getInstance();
            if (!net.minecraft.client.gui.screens.Screen.hasControlDown()) tip.add(at, Component.translatable("tooltip.crazypc.more").withStyle(ChatFormatting.DARK_GRAY));
            else {
                int i = at;
                for (var l : mc.font.getSplitter().splitLines(I18n.get(key), WIDTH, Style.EMPTY)) tip.add(i++, Component.literal(l.getString()).withStyle(ChatFormatting.AQUA));
            }
        }
        List<Line> power = POWER.get(id.getPath());
        if (power != null) tip.addAll(at, power.stream().map(Line::text).toList());
    }
}
