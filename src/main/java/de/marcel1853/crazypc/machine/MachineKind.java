package de.marcel1853.crazypc.machine;

import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/** Die Maschinen: Mahlwerk, Presse, Montageautomat und Harzpresse. */
public enum MachineKind implements StringRepresentable {
    CRUSHER(1, 20), PRESS(1, 20), ASSEMBLER(6, 40), EXTRACTOR(1, 20);

    /** Zahl der Eingangsplätze; der Ausgang liegt direkt dahinter. */
    public final int inputs;
    /** Verbrauch in FE je Tick, nur während der Arbeit. */
    public final int usage;

    MachineKind(int inputs, int usage) {
        this.inputs = inputs;
        this.usage = usage;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
