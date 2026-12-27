package de.marcel1853.crazypc.robot;

/** Module für die drei Steckplätze des Roboters. */
public enum RobotModule {
    BATTERY("battery");

    public static final int BATTERY_ENERGY = 60_000;

    public final String id;

    RobotModule(String id) {
        this.id = id;
    }
}
