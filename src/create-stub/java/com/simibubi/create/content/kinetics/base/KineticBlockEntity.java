package com.simibubi.create.content.kinetics.base;

/** Nur zum Kompilieren: die Namen aus der Mod Create, die CrazyPC benutzt. Landet nicht in der Mod-Datei. */
public class KineticBlockEntity extends com.simibubi.create.foundation.blockEntity.SmartBlockEntity {
    protected KineticBlockEntity() {
    }

    public float getSpeed() {
        return 0;
    }

    public boolean isOverStressed() {
        return false;
    }

    public boolean hasNetwork() {
        return false;
    }

    public com.simibubi.create.content.kinetics.KineticNetwork getOrCreateNetwork() {
        return null;
    }
}
