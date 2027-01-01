package com.simibubi.create.foundation.blockEntity.behaviour.filtering;

/** Nur zum Kompilieren: die Namen aus der Mod Create, die CrazyPC benutzt. Landet nicht in der Mod-Datei. */
public class FilteringBehaviour extends com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour {
    public static final com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType<FilteringBehaviour> TYPE = null;

    public int count;

    public boolean upTo;

    public boolean setFilter(net.minecraft.core.Direction side, net.minecraft.world.item.ItemStack stack) {
        return false;
    }

    public net.minecraft.world.item.ItemStack getFilter(net.minecraft.core.Direction side) {
        return null;
    }

    public boolean isCountVisible() {
        return false;
    }

    public int getMaxStackSize() {
        return 0;
    }
}
