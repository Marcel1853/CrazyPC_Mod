package com.simibubi.create.foundation.blockEntity;

/** Nur zum Kompilieren: die Namen aus der Mod Create, die CrazyPC benutzt. Landet nicht in der Mod-Datei. */
public abstract class SmartBlockEntity extends SyncedBlockEntity {
    public <T extends com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour> T getBehaviour(com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType<T> type) {
        return null;
    }
}
