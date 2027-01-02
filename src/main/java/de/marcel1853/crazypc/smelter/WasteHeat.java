package de.marcel1853.crazypc.smelter;

import de.marcel1853.crazypc.machine.MachineUpgrade;

/**
 * Abwärme für Wärmegeneratoren nebenan. Alle teilen sich, was der Ofen hergibt, und er wird dabei kälter. Was entnommen
 * wird, kostet bei den elektrischen Stufen beim Nachheizen immer mehr Strom, als es bringt; Stufe 1 zahlt mit Brennstoff.
 */
final class WasteHeat {
    private final SmelterBlockEntity be;
    private long tick = -1;
    private int taken;

    WasteHeat(SmelterBlockEntity be) {
        this.be = be;
    }

    /** So viel FE je Tick gibt der Ofen bei seiner Hitze her. Dämmung lässt weniger heraus. */
    int rate() {
        return (int) (be.tier().waste * be.heat / leak());
    }

    private double leak() {
        return 1 + be.count(MachineUpgrade.INSULATION) / 2.0;
    }

    int draw(long now, int want) {
        if (now != tick) {
            tick = now;
            taken = 0;
        }
        int fe = Math.min(want, rate() - taken);
        if (fe <= 0) return 0;
        taken += fe;
        be.cool(fe * leak() / be.tier().wasteFull);
        if (be.tier().burns()) be.fire.owe(fe);
        return fe;
    }
}
