package de.marcel1853.crazypc.robot;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.lua.LuaTable;
import de.marcel1853.crazypc.station.Nearby;
import de.marcel1853.crazypc.station.SensorScan;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

/** Sensor-Modul: sucht Blöcke, Tiere und Monster. Die Orte gibt es zusätzlich aus Sicht des Roboters. */
final class RobotSensor {
    static final int MAX = 8, ENERGY = 20, TICKS = 20, RANGE = 16;

    private RobotSensor() {
    }

    /** Blöcke suchen; der Text ist der Grund, warum es nicht geht. */
    static Object scan(ServerLevel level, RobotCore core, int radius, String what) {
        if (core.modules(RobotModule.SENSOR) == 0) return tr("Dafür fehlt das Sensor-Modul");
        if (!core.pay(ENERGY * radius)) return tr("Zu wenig Strom");
        BlockPos at = core.be.getBlockPos();
        return ownView(core, SensorScan.table(level, at, SensorScan.find(level, at, radius, Nearby.block(what))));
    }

    static Object entities(ServerLevel level, RobotCore core, double range, String only) {
        if (core.modules(RobotModule.SENSOR) == 0) return tr("Dafür fehlt das Sensor-Modul");
        return ownView(core, SensorScan.entities(level, core.be.getBlockPos(), Math.min(RANGE, range), only));
    }

    /** front, right und up: so viele Blöcke nach vorn, rechts und oben. */
    private static LuaTable ownView(RobotCore core, LuaTable list) {
        Direction front = core.be.getFacing(), right = front.getClockWise();
        for (int i = 1; list.get((double) i) instanceof LuaTable e; i++) {
            double x = (Double) e.get("x"), z = (Double) e.get("z");
            e.put("front", x * front.getStepX() + z * front.getStepZ());
            e.put("right", x * right.getStepX() + z * right.getStepZ());
            e.put("up", e.get("y"));
        }
        return list;
    }
}
