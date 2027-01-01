package com.simibubi.create.content.fluids.tank;

/** Nur zum Kompilieren: die Namen aus der Mod Create, die CrazyPC benutzt. Landet nicht in der Mod-Datei. */
public class FluidTankBlockEntity extends com.simibubi.create.foundation.blockEntity.SmartBlockEntity {
    protected FluidTankBlockEntity() {
    }

    public BoilerData boiler;

    public FluidTankBlockEntity getControllerBE() {
        return null;
    }

    public int getTotalTankSize() {
        return 0;
    }
}
