package com.simibubi.create.content.logistics.stockTicker;

/** Nur zum Kompilieren: die Namen aus der Mod Create, die CrazyPC benutzt. Landet nicht in der Mod-Datei. */
public abstract class StockCheckingBlockEntity extends com.simibubi.create.foundation.blockEntity.SmartBlockEntity {
    protected StockCheckingBlockEntity() {
    }

    public com.simibubi.create.content.logistics.packager.InventorySummary getAccurateSummary() {
        return null;
    }

    public boolean broadcastPackageRequest(com.simibubi.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour.RequestType type, PackageOrder order, com.simibubi.create.content.logistics.packager.IdentifiedInventory ignored, String address) {
        return false;
    }
}
