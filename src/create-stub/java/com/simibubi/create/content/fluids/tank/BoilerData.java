package com.simibubi.create.content.fluids.tank;

/** Nur zum Kompilieren: die Namen aus der Mod Create, die CrazyPC benutzt. Landet nicht in der Mod-Datei. */
public class BoilerData {
    public boolean passiveHeat;

    public int activeHeat;

    public float waterSupply;

    public int attachedEngines;

    public boolean isActive() {
        return false;
    }

    public int getMaxHeatLevelForBoilerSize(int size) {
        return 0;
    }

    public int getMaxHeatLevelForWaterSupply() {
        return 0;
    }
}
