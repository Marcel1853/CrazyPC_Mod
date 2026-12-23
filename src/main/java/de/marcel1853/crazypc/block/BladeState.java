package de.marcel1853.crazypc.block;

import net.minecraft.util.StringRepresentable;

/** Zustand eines Einschubs im Server-Rack (für das Modell: leer, steckt aus, läuft). */
public enum BladeState implements StringRepresentable {
    EMPTY("empty"), OFF("off"), ON("on");

    private final String name;

    BladeState(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
