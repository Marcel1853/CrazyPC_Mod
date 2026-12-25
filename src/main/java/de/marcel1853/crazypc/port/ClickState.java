package de.marcel1853.crazypc.port;

import net.minecraft.Util;

/** Was 1.21.1 den Fenstern nicht mitteilt: Doppelklicks und Zeichen aus zwei Hälften (Emojis). */
final class ClickState {
    private long last;
    private int button = -1;
    private char high;

    boolean isDouble(int b) {
        long now = Util.getMillis();
        boolean twice = b == button && now - last < 250;
        button = b;
        last = twice ? 0 : now;
        return twice;
    }

    /** Ganzes Zeichen oder −1, solange die zweite Hälfte fehlt. */
    int codepoint(char c) {
        if (Character.isHighSurrogate(c)) {
            high = c;
            return -1;
        }
        int code = Character.isLowSurrogate(c) && high != 0 ? Character.toCodePoint(high, c) : c;
        high = 0;
        return code;
    }
}
