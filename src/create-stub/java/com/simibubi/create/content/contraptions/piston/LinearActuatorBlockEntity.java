package com.simibubi.create.content.contraptions.piston;

/** Nur zum Kompilieren: die Namen aus der Mod Create, die CrazyPC benutzt. Landet nicht in der Mod-Datei. */
public abstract class LinearActuatorBlockEntity extends com.simibubi.create.content.kinetics.base.KineticBlockEntity {
    protected LinearActuatorBlockEntity() {
    }

    public float offset;

    public boolean running;

    public boolean assembleNextTick;

    public abstract void disassemble();
}
