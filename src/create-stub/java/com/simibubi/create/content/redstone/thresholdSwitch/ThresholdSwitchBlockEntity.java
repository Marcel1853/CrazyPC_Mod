package com.simibubi.create.content.redstone.thresholdSwitch;

/** Nur zum Kompilieren: die Namen aus der Mod Create, die CrazyPC benutzt. Landet nicht in der Mod-Datei. */
public class ThresholdSwitchBlockEntity extends com.simibubi.create.foundation.blockEntity.SmartBlockEntity {
    protected ThresholdSwitchBlockEntity() {
    }

    public int onWhenAbove;

    public int offWhenBelow;

    public int currentLevel;

    public int getMinLevel() {
        return 0;
    }

    public int getMaxLevel() {
        return 0;
    }

    public boolean isPowered() {
        return false;
    }

    public void setInverted(boolean inverted) {
    }
}
