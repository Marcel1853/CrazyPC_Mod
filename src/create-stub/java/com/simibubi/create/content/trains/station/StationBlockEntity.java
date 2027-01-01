package com.simibubi.create.content.trains.station;

/** Nur zum Kompilieren: die Namen aus der Mod Create, die CrazyPC benutzt. Landet nicht in der Mod-Datei. */
public class StationBlockEntity extends com.simibubi.create.foundation.blockEntity.SmartBlockEntity {
    protected StationBlockEntity() {
    }

    public GlobalStation getStation() {
        return null;
    }

    public boolean updateName(String name) {
        return false;
    }

    public boolean isAssembling() {
        return false;
    }

    public boolean enterAssemblyMode(net.minecraft.server.level.ServerPlayer by) {
        return false;
    }

    public boolean exitAssemblyMode() {
        return false;
    }

    public boolean tryDisassembleTrain(net.minecraft.server.level.ServerPlayer by) {
        return false;
    }

    public void assemble(java.util.UUID owner) {
    }
}
