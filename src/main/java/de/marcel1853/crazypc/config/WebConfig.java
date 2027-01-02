package de.marcel1853.crazypc.config;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Der Teil von {@link CrazyConfig} für eigene Internet-Anfragen von Programmen (Lua {@code web}). */
public final class WebConfig {
    private WebConfig() {
    }

    static ModConfigSpec.BooleanValue ENABLED, LISTED, LOG;
    static ModConfigSpec.IntValue PER_MINUTE, UPLOAD, LINKS;
    static ModConfigSpec.ConfigValue<List<? extends String>> PLAYERS, BLOCKED, ONLY;

    static void define(ModConfigSpec.Builder b) {
        ENABLED = b.comment("Programme dürfen mit „web“ eigene Anfragen an beliebige Internetseiten schicken, nur https. Das Heimnetz ist immer gesperrt.",
                "Programs may use “web” to send their own requests to any website, https only. The local network is always blocked.").define("webEnabled", true);
        LISTED = b.comment("Eigene Anfragen nur für Betreiber und die Spieler aus webPlayers. Es zählt, wer den Computer gesetzt hat.",
                "Own requests only for operators and the players in webPlayers. What counts is who placed the computer.").define("webOnlyListed", true);
        PLAYERS = list(b.comment("Spielernamen für webOnlyListed.", "Player names for webOnlyListed."), "webPlayers");
        BLOCKED = list(b.comment("Diese Seiten sind für eigene Anfragen gesperrt, auch ihre Unterseiten wie www.", "These sites are blocked for own requests, including subdomains such as www."), "webBlockedHosts");
        ONLY = list(b.comment("Steht hier etwas, sind nur diese Seiten erlaubt.", "If this is not empty, only these sites are allowed."), "webOnlyHosts");
        PER_MINUTE = b.comment("So viele eigene Anfragen pro Minute darf ein Spieler mit allen Computern zusammen.", "Own requests per minute for one player, all computers together.")
                .defineInRange("webPerMinute", 60, 1, 1000);
        UPLOAD = b.comment("So viele KB darf eine Anfrage höchstens mitschicken.", "Most KB one request may send.").defineInRange("webUploadKilobytes", 128, 1, 2048);
        LINKS = b.comment("Dauerverbindungen (WebSocket) je Computer, 0 = keine.", "Permanent connections (WebSocket) per computer, 0 = none.").defineInRange("webConnections", 2, 0, 8);
        LOG = b.comment("Im Serverprotokoll steht, welcher Spieler mit welchem Computer welche Seite aufruft.", "The server log shows which player calls which site with which computer.")
                .define("webLog", true);
    }

    private static ModConfigSpec.ConfigValue<List<? extends String>> list(ModConfigSpec.Builder b, String key) {
        return b.defineListAllowEmpty(key, List.of(), () -> "", o -> o instanceof String);
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> v, T def) {
        try {
            return CrazyConfig.SPEC.isLoaded() ? v.get() : def;
        } catch (IllegalStateException e) {
            return def;
        }
    }

    public static boolean enabled() {
        return CrazyConfig.SPEC.isLoaded() && get(ENABLED, false);
    }

    public static boolean onlyListed() {
        return !CrazyConfig.SPEC.isLoaded() || get(LISTED, true);
    }

    public static boolean log() {
        return !CrazyConfig.SPEC.isLoaded() || get(LOG, true);
    }

    public static int perMinute() {
        return CrazyConfig.SPEC.isLoaded() ? get(PER_MINUTE, 60) : 60;
    }

    public static int uploadBytes() {
        return (CrazyConfig.SPEC.isLoaded() ? get(UPLOAD, 128) : 128) * 1024;
    }

    public static int connections() {
        return CrazyConfig.SPEC.isLoaded() ? get(LINKS, 2) : 0;
    }

    public static List<String> players() {
        return names(PLAYERS);
    }

    public static List<String> blockedHosts() {
        return names(BLOCKED);
    }

    public static List<String> onlyHosts() {
        return names(ONLY);
    }

    /** Kleingeschrieben und ohne Leerzeichen. */
    private static List<String> names(ModConfigSpec.ConfigValue<List<? extends String>> v) {
        if (!CrazyConfig.SPEC.isLoaded()) return List.of();
        return v.get().stream().map(s -> s.strip().toLowerCase(Locale.ROOT)).filter(s -> !s.isEmpty()).toList();
    }

    public static boolean listed(String player) {
        return players().contains(player.toLowerCase(Locale.ROOT));
    }

    public static void setEnabled(boolean on) {
        ENABLED.set(on);
        CrazyConfig.SPEC.save();
    }

    public static void setOnlyListed(boolean on) {
        LISTED.set(on);
        CrazyConfig.SPEC.save();
    }

    public static void setPlayer(String name, boolean add) {
        change(PLAYERS, name, add);
    }

    public static void block(String host, boolean add) {
        change(BLOCKED, host, add);
    }

    private static void change(ModConfigSpec.ConfigValue<List<? extends String>> v, String name, boolean add) {
        List<String> l = new ArrayList<>(v.get());
        l.removeIf(s -> s.strip().equalsIgnoreCase(name));
        if (add) l.add(name);
        v.set(l);
        CrazyConfig.SPEC.save();
    }
}
