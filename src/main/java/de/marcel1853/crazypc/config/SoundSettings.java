package de.marcel1853.crazypc.config;

import de.marcel1853.crazypc.music.Tone;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Ton und Bewegung der Boxen nur für den eigenen Spieler; steht in derselben Datei wie {@link OsSettings}. */
public final class SoundSettings {
    /** Lautstärke in Prozent; über 100 wird vor dem Begrenzer verstärkt, bis zu {@link #EXTRA_DB}. */
    public static final int MAX_VOLUME = 200, MAX_DISTANCE = 128, DEFAULT_DISTANCE = 64;
    private static final int EXTRA_DB = 9;
    private static ModConfigSpec.IntValue VOLUME, BASS, TREBLE, DISTANCE;

    private SoundSettings() {
    }

    static void define(ModConfigSpec.Builder b) {
        b.comment("Musik aus Radios und Boxen – im Spiel über den CrazyPC-Knopf im Menü", "Music from radios and speakers – in game with the CrazyPC button in the menu").push("music");
        VOLUME = b.comment("Lautstärke in Prozent / Volume in percent").defineInRange("musicVolume", 100, 0, MAX_VOLUME);
        BASS = b.comment("Bass, 50 = neutral").defineInRange("musicBass", Tone.NEUTRAL, 0, 100);
        TREBLE = b.comment("Höhen / Treble, 50 = neutral").defineInRange("musicTreble", Tone.NEUTRAL, 0, 100);
        DISTANCE = b.comment("Membranen bewegen sich bis zu so vielen Blöcken, 0 = nie / Speaker cones move up to this many blocks away, 0 = never")
                .defineInRange("coneDistance", DEFAULT_DISTANCE, 0, MAX_DISTANCE);
        b.pop();
    }

    private static int get(ModConfigSpec.IntValue v, int def) {
        return OsSettings.SPEC.isLoaded() ? v.get() : def;
    }

    public static int volume() {
        return get(VOLUME, 100);
    }

    public static int bass() {
        return get(BASS, Tone.NEUTRAL);
    }

    public static int treble() {
        return get(TREBLE, Tone.NEUTRAL);
    }

    public static int distance() {
        return get(DISTANCE, DEFAULT_DISTANCE);
    }

    /** Übernehmen; gespeichert wird erst mit {@link #save()}, denn beim Ziehen kommen viele Werte. */
    public static void set(int volume, int bass, int treble, int distance) {
        if (!OsSettings.SPEC.isLoaded()) return;
        VOLUME.set(Math.clamp(volume, 0, MAX_VOLUME));
        BASS.set(Math.clamp(bass, 0, 100));
        TREBLE.set(Math.clamp(treble, 0, 100));
        DISTANCE.set(Math.clamp(distance, 0, MAX_DISTANCE));
    }

    public static void save() {
        if (OsSettings.SPEC.isLoaded()) OsSettings.SPEC.save();
    }

    /** Die eigenen Regler auf den Klang aufschlagen, den der Server vorgibt. */
    public static Tone mix(Tone server) {
        return mix(server, volume(), bass(), treble());
    }

    public static Tone mix(Tone server, int volume, int bass, int treble) {
        Tone t = Tone.of(server.pack());
        t.volume = Math.round(server.volume * Math.min(100, volume) / 100f);
        t.bass = Math.clamp(server.bass + bass - Tone.NEUTRAL, 0, 100);
        t.treble = Math.clamp(server.treble + treble - Tone.NEUTRAL, 0, 100);
        t.boost = server.boost + Math.round(Math.max(0, volume - 100) * EXTRA_DB / 100f);
        return t;
    }

    public static boolean neutral() {
        return volume() == 100 && bass() == Tone.NEUTRAL && treble() == Tone.NEUTRAL;
    }
}
