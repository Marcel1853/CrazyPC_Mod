package com.simibubi.create.content.trains.signal;

/** Nur zum Kompilieren: die Namen aus der Mod Create, die CrazyPC benutzt. Landet nicht in der Mod-Datei. */
public class SignalBlockEntity extends com.simibubi.create.foundation.blockEntity.SmartBlockEntity {
    protected SignalBlockEntity() {
    }

    public enum SignalState {
        RED, YELLOW, GREEN, INVALID
    }

    public SignalState getState() {
        return null;
    }
}
