package de.marcel1853.crazypc.computer;

import java.util.List;

/** Momentaufnahme der eingebauten Teile eines Computers. */
public record Hardware(PartKind cpu, List<PartKind> ram, PartKind storage, int storageId, List<PartKind> cooling, PartKind gpu,
                       PartKind sound) {

    public int stepsPerTick() {
        return cpu == null ? 0 : cpu.stepsPerTick;
    }

    public int tableLimit() {
        return ram.stream().mapToInt(r -> r.tableLimit).sum();
    }

    public int stringLimit() {
        return ram.stream().mapToInt(r -> r.stringLimit).sum();
    }

    public int coroutineLimit() {
        return ram.stream().mapToInt(r -> r.coroutineLimit).sum();
    }

    /** Geschätzte RAM-Größe in Bytes (für die Auslastungsanzeige). */
    public long ramBytes() {
        return (long) tableLimit() * 48L;
    }

    public int accessCost() {
        return storage == null ? 50 : storage.accessCost;
    }

    /** Stufe der Grafikkarte (0 = keine). */
    public int gpuTier() {
        return gpu == null ? 0 : gpu.tier;
    }

    /** Wie viele Monitore der Computer gleichzeitig ansteuern kann (ohne Grafikkarte 1). */
    public int maxMonitors() {
        return gpu == null ? 1 : gpu.maxMonitors;
    }

    /** Stufe der Soundkarte (0 = keine: nur Töne über die Lautsprecher, keine Musik). */
    public int soundTier() {
        return sound == null ? 0 : sound.tier;
    }

    /** Stromverbrauch in FE/Tick bei gegebener CPU-Auslastung (0..1). */
    public double energyPerTick(double cpuLoad) {
        return energyPerTick(cpuLoad, 0);
    }

    /** Stromverbrauch inklusive Soundkarte (boxes = Boxen und Subwoofer, die gerade Musik spielen). */
    public double energyPerTick(double cpuLoad, double gpuLoad, int boxes) {
        double fe = energyPerTick(cpuLoad, gpuLoad);
        if (sound != null) fe += sound.feIdle + sound.feLoad * boxes;
        return fe;
    }

    /** Stromverbrauch in FE/Tick bei gegebener CPU- und GPU-Auslastung (0..1). */
    public double energyPerTick(double cpuLoad, double gpuLoad) {
        double fe = 0;
        if (gpu != null) fe += gpu.feIdle + gpu.feLoad * gpuLoad;
        if (cpu != null) fe += cpu.feIdle + cpu.feLoad * cpuLoad;
        for (PartKind r : ram) fe += r.feIdle;
        if (storage != null) fe += storage.feIdle;
        for (PartKind c : cooling) fe += c.feIdle;
        return fe;
    }

    /** Wärmeerzeugung pro Tick bei gegebener CPU-Auslastung. */
    public double heatPerTick(double cpuLoad) {
        return heatPerTick(cpuLoad, 0);
    }

    /** Wärmeerzeugung pro Tick bei gegebener CPU- und GPU-Auslastung. */
    public double heatPerTick(double cpuLoad, double gpuLoad) {
        double h = 0;
        if (gpu != null) h += gpu.heat * (0.1 + 0.9 * gpuLoad);
        if (cpu != null) h += cpu.heat * (0.1 + 0.9 * cpuLoad);
        if (storage != null) h += storage.heat;
        return h;
    }

    /** Wärme inklusive Soundkarte, solange Musik läuft. */
    public double heatPerTick(double cpuLoad, double gpuLoad, boolean music) {
        return heatPerTick(cpuLoad, gpuLoad) + (sound != null && music ? sound.heat : 0);
    }

    public double coolingPower() {
        return cooling.stream().mapToDouble(c -> c.cooling).sum();
    }
}
