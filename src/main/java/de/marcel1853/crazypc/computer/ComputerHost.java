package de.marcel1853.crazypc.computer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * Wo ein {@link Computer} „wohnt“: ein Computerblock oder ein Einschub (Blade) im Server-Rack.
 * Der Computer greift nur über diese Schnittstelle auf Welt, Strom und Teile zu.
 */
public interface ComputerHost {
    @Nullable Level getLevel();

    BlockPos getBlockPos();

    Direction getFacing();

    int getComputerId();

    @Nullable String getLabel();

    void setLabel(@Nullable String label);

    Hardware readHardware();

    boolean hasEnergyFor(double perTick);

    boolean isOverheated();

    void onComputerStateChanged();

    void playSound(SoundEvent sound);

    void notifyRedstoneChanged();

    double getTemperature();

    int getEnergyStored();

    int getEnergyCapacity();

    double getEnergyUsage();

    /** Anteil von {@link #getEnergyUsage}, den Monitore, Laufwerke und andere Geräte am Computer brauchen. */
    default double getDeviceUsage() {
        return 0;
    }

    /** Ein Programm hat eine Lua-Datei geschrieben, z. B. der Editor im Terminal (für den Erfolg). */
    default void programSaved() {
    }

    /** Die HDD ist abgestürzt: Wer danebensteht, bekommt den Erfolg. */
    default void hddCrashed() {
    }

    /** Wer ihn gesetzt hat; mit dessen Erlaubnis geht er ins Internet. */
    default de.marcel1853.crazypc.security.PlayerRef placedBy() {
        return de.marcel1853.crazypc.security.PlayerRef.NONE;
    }

    /** -1 = eigener Computerblock, 0–3 = Einschub im Server-Rack. */
    int hostSlot();

    /** Links und rechts aus Sicht des Geräts selbst (Roboter) statt aus Sicht des Betrachters. */
    default boolean ownView() {
        return false;
    }

    /** Roboter: nur das Programm vom Medium statt CrazyOS. Sonst null. */
    default @Nullable ProgramHost program() {
        return null;
    }

    /** Sieht dieser Rechner Geräte an Kabeln, die neben ihm liegen? */
    default boolean wired() {
        return true;
    }

    /** Nur Computerblöcke haben Seiten mit Redstone und direkt angrenzender Peripherie. */
    boolean hasSides();
}
