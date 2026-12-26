package de.marcel1853.crazypc.config;

import de.marcel1853.crazypc.Lang;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.TranslatableEnum;

/** Aussehen von CrazyOS – gilt nur für den eigenen Spieler (Datei: config/crazypc-client.toml). */
public final class OsSettings {
    private OsSettings() {
    }

    public enum Style implements TranslatableEnum {
        SCHREIBTISCH("Schreibtisch"), STARTSEITE("Startseite"), KOMMANDOZENTRALE("Kommandozentrale"), KLASSISCH("Klassisch");

        public final String title;

        Style(String title) {
            this.title = title;
        }

        @Override
        public Component getTranslatedName() {
            return Component.literal(Lang.tr(title));
        }
    }

    /** Hintergrundbild des Schreibtischs: Himmel oben/unten, Hügel hinten/Mitte/vorn, Sonne oder Mond. */
    public enum Wallpaper implements TranslatableEnum {
        DAEMMERUNG("Dämmerung", 0xFF1B2450, 0xFF4A3A78, 0xFF33306A, 0xFF28285A, 0xFF1D1F48, 0xFFF0D9B8),
        WALD("Wald", 0xFF3E7C8C, 0xFFB9D8B0, 0xFF5E9A78, 0xFF3F7A5C, 0xFF24523F, 0xFFFFF3C4),
        NETHER("Nether", 0xFF2A0A10, 0xFF8C2F1E, 0xFF6A1F1C, 0xFF471418, 0xFF260A10, 0xFFFFB04A),
        ENDE("Ende", 0xFF08060F, 0xFF2C2142, 0xFF6E6A4C, 0xFF45413A, 0xFF1C1826, 0xFFB79BE0);

        public final String title;
        public final int skyTop, skyBottom, far, middle, near, sun;

        Wallpaper(String title, int skyTop, int skyBottom, int far, int middle, int near, int sun) {
            this.title = title;
            this.skyTop = skyTop;
            this.skyBottom = skyBottom;
            this.far = far;
            this.middle = middle;
            this.near = near;
            this.sun = sun;
        }

        @Override
        public Component getTranslatedName() {
            return Component.literal(Lang.tr(title));
        }
    }

    /** Leuchtfarbe der Kommandozentrale. */
    public enum Glow implements TranslatableEnum {
        BERNSTEIN("Bernstein", 0xFFFFB347), GRUEN("Grün", 0xFF5CE07A), BLAU("Blau", 0xFF5CC8FF), WEISS("Weiß", 0xFFD5DBE6);

        public final String title;
        public final int color;

        Glow(String title, int color) {
            this.title = title;
            this.color = color;
        }

        @Override
        public Component getTranslatedName() {
            return Component.literal(Lang.tr(title));
        }
    }

    public static final ModConfigSpec SPEC;
    private static final ModConfigSpec.EnumValue<Style> STYLE;
    private static final ModConfigSpec.EnumValue<Wallpaper> WALLPAPER;
    private static final ModConfigSpec.EnumValue<Glow> GLOW;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.comment("Aussehen von CrazyOS – im Computer unter „Einstellungen“ änderbar", "Look of CrazyOS – can be changed in the computer under “Settings”").push("crazyos");
        STYLE = b.comment("Oberfläche / Interface").defineEnum("style", Style.SCHREIBTISCH);
        WALLPAPER = b.comment("Hintergrundbild des Schreibtischs / Desktop wallpaper").defineEnum("wallpaper", Wallpaper.DAEMMERUNG);
        GLOW = b.comment("Farbe der Kommandozentrale / Command center color").defineEnum("glow", Glow.BERNSTEIN);
        b.pop();
        SoundSettings.define(b);
        SPEC = b.build();
    }

    public static Style style() {
        return SPEC.isLoaded() ? STYLE.get() : Style.SCHREIBTISCH;
    }

    public static Wallpaper wallpaper() {
        return SPEC.isLoaded() ? WALLPAPER.get() : Wallpaper.DAEMMERUNG;
    }

    public static Glow glow() {
        return SPEC.isLoaded() ? GLOW.get() : Glow.BERNSTEIN;
    }

    public static void style(Style s) {
        set(STYLE, s);
    }

    public static void wallpaper(Wallpaper w) {
        set(WALLPAPER, w);
    }

    public static void glow(Glow g) {
        set(GLOW, g);
    }

    private static <T extends Enum<T>> void set(ModConfigSpec.EnumValue<T> v, T value) {
        if (!SPEC.isLoaded()) return;
        v.set(value);
        SPEC.save();
    }
}
