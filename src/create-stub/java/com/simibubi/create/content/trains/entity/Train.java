package com.simibubi.create.content.trains.entity;

/** Nur zum Kompilieren: die Namen aus der Mod Create, die CrazyPC benutzt. Landet nicht in der Mod-Datei. */
public class Train {
    public double speed;

    public java.util.UUID id;

    public Navigation navigation;

    public com.simibubi.create.content.trains.schedule.ScheduleRuntime runtime;

    public net.minecraft.network.chat.Component name;

    public boolean derailed;

    public int countPlayerPassengers() {
        return 0;
    }

    public boolean hasForwardConductor() {
        return false;
    }

    public boolean hasBackwardConductor() {
        return false;
    }
}
