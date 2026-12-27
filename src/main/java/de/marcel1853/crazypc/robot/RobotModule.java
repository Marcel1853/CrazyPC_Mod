package de.marcel1853.crazypc.robot;

/** Module für die drei Steckplätze des Roboters. */
public enum RobotModule {
    BATTERY("battery"), RADIO("radio"), CHUNKS("chunks"), SENSOR("sensor");

    public static final int BATTERY_ENERGY = 60_000, CHUNKS_USE = 10;

    public final String id;

    RobotModule(String id) {
        this.id = id;
    }
}
