package de.marcel1853.crazypc.core.init;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.computer.ProgramMedia;
import de.marcel1853.crazypc.train.TrainSwitch;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** Kreativ-Tabs nach Themen. Was in keiner Liste steht, landet hinten unter „Material“, es geht also nichts verloren. */
public final class ModTabs {
    private ModTabs() {
    }

    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CrazyPC.MODID);
    /** Tab → Gegenstände in dieser Reihenfolge; das erste ist das Bild auf dem Reiter. */
    public static final Map<String, List<String>> CONTENT = new LinkedHashMap<>();
    private static final String REST = "material";
    private static String last = "";

    static {
        tab("main", """
                computer advanced_computer tower creative_computer robot robot_battery robot_radio robot_chunks robot_sensor tablet expansion_unit server_rack server_blade server_console holo_console
                monitor advanced_monitor expandable_monitor advanced_expandable_monitor monitor_stand keyboard wireless_keyboard
                disk_drive floppy_array usb_hub usb_stick_1 usb_stick_2 usb_stick_3 floppy_disk manual""");
        tab("parts", """
                cpu_2 cpu_1 cpu_3 ram_1 ram_2 ram_3 hdd ssd nvme gpu_1 gpu_2 gpu_3 sound_card_1 sound_card_2 sound_card_3
                fan heatsink water_block creative_cpu creative_ram creative_storage creative_gpu creative_sound_card creative_cooler
                broken_part broken_ram broken_hdd broken_ssd broken_nvme broken_gpu broken_sound_card broken_fan broken_heatsink broken_water_block""");
        tab("sound", """
                speaker shelf_speaker studio_monitor panel_speaker soundbar guitar_amp horn_speaker tower_speaker line_array stage_speaker
                subwoofer stage_subwoofer radio microphone microphone_stand""");
        tab("network", """
                network_router network_switch network_bridge network_storage interface_stick_1 interface_stick_2 interface_stick_3 plan_stick adapter
                radio_modem radio_antenna radio_mast radio_mast_segment radio_mast_top ender_transmitter dimension_shard
                gps_foundation gps_port gps_console gps_clock gps_amplifier
                gps_rail gps_mast gps_head gps_segment
                network_cable_white network_cable_light_gray network_cable_gray network_cable_black network_cable_brown network_cable_red
                network_cable_orange network_cable_yellow network_cable_lime network_cable_green network_cable_cyan network_cable_light_blue
                network_cable_blue network_cable_purple network_cable_magenta network_cable_pink cable_adapter
                item_pipe pipe_computer redstone_conduit water_pipe power_cable conduit_upgrade_1 conduit_upgrade_2 conduit_upgrade_3 facade wrench""");
        tab("power", """
                power_cell generator heat_generator void_generator solar_panel power_meter creative_energy
                pump radiator tank coolant chunk_anchor""");
        tab("devices", """
                holo_table holo_projector printer plan_paper phone accelerator chat_station sensor_station player_locker security_block security_card card_reader keypad keycard""");
        tab("suit", "visor_helmet screen_helmet suit_chestplate suit_leggings suit_boots suit_charger suit_night suit_warner suit_scanner suit_magnet suit_shield suit_speed suit_jump suit_locker helmet_screen armor_plate");
        tab("railroad", """
                rail_switch rail_sensor rail_stop rail_signal rail_crossing ticket_machine ticket_gate
                locomotive auto_locomotive wagon coupler train_control station_rail electric_rail fast_rail cart_loader cart_unloader""");
        tab(REST, "crusher press assembler extractor smelter_core_1 smelter_wall_1 smelter_port_1 smelter_core_2 smelter_wall_2 smelter_port_2 smelter_core_3 smelter_wall_3 smelter_port_3 machine_upgrade_speed machine_upgrade_factory machine_upgrade_eco smelter_upgrade_fuel smelter_upgrade_insulation");
    }

    private static void tab(String name, String items) {
        List<String> ids = Arrays.asList(items.split("\\s+"));
        CONTENT.put(name, ids);
        String before = last;
        last = name;
        TABS.register(name, () -> {
            CreativeModeTab.Builder b = CreativeModeTab.builder().title(Component.translatable("itemGroup.crazypc." + name))
                    .icon(() -> new ItemStack(all().get(ids.getFirst()).get()))
                    .displayItems((params, out) -> {
                        items(name).stream().map(i -> new ItemStack(i.get())).filter(s -> TrainSwitch.on() || !TrainSwitch.isTrainItem(s)).forEach(out::accept);
                        if (name.equals("suit")) for (String p : ProgramMedia.SUIT) out.accept(ProgramMedia.with(new ItemStack(ModItems.PARTS.get(de.marcel1853.crazypc.computer.PartKind.NVME).get()), p));
                        if (!name.equals("main")) return;
                        // Medien mit fertigen Programmen (sonst nur im Datenbunker)
                        for (String p : ProgramMedia.DEMOS) out.accept(ProgramMedia.with(new ItemStack(ModItems.FLOPPY_DISK.get()), p));
                        for (String p : ProgramMedia.PROGRAMS) out.accept(ProgramMedia.with(new ItemStack(ModItems.FLOPPY_DISK.get()), p));
                    });
            if (!before.isEmpty()) b.withTabsBefore(TABS.getEntries().stream().filter(t -> t.getId().getPath().equals(before)).findFirst().orElseThrow().getId());
            return b.build();
        });
    }

    private static Map<String, Supplier<? extends Item>> all() {
        Map<String, Supplier<? extends Item>> out = new LinkedHashMap<>();
        for (DeferredHolder<Item, ? extends Item> e : ModItems.ITEMS.getEntries()) if (e != ModItems.PRINTOUT && e != ModItems.BUILDING_PLAN && e != ModItems.TICKET_SINGLE && e != ModItems.TICKET_DAY) out.put(e.getId().getPath(), e);   // leer nützen sie niemandem
        return out;
    }

    /** Alles, was in diesem Tab liegt. */
    public static List<Supplier<? extends Item>> items(String name) {
        Map<String, Supplier<? extends Item>> all = all();
        List<Supplier<? extends Item>> out = new ArrayList<>();
        for (String id : CONTENT.get(name)) if (all.get(id) != null) out.add(all.get(id));
        if (!name.equals(REST)) return out;
        CONTENT.values().forEach(ids -> ids.forEach(all::remove));
        out.addAll(all.values());
        return out;
    }
}
