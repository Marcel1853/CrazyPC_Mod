package de.marcel1853.crazypc.computer;

import java.util.Comparator;
import java.util.List;

/**
 * Momentaufnahme der eingebauten Teile eines Computers samt Erweiterungsblock (expansion = nur dessen Teile, storage2 = dessen
 * Laufwerk). Mehrere Grafik- und Soundkarten zählen zusammen, die beste bestimmt die Stufe.
 */
public record Hardware(PartKind cpu, List<PartKind> ram, PartKind storage, int storageId, List<PartKind> cooling, List<PartKind> gpus,
                       List<PartKind> sounds, PartKind storage2, int storage2Id, List<PartKind> expansion) {

    private static PartKind best(List<PartKind> cards) {
        return cards.stream().max(Comparator.<PartKind>comparingInt(k -> k.tier).thenComparing(PartKind::creative)).orElse(null);
    }

    public PartKind gpu() {
        return best(gpus);
    }

    public PartKind sound() {
        return best(sounds);
    }

    public int pixelsPerTick() {
        return gpus.stream().mapToInt(g -> g.pixelsPerTick).sum();
    }

    public int holoParts() {
        return gpus.stream().mapToInt(g -> g.holoParts).sum();
    }

    public int maxSpeakers() {
        return sounds.stream().mapToInt(k -> k.maxSpeakers).sum();
    }

    public int maxSubwoofers() {
        return sounds.stream().mapToInt(k -> k.maxSubwoofers).sum();
    }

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
        return gpus.isEmpty() ? 0 : gpu().tier;
    }

    /** Wie viele Monitore der Computer gleichzeitig ansteuern kann (ohne Grafikkarte 1). */
    public int maxMonitors() {
        return gpus.isEmpty() ? 1 : gpus.stream().mapToInt(g -> g.maxMonitors).sum();
    }

    /** Stufe der Soundkarte (0 = keine: nur Töne über die Lautsprecher, keine Musik). */
    public int soundTier() {
        return sounds.isEmpty() ? 0 : sound().tier;
    }

    /** Stromverbrauch in FE/Tick bei gegebener CPU-Auslastung (0..1). */
    public double energyPerTick(double cpuLoad) {
        return energyPerTick(cpuLoad, 0);
    }

    /** Stromverbrauch inklusive Soundkarte (boxes = Boxen und Subwoofer, die gerade Musik spielen). */
    public double energyPerTick(double cpuLoad, double gpuLoad, int boxes) {
        double fe = energyPerTick(cpuLoad, gpuLoad);
        for (PartKind k : sounds) fe += k.feIdle;
        if (!sounds.isEmpty()) fe += sound().feLoad * boxes;
        return fe;
    }

    /** Stromverbrauch in FE/Tick bei gegebener CPU- und GPU-Auslastung (0..1). */
    public double energyPerTick(double cpuLoad, double gpuLoad) {
        double fe = 0;
        for (PartKind g : gpus) fe += g.feIdle + g.feLoad * gpuLoad;
        if (cpu != null) fe += cpu.feIdle + cpu.feLoad * cpuLoad;
        for (PartKind r : ram) fe += r.feIdle;
        if (storage != null) fe += storage.feIdle;
        if (storage2 != null) fe += storage2.feIdle;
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
        for (PartKind g : gpus) h += g.heat * (0.1 + 0.9 * gpuLoad);
        if (cpu != null) h += cpu.heat * (0.1 + 0.9 * cpuLoad);
        if (storage != null) h += storage.heat;
        if (storage2 != null) h += storage2.heat;
        return h;
    }

    /** Wärme inklusive Soundkarte, solange Musik läuft. */
    public double heatPerTick(double cpuLoad, double gpuLoad, boolean music) {
        return heatPerTick(cpuLoad, gpuLoad) + (music ? sounds.stream().mapToDouble(k -> k.heat).sum() : 0);
    }

    public double coolingPower() {
        return cooling.stream().mapToDouble(c -> c.cooling).sum();
    }
}
