package de.marcel1853.crazypc.smelter;

import de.marcel1853.crazypc.machine.MachineUpgrade;

import java.util.List;

/** Die drei Stufen des Schmelzofens. Stufe 1 brennt mit Kohle, die anderen beiden heizen mit Strom. */
public enum SmelterTier {
    FURNACE(2, 200, 0, 0, 200, 900, 900, 20, 5_000, MachineUpgrade.SPEED, MachineUpgrade.FUEL),
    BLAST(4, 100, 20, 100, 600, 2400, 1300, 30, 20_000, MachineUpgrade.SPEED, MachineUpgrade.ECO),
    COMPUTER(6, 60, 30, 150, 800, 3600, 1700, 40, 36_000, MachineUpgrade.SPEED, MachineUpgrade.ECO, MachineUpgrade.INSULATION);

    /** Strompuffer und höchste Aufnahme in FE je Tick. */
    public static final int CAPACITY = 40_000, INPUT = 2_000;
    public static final int MAX_ROWS = 6;

    /** Reihen, die gleichzeitig schmelzen, und Ticks je Stück. */
    public final int rows, time;
    /** Strom in FE je Tick: je laufender Reihe und zusätzlich beim Aufheizen. */
    public final int use, heatUse;
    /** Ticks bis zur vollen Hitze und bis er wieder ganz kalt ist. */
    public final int warm, cool;
    /** Höchste Temperatur in °C. */
    public final int degrees;
    /** Abwärme: höchstens so viel FE je Tick bei voller Hitze, und so viel FE steckt insgesamt darin. */
    public final int waste, wasteFull;
    public final List<MachineUpgrade> upgrades;

    SmelterTier(int rows, int time, int use, int heatUse, int warm, int cool, int degrees, int waste, int wasteFull, MachineUpgrade... upgrades) {
        this.rows = rows;
        this.time = time;
        this.use = use;
        this.heatUse = heatUse;
        this.warm = warm;
        this.cool = cool;
        this.degrees = degrees;
        this.waste = waste;
        this.wasteFull = wasteFull;
        this.upgrades = List.of(upgrades);
    }

    public int number() {
        return ordinal() + 1;
    }

    /** Stufe 1: braucht Brennstoff statt Strom. */
    public boolean burns() {
        return this == FURNACE;
    }

    /** Platz für Brennstoff, direkt hinter den Reihen (Eingang 2i, Ausgang 2i + 1); nur bei Stufe 1. */
    public int fuelSlot() {
        return burns() ? rows * 2 : -1;
    }

    public int firstUpgrade() {
        return rows * 2 + (burns() ? 1 : 0);
    }

    public int upgradeSlot(MachineUpgrade u) {
        return firstUpgrade() + upgrades.indexOf(u);
    }

    public int size() {
        return firstUpgrade() + upgrades.size();
    }

    /** Verbrauch einer laufenden Reihe in FE je Tick. */
    public int rowUse(int speed, int eco) {
        return save(use * MachineUpgrade.speed(speed), eco);
    }

    /** Verbrauch der Heizung in FE je Tick, solange sie aufheizt. */
    public int heating(int eco) {
        return save(heatUse, eco);
    }

    private static int save(double fe, int eco) {
        return (int) Math.round(fe * (100 - MachineUpgrade.SAVING * eco) / 100);
    }

    public int temperature(double heat) {
        return (int) Math.round(20 + heat * (degrees - 20));
    }
}
