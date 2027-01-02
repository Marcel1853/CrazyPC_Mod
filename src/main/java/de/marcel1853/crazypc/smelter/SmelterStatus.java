package de.marcel1853.crazypc.smelter;

import java.util.Locale;

/** Was der Schmelzofen gerade tut; Computer bekommen den Namen klein geschrieben. */
public enum SmelterStatus {
    INCOMPLETE("unvollständig"), OFF("aus"), REDSTONE("aus durch Redstone"), IDLE("wartet"), FULL("Ausgang voll"), NO_FUEL("kein Brennstoff"),
    NO_POWER("kein Strom"), HEATING("heizt auf"), WORKING("schmilzt");

    public final String label;

    SmelterStatus(String label) {
        this.label = label;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
