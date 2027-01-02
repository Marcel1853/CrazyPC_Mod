package de.marcel1853.crazypc.config;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;

/** Einstellungen (Datei: config/crazypc-synced.toml, pro Welt überschreibbar in syncedconfig/). */
public final class CrazyConfig {
    private CrazyConfig() {
    }

    public static final ModConfigSpec SPEC;
    static final ModConfigSpec.BooleanValue HEAT;
    static final ModConfigSpec.BooleanValue ENERGY;
    static final ModConfigSpec.BooleanValue INTERFACES;
    static final ModConfigSpec.BooleanValue PART_DAMAGE;
    static final ModConfigSpec.BooleanValue BOOT_TIME;
    static final ModConfigSpec.BooleanValue HDD_CRASHES;
    static final ModConfigSpec.BooleanValue ENET_CHUNKS;
    static final ModConfigSpec.IntValue ENET_CHUNK_LIMIT;
    static final ModConfigSpec.BooleanValue INTERNET;
    static final ModConfigSpec.ConfigValue<List<? extends String>> INTERNET_HOSTS;
    static final ModConfigSpec.IntValue INTERNET_SIZE;
    static final ModConfigSpec.IntValue STATION_RANGE;
    static final ModConfigSpec.BooleanValue STATION_BROADCAST;
    static final ModConfigSpec.BooleanValue TRAINS;
    static final ModConfigSpec.ConfigValue<List<? extends String>> SUIT_OFF;
    static final ModConfigSpec.BooleanValue VOICE;
    static final ModConfigSpec.BooleanValue VOICE_LISTED;
    static final ModConfigSpec.BooleanValue PLAYER_MUSIC;
    static final ModConfigSpec.IntValue LOUDNESS, HEARING, MOTION_RANGE;
    public static final int MAX_LOUDNESS = 12, MIN_HEARING = 50, MAX_HEARING = 200, MAX_MOTION = 128;
    private static final int DEFAULT_LOUDNESS = 6;
    static final ModConfigSpec.ConfigValue<List<? extends String>> VOICE_PLAYERS;
    private static final List<String> DEFAULT_HOSTS = List.of("pastebin.com", "raw.githubusercontent.com", "gist.githubusercontent.com");

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.comment("CrazyPC-Einstellungen / CrazyPC settings").push("computer");
        HEAT = b.comment("Computer werden bei Last warm und brauchen Kühlung.", "Computers heat up under load and need cooling.").define("heatEnabled", true);
        PART_DAMAGE = b.comment("Bei Überhitzung gehen Teile kaputt (nur wenn heatEnabled = true).", "Parts break when overheated (only if heatEnabled = true).").define("partDamage", true);
        ENERGY = b.comment("Computer brauchen Energie (FE/RF).", "Computers need energy (FE/RF).").define("energyEnabled", true);
        INTERFACES = b.comment("Neue Computer haben nur die klassische Oberfläche; weitere Oberflächen und die App „Baupläne“ kommen mit Sticks.",
                        "New computers only have the classic interface; sticks add more interfaces and the app “Building plans”.")
                .define("unlockInterfaces", true);
        BOOT_TIME = b.comment("Hochfahren dauert je nach Laufwerk (NVMe am kürzesten, Diskette am längsten). Aus: sofort bereit.",
                "Booting takes time depending on the drive (NVMe shortest, floppy disk longest). Off: ready at once.").define("bootTime", true);
        HDD_CRASHES = b.comment("Ganz selten stürzt ein Computer mit HDD ab und startet neu. Dateien bleiben heil.",
                "Very rarely a computer with an HDD crashes and restarts. Files stay safe.").define("hddCrashes", true);
        b.pop();
        b.comment("Ender-Netz (Funk) / Ender net (radio)").push("enet");
        ENET_CHUNKS = b.comment("Sendemast und Ender-Sender halten ihren Chunk geladen, solange sie Strom haben.", "Radio masts and ender transmitters keep their chunk loaded while powered.")
                .define("chunkLoading", true);
        ENET_CHUNK_LIMIT = b.comment("Höchstens so viele Funkgeräte pro Spieler halten ihren Chunk geladen.", "At most this many radio devices per player keep their chunk loaded.")
                .defineInRange("chunkLimit", 4, 0, 1000);
        b.pop();
        b.comment("Programme aus dem Internet laden (nur lesen, nur https) / Load programs from the internet (read only, https only)").push("internet");
        INTERNET = b.comment("Computer dürfen überhaupt ins Internet (Herunterladen und eigene Anfragen).", "Computers may use the internet at all (downloads and own requests).").define("enabled", true);
        INTERNET_HOSTS = b.comment("Nur von diesen Seiten. Adressen im Heimnetz sind immer gesperrt.", "Only from these sites. Addresses in the local network are always blocked.")
                .defineListAllowEmpty("allowedHosts", DEFAULT_HOSTS, () -> "", o -> o instanceof String);
        INTERNET_SIZE = b.comment("Größte Datei in KB.", "Largest file in KB.").defineInRange("maxKilobytes", 512, 1, 8192);
        WebConfig.define(b);
        b.pop();
        b.comment("Technik-Rüstung / Tech armor").push("suit");
        SUIT_OFF = b.comment("Diese Module der Rüstung sind gesperrt: night, warner, scanner, magnet, shield, speed, jump, glider, locker.",
                "These armor modules are locked: night, warner, scanner, magnet, shield, speed, jump, glider, locker.")
                .defineListAllowEmpty("lockedModules", List.of(), () -> "", o -> o instanceof String);
        b.pop();
        b.comment("Chat-Gerät, Sensor-Station und Spieler-Lager / Chat device, sensor station and player locker").push("stations");
        STATION_RANGE = b.comment("So weit hören und sehen die Geräte Spieler, in Blöcken.", "How far the devices hear and see players, in blocks.").defineInRange("range", 64, 1, 512);
        STATION_BROADCAST = b.comment("Chat-Geräte dürfen Nachrichten an alle Spieler schicken.", "Chat devices may send messages to all players.").define("broadcast", true);
        b.pop();
        b.comment("Elektrische Züge (Beta) / Electric trains (beta)").push("trains");
        TRAINS = b.comment("Aus: keine Rezepte, nirgends aufgelistet, vorhandene Züge bleiben stehen.", "Off: no recipes, not listed anywhere, existing trains stand still.").define("trainsEnabled", true);
        b.pop();
        b.comment("Simple Voice Chat, auch per Befehl: /crazypc voice / Simple Voice Chat, also by command: /crazypc voice").push("voice");
        VOICE = b.comment("Musik und Telefon über Simple Voice Chat. Aus: Musik läuft über Minecraft, Telefone nur als Text.",
                "Music and phone calls through Simple Voice Chat. Off: music plays through Minecraft, phones are text only.").define("voiceEnabled", true);
        VOICE_LISTED = b.comment("Nur die Spieler aus voicePlayers nutzen den Voice-Chat, für alle anderen gilt „aus“.",
                "Only the players in voicePlayers use the voice chat, for everyone else it is off.").define("voiceOnlyListed", false);
        PLAYER_MUSIC = b.comment("Spieler dürfen Lieder aus dem Ordner crazypc_musik ihres Minecraft-Profils abspielen.",
                "Players may play songs from the crazypc_musik folder of their Minecraft profile.").define("playerMusic", true);
        VOICE_PLAYERS = b.comment("Spielernamen für voiceOnlyListed.", "Player names for voiceOnlyListed.")
                .defineListAllowEmpty("voicePlayers", List.of(), () -> "", o -> o instanceof String);
        b.pop();
        b.comment("Musik aus Radios und Boxen, auch im Einstellungsfenster / Music from radios and speakers, also in the settings window").push("sound");
        LOUDNESS = b.comment("So viel dB lauter spielt Musik. Laute Stellen verzerren dabei nicht.", "Music plays this many dB louder. Loud parts do not distort.")
                .defineInRange("loudness", DEFAULT_LOUDNESS, 0, MAX_LOUDNESS);
        HEARING = b.comment("Hörweite von Radios und Boxen in Prozent.", "Hearing range of radios and speakers in percent.").defineInRange("hearingRange", 100, MIN_HEARING, MAX_HEARING);
        MOTION_RANGE = b.comment("Bis zu so vielen Blöcken bewegen sich die Membranen der Boxen höchstens (0 = nie).", "Speaker cones move up to this many blocks away at most (0 = never).")
                .defineInRange("motionRange", MAX_MOTION, 0, MAX_MOTION);
        b.pop();
        SPEC = b.build();
    }

    private static boolean get(ModConfigSpec.BooleanValue v, boolean def) {
        try {
            return SPEC.isLoaded() ? v.get() : def;
        } catch (IllegalStateException e) {
            return def;
        }
    }

    public static boolean heatEnabled() {
        return get(HEAT, true);
    }

    public static boolean partDamage() {
        return get(PART_DAMAGE, true);
    }

    public static boolean bootTime() {
        return get(BOOT_TIME, true);
    }

    public static boolean hddCrashes() {
        return get(HDD_CRASHES, true);
    }

    public static boolean interfacesLocked() {
        return get(INTERFACES, true);
    }

    public static boolean energyEnabled() {
        return get(ENERGY, true);
    }

    public static boolean enetChunkLoading() {
        return get(ENET_CHUNKS, true);
    }

    public static boolean internetEnabled() {
        return get(INTERNET, true);
    }

    /** Erlaubte Seiten in Kleinbuchstaben. */
    public static List<String> internetHosts() {
        List<? extends String> l = SPEC.isLoaded() ? INTERNET_HOSTS.get() : DEFAULT_HOSTS;
        return l.stream().map(h -> h.strip().toLowerCase(java.util.Locale.ROOT)).filter(h -> !h.isEmpty()).toList();
    }

    public static int internetMaxKilobytes() {
        return SPEC.isLoaded() ? INTERNET_SIZE.get() : 512;
    }

    public static int stationRange() {
        return SPEC.isLoaded() ? STATION_RANGE.get() : 64;
    }

    public static boolean stationBroadcast() {
        return get(STATION_BROADCAST, true);
    }

    public static boolean trainsEnabled() {
        return get(TRAINS, true);
    }

    public static boolean voiceEnabled() {
        return get(VOICE, true);
    }

    public static boolean playerMusic() {
        return get(PLAYER_MUSIC, true);
    }

    public static boolean voiceOnlyListed() {
        return get(VOICE_LISTED, false);
    }

    public static List<String> voicePlayers() {
        return SPEC.isLoaded() ? List.copyOf(VOICE_PLAYERS.get()) : List.of();
    }

    /** Darf dieser Spieler CrazyPC über Simple Voice Chat hören und telefonieren? */
    public static boolean voiceAllowed(String name) {
        if (!voiceEnabled()) return false;
        if (!voiceOnlyListed()) return true;
        for (String s : voicePlayers()) if (s.strip().equalsIgnoreCase(name)) return true;
        return false;
    }

    public static void setVoiceEnabled(boolean on) {
        VOICE.set(on);
        SPEC.save();
    }

    public static void setVoiceOnlyListed(boolean on) {
        VOICE_LISTED.set(on);
        SPEC.save();
    }

    public static void setVoicePlayer(String name, boolean add) {
        List<String> l = new java.util.ArrayList<>(voicePlayers());
        l.removeIf(s -> s.strip().equalsIgnoreCase(name));
        if (add) l.add(name);
        VOICE_PLAYERS.set(l);
        SPEC.save();
    }

    private static int get(ModConfigSpec.IntValue v, int def) {
        try {
            return SPEC.isLoaded() ? v.get() : def;
        } catch (IllegalStateException e) {
            return def;
        }
    }

    public static int loudness() {
        return get(LOUDNESS, DEFAULT_LOUDNESS);
    }

    public static int hearing() {
        return get(HEARING, 100);
    }

    /** Hörweite einer Box oder eines Radios mit der Einstellung des Servers. */
    public static int hearing(int blocks) {
        return Math.max(1, Math.round(blocks * hearing() / 100f));
    }

    public static int motionRange() {
        return get(MOTION_RANGE, MAX_MOTION);
    }

    public static void setSound(int loudness, int hearing, int motion) {
        LOUDNESS.set(Math.clamp(loudness, 0, MAX_LOUDNESS));
        HEARING.set(Math.clamp(hearing, MIN_HEARING, MAX_HEARING));
        MOTION_RANGE.set(Math.clamp(motion, 0, MAX_MOTION));
        SPEC.save();
    }

    /** Darf dieses Modul der Rüstung benutzt werden? */
    public static boolean suitModule(String id) {
        try {
            return !SPEC.isLoaded() || !SUIT_OFF.get().contains(id);
        } catch (IllegalStateException e) {
            return true;
        }
    }

    public static int enetChunkLimit() {
        return get(ENET_CHUNK_LIMIT, 4);
    }
}
