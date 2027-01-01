package com.simibubi.create.foundation.blockEntity;

/** Nur zum Kompilieren: die Namen aus der Mod Create, die CrazyPC benutzt. Landet nicht in der Mod-Datei. */
public abstract class SyncedBlockEntity extends net.minecraft.world.level.block.entity.BlockEntity {
    protected SyncedBlockEntity() {
        super(null, null, null);
    }

    public void notifyUpdate() {
    }
}
