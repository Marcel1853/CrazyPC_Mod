package de.marcel1853.crazypc.client.os;

import de.marcel1853.crazypc.client.Theme;

/**
 * Schaltet die Farben für die Kommandozentrale auf einen einzigen Farbton um. Gilt nur, während der Desktop
 * gezeichnet wird – danach stellt reset() die normalen Farben wieder her, damit andere Fenster unverändert bleiben.
 */
final class Palette {
    private static final int BLACK = 0xFF000000, WHITE = 0xFFFFFFFF;
    private static final int[] THEME = Theme.colors(), CODE = CodeView.colors(), LUA = LuaHighlighter.colors(), ICONS = Icons.colors();

    private Palette() {
    }

    static void mono(int f) {
        int text = Theme.mix(f, WHITE, 0.6), muted = Theme.mix(BLACK, f, 0.62), light = Theme.mix(f, WHITE, 0.3);
        Theme.setColors(new int[]{Theme.mix(BLACK, f, 0.05), Theme.mix(BLACK, f, 0.08), Theme.mix(BLACK, f, 0.16), Theme.mix(BLACK, f, 0.36),
                Theme.mix(BLACK, f, 0.04), text, muted, f, Theme.mix(BLACK, f, 0.5), light, light, f, 0xFFFF6A4D, Theme.mix(BLACK, f, 0.03)});
        int bg = Theme.mix(BLACK, f, 0.05);
        CodeView.setColors(new int[]{bg, bg, Theme.mix(BLACK, f, 0.12), Theme.alpha(f, 0x55)});
        // Schlüsselwort, eingebaut, Text, Zahl, Kommentar, Funktion, Konstante, Satzzeichen, Rest
        LuaHighlighter.setColors(new int[]{f, light, 0xFFC9D67A, 0xFFFF9A6C, Theme.mix(BLACK, f, 0.45), light, 0xFFFF9A6C, muted, text});
        Icons.setColors(new int[]{f, light, light, muted});
    }

    static void reset() {
        Theme.setColors(THEME);
        CodeView.setColors(CODE);
        LuaHighlighter.setColors(LUA);
        Icons.setColors(ICONS);
    }
}
