package com.simibubi.create.content.processing.burner;

/** Nur zum Kompilieren: die Namen aus der Mod Create, die CrazyPC benutzt. Landet nicht in der Mod-Datei. */
public class BlazeBurnerBlockEntity extends com.simibubi.create.foundation.blockEntity.SmartBlockEntity {
    protected BlazeBurnerBlockEntity() {
    }

    public int getRemainingBurnTime() {
        return 0;
    }

    public boolean isCreative() {
        return false;
    }

    public BlazeBurnerBlock.HeatLevel getHeatLevelFromBlock() {
        return null;
    }
}
