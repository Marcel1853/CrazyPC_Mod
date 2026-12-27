package de.marcel1853.crazypc.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;
import org.jspecify.annotations.Nullable;

/** Was der Block (Computer oder Server-Rack) für eine Recheneinheit bereitstellt. */
public interface UnitOwner {
    @Nullable Level ownerLevel();

    BlockPos ownerPos();

    Direction ownerFacing();

    SimpleEnergyHandler energy();

    int energyCapacity();

    void markDirty();

    /** Der Computer wurde ein- oder ausgeschaltet (Blockzustand, Lämpchen). */
    void onRunningChanged(ComputerUnit unit, boolean on);

    void notifyRedstone();

    boolean hasSides();

    /** Kreativ-Computer: braucht keinen Strom und wird nicht warm. */
    default boolean creative() {
        return false;
    }

    /** Roboter: links und rechts aus seiner eigenen Sicht statt aus der des Betrachters. */
    default boolean ownView() {
        return false;
    }

    /** Roboter: führt nur das Programm vom Medium aus. */
    default de.marcel1853.crazypc.computer.@Nullable ProgramHost program() {
        return null;
    }

    /** Statt CrazyOS öffnet sich das eigene Fenster (nur mit {@link #program}). */
    default void openWindow(ServerPlayer player) {
    }

    /** Alle Wasserkühler im Block (ein Rack hat mehrere Einschübe). */
    default int totalWaterBlocks(ComputerUnit unit) {
        return unit.waterBlocks();
    }
}
