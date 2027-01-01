package de.marcel1853.crazypc.smelter;

import java.util.Locale;

/** Wie Redstone den Ofen schaltet. */
public enum RedstoneMode {
    STOP("Redstone: Signal hält ihn an"), START("Redstone: läuft nur mit Signal"), IGNORE("Redstone: egal");

    public final String label;

    RedstoneMode(String label) {
        this.label = label;
    }

    boolean allows(boolean signal) {
        return this == IGNORE || signal == (this == START);
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
