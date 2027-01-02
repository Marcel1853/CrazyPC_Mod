package de.marcel1853.crazypc.machine;

import net.minecraft.util.StringRepresentable;

import java.util.List;
import java.util.Locale;

/**
 * Die Maschinen: Mahlwerk, Presse, Montageautomat und Harzpresse.
 * Maschinen mit einem Eingang bekommen je Fabrik-Upgrade eine eigene Reihe (Eingang 2i, Ausgang 2i + 1),
 * in den Montageautomaten passt es nicht. Die Upgrade-Plätze liegen ganz hinten.
 */
public enum MachineKind implements StringRepresentable {
    CRUSHER(1, 20, 4, 10), PRESS(1, 20, 2, 25), ASSEMBLER(6, 40, 0, 0), EXTRACTOR(1, 20, 2, 25);

    /** Zahl der Eingangsplätze einer Reihe; der erste Ausgang liegt direkt dahinter. */
    public final int inputs;
    /** Verbrauch in FE je Tick ohne Upgrades, nur während der Arbeit. */
    public final int usage;
    /** So viele Fabrik-Upgrades passen hinein. */
    public final int maxFactory;
    /** Aufschlag in Prozent je Fabrik-Upgrade, zusätzlich zum Strom der weiteren Reihen. */
    private final int extra;
    /** Diese Upgrades passen hinein, in der Reihenfolge ihrer Plätze. */
    public final List<MachineUpgrade> upgrades;

    MachineKind(int inputs, int usage, int maxFactory, int extra) {
        this.inputs = inputs;
        this.usage = usage;
        this.maxFactory = maxFactory;
        this.extra = extra;
        upgrades = maxFactory > 0 ? List.of(MachineUpgrade.SPEED, MachineUpgrade.FACTORY, MachineUpgrade.ECO) : List.of(MachineUpgrade.SPEED, MachineUpgrade.ECO);
    }

    public boolean hasLanes() {
        return inputs == 1;
    }

    public int maxLanes() {
        return hasLanes() ? maxFactory + 1 : 1;
    }

    public int out(int lane) {
        return hasLanes() ? lane * 2 + 1 : inputs;
    }

    /** Plätze aller Reihen ohne die Upgrades. */
    public int slots(int lanes) {
        return hasLanes() ? lanes * 2 : inputs + 1;
    }

    public int upgradeSlot(MachineUpgrade u) {
        return slots(maxLanes()) + upgrades.indexOf(u);
    }

    public int size() {
        return slots(maxLanes()) + upgrades.size();
    }

    /** Verbrauch einer laufenden Reihe in FE je Tick. */
    public int usage(int speed, int factory, int eco) {
        double fe = usage * MachineUpgrade.speed(speed) * (100 + extra * factory) / 100 * (100 - MachineUpgrade.SAVING * eco) / 100;
        return Math.max(1, (int) Math.round(fe));
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
