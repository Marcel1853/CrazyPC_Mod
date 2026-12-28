package de.marcel1853.crazypc.robot;

import net.minecraft.world.item.Item;

/** Ein Modul zum Einstecken links, rechts oder hinten am Roboter. */
public class RobotModuleItem extends de.marcel1853.crazypc.port.PortItem {
    public final RobotModule module;

    public RobotModuleItem(Properties p, RobotModule module) {
        super(p);
        this.module = module;
    }
}
