package de.marcel1853.crazypc.computer;

/**
 * Alle Computerteile mit ihren Werten.
 * <p>
 * Hitze: Gleichgewichtstemperatur ≈ 20 °C + 100 · Wärme / Kühlung.
 * Grundkühlung 0,5. Beispiel: CPU Stufe 3 unter Volllast ohne Kühlung ≈ 260 °C (geht kaputt),
 * mit Lüfter + Kühlkörper ≈ 63 °C.
 */
public enum PartKind {
    // ---- Prozessoren: Befehle pro Tick, Strom leer/Volllast (FE/t), Wärme bei Volllast ----
    CPU_1(Slot.CPU, 1) {{ cpu(2_000, 1, 6, 0.30); }},
    CPU_2(Slot.CPU, 2) {{ cpu(6_000, 2, 14, 0.60); }},
    CPU_3(Slot.CPU, 3) {{ cpu(15_000, 4, 30, 1.20); }},

    // ---- Arbeitsspeicher: max. Tabelleneinträge, max. Textlänge, max. Koroutinen, Strom ----
    RAM_1(Slot.RAM, 1) {{ ram(16_384, 256 * 1024, 16, 1); }},
    RAM_2(Slot.RAM, 2) {{ ram(65_536, 1024 * 1024, 48, 2); }},
    RAM_3(Slot.RAM, 3) {{ ram(262_144, 4 * 1024 * 1024, 128, 4); }},

    // ---- Speicher: Kapazität, Strom, Kosten pro Zugriff (Befehle), Wärme ----
    HDD(Slot.STORAGE, 1) {{ storage(2L * 1024 * 1024, 3, 300, 0.02); }},
    SSD(Slot.STORAGE, 2) {{ storage(1024L * 1024, 1, 60, 0.01); }},
    NVME(Slot.STORAGE, 3) {{ storage(4L * 1024 * 1024, 2, 10, 0.08); }},

    // ---- Grafikkarte: Pixel pro Textzelle, Pixel pro Tick, max. Monitore, Hologramm-Teile, Strom leer/Volllast, Wärme bei Volllast ----
    GPU_1(Slot.GPU, 1) {{ gpu(2, 3, 20_000, 2, 100, 1, 4, 0.15); }},
    GPU_2(Slot.GPU, 2) {{ gpu(4, 6, 80_000, 4, 250, 2, 10, 0.35); }},
    GPU_3(Slot.GPU, 3) {{ gpu(6, 9, 250_000, 8, 500, 4, 20, 0.70); }},

    // ---- Soundkarte: max. Boxen, max. Subwoofer, Strom leer / je spielender Box, Wärme beim Abspielen ----
    SOUND_CARD_1(Slot.SOUND, 1) {{ sound(2, 0, 0.5, 0.5, 0.05); }},
    SOUND_CARD_2(Slot.SOUND, 2) {{ sound(4, 1, 1, 0.75, 0.10); }},
    SOUND_CARD_3(Slot.SOUND, 3) {{ sound(8, 2, 2, 1, 0.20); }},

    // ---- Kühlung: Kühlleistung, Strom ----
    FAN(Slot.COOLING, 1) {{ cooler(1.5, 2); }},
    HEATSINK(Slot.COOLING, 1) {{ cooler(0.8, 0); }},
    /** Wasserkühler: kühlt nur, wenn er über Wasserleitungen an einem laufenden Kreislauf hängt (siehe CoolingLoops). */
    WATER_BLOCK(Slot.COOLING, 2) {{ cooler(0, 0); }},

    // ---- Nur im Kreativmodus: sehr stark, ohne Strom und Wärme, brennt nie durch ----
    CREATIVE_CPU(Slot.CPU, 3) {{ cpu(60_000, 0, 0, 0); }},
    CREATIVE_RAM(Slot.RAM, 3) {{ ram(524_288, 8 * 1024 * 1024, 256, 0); }},
    CREATIVE_STORAGE(Slot.STORAGE, 3) {{ storage(64L * 1024 * 1024, 0, 1, 0); }},
    CREATIVE_GPU(Slot.GPU, 3) {{ gpu(6, 9, 1_000_000, 32, 10_000, 0, 0, 0); }},
    CREATIVE_SOUND_CARD(Slot.SOUND, 3) {{ sound(32, 8, 0, 0, 0); }},
    CREATIVE_COOLER(Slot.COOLING, 3) {{ cooler(50, 0); }};

    public enum Slot { CPU, RAM, STORAGE, COOLING, GPU, SOUND }

    public final Slot slot;
    public final int tier;
    // CPU
    public int stepsPerTick;
    public double feIdle, feLoad, heat;
    // RAM
    public int tableLimit, stringLimit, coroutineLimit;
    // Speicher
    public long capacity;
    public int accessCost;
    // Kühlung
    public double cooling;
    // Grafikkarte
    public int cellW, cellH, pixelsPerTick, maxMonitors, holoParts;
    // Soundkarte
    public int maxSpeakers, maxSubwoofers;

    PartKind(Slot slot, int tier) {
        this.slot = slot;
        this.tier = tier;
    }

    public boolean creative() {
        return name().startsWith("CREATIVE_");
    }

    void cpu(int steps, double feIdle, double feLoad, double heat) {
        this.stepsPerTick = steps;
        this.feIdle = feIdle;
        this.feLoad = feLoad;
        this.heat = heat;
    }

    void ram(int tables, int strings, int coroutines, double fe) {
        this.tableLimit = tables;
        this.stringLimit = strings;
        this.coroutineLimit = coroutines;
        this.feIdle = fe;
    }

    void storage(long capacity, double fe, int accessCost, double heat) {
        this.capacity = capacity;
        this.feIdle = fe;
        this.accessCost = accessCost;
        this.heat = heat;
    }

    void gpu(int cellW, int cellH, int pixelsPerTick, int maxMonitors, int holoParts, double feIdle, double feLoad, double heat) {
        this.cellW = cellW;
        this.cellH = cellH;
        this.pixelsPerTick = pixelsPerTick;
        this.maxMonitors = maxMonitors;
        this.holoParts = holoParts;
        this.feIdle = feIdle;
        this.feLoad = feLoad;
        this.heat = heat;
    }

    void sound(int speakers, int subwoofers, double feIdle, double fePerSpeaker, double heat) {
        this.maxSpeakers = speakers;
        this.maxSubwoofers = subwoofers;
        this.feIdle = feIdle;
        this.feLoad = fePerSpeaker;
        this.heat = heat;
    }

    void cooler(double cooling, double fe) {
        this.cooling = cooling;
        this.feIdle = fe;
    }

    /** Name für Lua (z. B. "nvme"). */
    public String luaName() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }
}
