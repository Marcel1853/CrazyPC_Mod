package de.marcel1853.crazypc.client.settings;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.client.music.RadioPlayer;
import de.marcel1853.crazypc.config.OsSettings;
import de.marcel1853.crazypc.config.ServerOptions;
import de.marcel1853.crazypc.config.SoundSettings;
import de.marcel1853.crazypc.music.Tone;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.IntFunction;

/** Was auf welcher Seite des Einstellungsfensters steht. */
final class SettingsPages {
    private static final int[] DISTANCES = {0, 8, 16, 24, 32, 48, 64, 96, 128};

    /** Eine Seite; server = gilt für alle und kommt vom Server. */
    record Page(String title, boolean server, List<SettingsRow> rows) {
    }

    private SettingsPages() {
    }

    static List<Page> all() {
        return List.of(new Page(Component.translatable("crazypc.settings.sound").getString(), false, sound()), new Page("CrazyOS", false, os()),
                server(tr("Computer"), "heatEnabled", "partDamage", "energyEnabled", "unlockInterfaces", "bootTime", "hddCrashes"),
                server(tr("Musik"), "loudness", "hearingRange", "motionRange", "playerMusic"),
                server(tr("Voice-Chat"), "voiceEnabled", "voiceOnlyListed", "voicePlayers"),
                server(tr("Geräte"), "chunkLoading", "chunkLimit", "range", "broadcast"),
                server(tr("Rüstung"), "lockedModules"),
                server(tr("Züge (Beta)"), "trainsEnabled"),
                server(tr("Internet"), "enabled", "maxKilobytes", "allowedHosts"),
                server(tr("Eigene Anfragen"), "webEnabled", "webOnlyListed", "webPlayers", "webPerMinute", "webUploadKilobytes", "webConnections", "webOnlyHosts", "webBlockedHosts", "webLog"));
    }

    // ---------------- Für mich ----------------

    private static List<SettingsRow> sound() {
        return List.of(
                new SettingsRow.Slider(tr("Lautstärke"), tr("Musik aus Radios und Boxen. Über 100 % werden vor allem die leisen Stellen lauter, verzerrt wird nichts."),
                        steps(0, SoundSettings.MAX_VOLUME, 5), v -> v + " %", SoundSettings::volume, v -> own(v, SoundSettings.bass(), SoundSettings.treble(), SoundSettings.distance()), v -> { }),
                new SettingsRow.Slider(tr("Bass"), tr("Kommt zum Bass dazu, der an Box und Computer eingestellt ist."),
                        steps(0, 100, 5), SettingsPages::signed, SoundSettings::bass, v -> own(SoundSettings.volume(), v, SoundSettings.treble(), SoundSettings.distance()), v -> { }),
                new SettingsRow.Slider(tr("Höhen"), tr("Kommt zu den Höhen dazu, die an Box und Computer eingestellt sind."),
                        steps(0, 100, 5), SettingsPages::signed, SoundSettings::treble, v -> own(SoundSettings.volume(), SoundSettings.bass(), v, SoundSettings.distance()), v -> { }),
                new SettingsRow.Slider(tr("Membranen bewegen sich bis"), tr("So weit weg siehst du die Boxen noch schwingen. Weniger spart Bilder pro Sekunde, wenn sehr viele Boxen spielen."),
                        DISTANCES, SettingsPages::blocks, SoundSettings::distance, v -> own(SoundSettings.volume(), SoundSettings.bass(), SoundSettings.treble(), v), v -> { }),
                new SettingsRow.Action(tr("Zurücksetzen"), () -> own(100, Tone.NEUTRAL, Tone.NEUTRAL, SoundSettings.DEFAULT_DISTANCE)));
    }

    /** Wirkt sofort; gespeichert wird beim Schließen des Fensters. */
    private static void own(int volume, int bass, int treble, int distance) {
        SoundSettings.set(volume, bass, treble, distance);
        RadioPlayer.settingsChanged();
    }

    private static List<SettingsRow> os() {
        var styles = OsSettings.Style.values();
        var walls = OsSettings.Wallpaper.values();
        var glows = OsSettings.Glow.values();
        return List.of(
                new SettingsRow.Choice(tr("Oberfläche"), config("style.tooltip"), Arrays.stream(styles).map(s -> tr(s.title)).toArray(String[]::new),
                        () -> OsSettings.style().ordinal(), i -> OsSettings.style(styles[i])),
                new SettingsRow.Choice(config("wallpaper"), config("wallpaper.tooltip"), Arrays.stream(walls).map(s -> tr(s.title)).toArray(String[]::new),
                        () -> OsSettings.wallpaper().ordinal(), i -> OsSettings.wallpaper(walls[i])),
                new SettingsRow.Choice(config("glow"), config("glow.tooltip"), Arrays.stream(glows).map(s -> tr(s.title)).toArray(String[]::new),
                        () -> OsSettings.glow().ordinal(), i -> OsSettings.glow(glows[i])));
    }

    // ---------------- Server ----------------

    private static Page server(String title, String... keys) {
        List<SettingsRow> rows = new ArrayList<>();
        for (String k : keys) rows.add(row(ServerOptions.ALL.get(k)));
        return new Page(title, true, rows);
    }

    private static SettingsRow row(ServerOptions.Option o) {
        String key = o.key(), label = config(key), tip = config(key + ".tooltip");
        return switch (o.kind()) {
            case SWITCH -> new SettingsRow.Toggle(label, tip, () -> SettingsScreen.value(key).equals("true"), on -> SettingsScreen.change(key, String.valueOf(on)));
            case NUMBER -> new SettingsRow.Slider(label, tip, steps(key), text(key), () -> number(key, o.min()), v -> { }, v -> SettingsScreen.change(key, String.valueOf(v)));
            case LIST -> new SettingsRow.Names(label, tip, o.pattern(), () -> ServerOptions.lines(SettingsScreen.value(key)), l -> SettingsScreen.change(key, String.join("\n", l)));
        };
    }

    private static int number(String key, int def) {
        String s = SettingsScreen.value(key);
        return s.isEmpty() ? def : Integer.parseInt(s);
    }

    private static int[] steps(String key) {
        return switch (key) {
            case "loudness" -> steps(0, 12, 1);
            case "hearingRange" -> steps(50, 200, 10);
            case "motionRange" -> DISTANCES;
            case "chunkLimit" -> new int[]{0, 1, 2, 3, 4, 5, 6, 8, 10, 15, 20, 50, 100, 1000};
            case "webPerMinute" -> new int[]{5, 10, 20, 30, 60, 120, 240, 500, 1000};
            case "webUploadKilobytes" -> new int[]{1, 4, 16, 64, 128, 256, 512, 1024, 2048};
            case "webConnections" -> steps(0, 8, 1);
            case "range" -> new int[]{8, 16, 32, 48, 64, 96, 128, 192, 256, 384, 512};
            default -> new int[]{64, 128, 256, 512, 1024, 2048, 4096, 8192};
        };
    }

    private static IntFunction<String> text(String key) {
        return switch (key) {
            case "loudness" -> v -> "+" + v + " dB";
            case "hearingRange" -> v -> v + " %";
            case "motionRange", "range" -> SettingsPages::blocks;
            case "maxKilobytes", "webUploadKilobytes" -> v -> v + " KB";
            default -> String::valueOf;
        };
    }

    private static String config(String key) {
        return Component.translatable("crazypc.configuration." + key).getString();
    }

    private static int[] steps(int from, int to, int by) {
        int[] s = new int[(to - from) / by + 1];
        for (int i = 0; i < s.length; i++) s[i] = from + i * by;
        return s;
    }

    private static String signed(int v) {
        return v == Tone.NEUTRAL ? "0" : v > Tone.NEUTRAL ? "+" + (v - Tone.NEUTRAL) : "−" + (Tone.NEUTRAL - v);
    }

    private static String blocks(int v) {
        return v == 0 ? tr("Aus") : v + " m";
    }
}
