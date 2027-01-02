package de.marcel1853.crazypc.client.os;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.network.FsRequestPayload;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Angeschlossene Geräte des Computers; wird nur abgefragt, solange eine Oberfläche sie zeigt. */
final class DeviceList {
    record Device(String name, String type) {
        String label() {
            return tr(LABELS.getOrDefault(type, type));
        }
    }

    private static final Map<String, String> LABELS = Map.ofEntries(Map.entry("drive", "Laufwerk"), Map.entry("drive_slot", "Laufwerk"),
            Map.entry("drive_array", "Disketten-Array"), Map.entry("usb_hub", "USB-Hub"), Map.entry("monitor", "Monitor"), Map.entry("radio", "Radio"),
            Map.entry("speaker", "Lautsprecher"), Map.entry("subwoofer", "Subwoofer"), Map.entry("server_console", "Server-Konsole"),
            Map.entry("network_switch", "Switch"), Map.entry("network_router", "Router"),
            Map.entry("network_bridge", "Funkbrücke"), Map.entry("network_storage", "Netzwerkspeicher"),
            Map.entry("radio_modem", "Funkmodul"), Map.entry("adapter", "Adapter"), Map.entry("chunk_anchor", "Chunk-Anker"), Map.entry("radio_antenna", "Funkantenne"), Map.entry("radio_mast", "Sendemast"),
            Map.entry("ender_transmitter", "Ender-Sender"), Map.entry("security_block", "Sicherheitsblock"),
            Map.entry("rail_switch", "Weiche"), Map.entry("rail_sensor", "Gleismelder"), Map.entry("rail_stop", "Halteschiene"), Map.entry("rail_signal", "Signal"), Map.entry("rail_crossing", "Bahnübergang"), Map.entry("ticket_machine", "Ticketautomat"), Map.entry("ticket_gate", "Ticketschranke"),
            Map.entry("train_control", "Zugleitstelle"), Map.entry("hologram", "Hologramm"), Map.entry("suit_charger", "Rüstungs-Ladestation"), Map.entry("station_rail", "Bahnhofsschiene"), Map.entry("cart_loader", "Belader"), Map.entry("cart_unloader", "Entlader"), Map.entry("printer", "Drucker"), Map.entry("phone", "Telefon"), Map.entry("accelerator", "Rechen-Beschleuniger"), Map.entry("card_reader", "Kartenleser"), Map.entry("keypad", "Nummernpad"), Map.entry("chat_station", "Chat-Gerät"), Map.entry("sensor_station", "Sensor-Station"), Map.entry("power_meter", "Stromzähler"),
            Map.entry("player_locker", "Spieler-Lager"), Map.entry("expansion", "Erweiterungsblock"), Map.entry("microphone", "Mikrofon"), Map.entry("item_pipe", "Item-Pipe"), Map.entry("gps_station", "GPS-Station"), Map.entry("smelter", "Schmelzofen"));

    private final DesktopScreen os;
    private List<Device> devices = List.of();
    private int wait;

    DeviceList(DesktopScreen os) {
        this.os = os;
    }

    List<Device> get() {
        return devices;
    }

    /** Jeden Tick; fragt höchstens alle 3 Sekunden nach. */
    void tick(boolean wanted) {
        if (wait > 0) wait--;
        if (!wanted || wait > 0) return;
        wait = 60;
        os.request(FsRequestPayload.DEVICES, "", "", r -> {
            List<Device> out = new ArrayList<>();
            for (String s : r.entries()) {
                int i = s.lastIndexOf('|');
                if (i > 0) out.add(new Device(s.substring(0, i), s.substring(i + 1)));
            }
            devices = out;
        });
    }
}
