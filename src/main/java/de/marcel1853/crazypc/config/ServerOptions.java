package de.marcel1853.crazypc.config;

import net.neoforged.neoforge.common.ModConfigSpec;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Alle Spielregeln aus {@link CrazyConfig}, die ein Betreiber im Einstellungsfenster ändern kann. Werte reisen als Text. */
public final class ServerOptions {
    private static final int MAX_LINES = 200;
    private static final String HOST = "[A-Za-z0-9]([A-Za-z0-9.-]{0,98}[A-Za-z0-9])?";

    public enum Kind { SWITCH, NUMBER, LIST }

    /** key steht auch in der Datei und in den Sprachdateien (crazypc.configuration.key); pattern: erlaubte Listeneinträge. */
    public record Option(String key, Kind kind, ModConfigSpec.ConfigValue<?> value, int min, int max, String pattern) {
    }

    public static final Map<String, Option> ALL;

    static {
        Map<String, Option> m = new LinkedHashMap<>();
        add(m, "heatEnabled", CrazyConfig.HEAT);
        add(m, "partDamage", CrazyConfig.PART_DAMAGE);
        add(m, "energyEnabled", CrazyConfig.ENERGY);
        add(m, "unlockInterfaces", CrazyConfig.INTERFACES);
        add(m, "bootTime", CrazyConfig.BOOT_TIME);
        add(m, "hddCrashes", CrazyConfig.HDD_CRASHES);
        add(m, "loudness", CrazyConfig.LOUDNESS, 0, CrazyConfig.MAX_LOUDNESS);
        add(m, "hearingRange", CrazyConfig.HEARING, CrazyConfig.MIN_HEARING, CrazyConfig.MAX_HEARING);
        add(m, "motionRange", CrazyConfig.MOTION_RANGE, 0, CrazyConfig.MAX_MOTION);
        add(m, "playerMusic", CrazyConfig.PLAYER_MUSIC);
        add(m, "voiceEnabled", CrazyConfig.VOICE);
        add(m, "voiceOnlyListed", CrazyConfig.VOICE_LISTED);
        add(m, "voicePlayers", CrazyConfig.VOICE_PLAYERS, "[A-Za-z0-9_]{1,16}");
        add(m, "chunkLoading", CrazyConfig.ENET_CHUNKS);
        add(m, "chunkLimit", CrazyConfig.ENET_CHUNK_LIMIT, 0, 1000);
        add(m, "range", CrazyConfig.STATION_RANGE, 1, 512);
        add(m, "broadcast", CrazyConfig.STATION_BROADCAST);
        add(m, "lockedModules", CrazyConfig.SUIT_OFF, "night|warner|scanner|magnet|shield|speed|jump|glider|locker");
        add(m, "trainsEnabled", CrazyConfig.TRAINS);
        add(m, "enabled", CrazyConfig.INTERNET);
        add(m, "maxKilobytes", CrazyConfig.INTERNET_SIZE, 1, 8192);
        add(m, "allowedHosts", CrazyConfig.INTERNET_HOSTS, HOST);
        add(m, "webEnabled", WebConfig.ENABLED);
        add(m, "webOnlyListed", WebConfig.LISTED);
        add(m, "webPlayers", WebConfig.PLAYERS, "[A-Za-z0-9_]{1,16}");
        add(m, "webPerMinute", WebConfig.PER_MINUTE, 1, 1000);
        add(m, "webUploadKilobytes", WebConfig.UPLOAD, 1, 2048);
        add(m, "webConnections", WebConfig.LINKS, 0, 8);
        add(m, "webOnlyHosts", WebConfig.ONLY, HOST);
        add(m, "webBlockedHosts", WebConfig.BLOCKED, HOST);
        add(m, "webLog", WebConfig.LOG);
        ALL = Collections.unmodifiableMap(m);
    }

    private ServerOptions() {
    }

    private static void add(Map<String, Option> m, String key, ModConfigSpec.BooleanValue v) {
        m.put(key, new Option(key, Kind.SWITCH, v, 0, 1, ""));
    }

    private static void add(Map<String, Option> m, String key, ModConfigSpec.IntValue v, int min, int max) {
        m.put(key, new Option(key, Kind.NUMBER, v, min, max, ""));
    }

    private static void add(Map<String, Option> m, String key, ModConfigSpec.ConfigValue<List<? extends String>> v, String pattern) {
        m.put(key, new Option(key, Kind.LIST, v, 0, 0, pattern));
    }

    /** Aktueller Wert als Text; Listen mit einem Eintrag je Zeile. */
    public static String get(Option o) {
        if (!CrazyConfig.SPEC.isLoaded()) return "";
        return o.value().get() instanceof List<?> l ? String.join("\n", l.stream().limit(MAX_LINES).map(String::valueOf).toList()) : String.valueOf(o.value().get());
    }

    public static List<String> lines(@Nullable String text) {
        return text == null || text.isEmpty() ? List.of() : List.of(text.split("\n"));
    }

    /** Prüfen, übernehmen und speichern; false = unbekannt oder ungültig, nichts geändert. */
    @SuppressWarnings("unchecked")
    public static boolean set(String key, String text) {
        Option o = ALL.get(key);
        if (o == null || !CrazyConfig.SPEC.isLoaded()) return false;
        switch (o.kind()) {
            case SWITCH -> {
                if (!text.equals("true") && !text.equals("false")) return false;
                ((ModConfigSpec.BooleanValue) o.value()).set(text.equals("true"));
            }
            case NUMBER -> {
                if (!text.matches("\\d{1,6}")) return false;
                ((ModConfigSpec.IntValue) o.value()).set(Math.clamp(Integer.parseInt(text), o.min(), o.max()));
            }
            case LIST -> {
                List<String> l = lines(text).stream().distinct().toList();
                if (l.size() > MAX_LINES || !l.stream().allMatch(s -> s.matches(o.pattern()))) return false;
                ((ModConfigSpec.ConfigValue<List<? extends String>>) o.value()).set(l);
            }
        }
        CrazyConfig.SPEC.save();
        return true;
    }
}
