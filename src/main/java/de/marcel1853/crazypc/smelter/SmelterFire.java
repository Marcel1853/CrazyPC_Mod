package de.marcel1853.crazypc.smelter;

import de.marcel1853.crazypc.block.Fuel;
import de.marcel1853.crazypc.machine.MachineUpgrade;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Das Feuer der Stufe 1. Ein Stück Kohle reicht wie im Ofen für acht Stücke, egal wie viele Reihen laufen und wie schnell. */
final class SmelterFire {
    /** Ein Tick Brenndauer, geteilt in Schritte für Tempo- und Brennstoff-Upgrades. */
    private static final int STEP = 200;
    /** So viel FE Abwärme kostet einen Tick Brenndauer: halb so ergiebig wie ein Kohlegenerator. */
    private static final int WASTE = 20;
    private long burn, total;
    private int owed;

    /** Einen Tick für so viele Reihen brennen; false ohne Brennstoff. */
    boolean burn(ServerLevel level, SmelterBlockEntity be, int rows, int speed, int saver) {
        burn -= (long) owed * STEP / WASTE;
        owed = 0;
        if (burn <= 0) ignite(level, be);
        if (burn <= 0) return false;
        burn -= (long) rows * (2 + speed) * (100 - MachineUpgrade.SAVING * saver);
        return true;
    }

    /** Abwärme, die ein Generator abgezogen hat; zahlt das Feuer, sobald es wieder brennt. */
    void owe(int fe) {
        owed += fe;
    }

    private void ignite(ServerLevel level, SmelterBlockEntity be) {
        int slot = be.tier().fuelSlot();
        ItemStack fuel = be.getItem(slot);
        int duration = fuel.isEmpty() ? 0 : Fuel.duration(level, be, fuel);
        if (duration <= 0) return;
        total = (long) duration * STEP;
        burn += total;
        ItemStack left = Fuel.remainder(fuel);
        fuel.shrink(1);
        if (!left.isEmpty() && fuel.isEmpty()) be.setItem(slot, left);
        else if (!left.isEmpty()) {
            BlockPos p = be.getBlockPos();
            Containers.dropItemStack(level, p.getX() + 0.5, p.getY() + 2, p.getZ() + 0.5, left);
        }
        be.setChanged();
    }

    /** Rest des brennenden Stücks in Promille. */
    int shown() {
        return burn <= 0 || total <= 0 ? 0 : Math.max(1, (int) Math.min(1000, burn * 1000 / total));
    }

    /** So viele Ticks brennt es noch, wenn eine Reihe ohne Upgrades läuft. */
    int ticks() {
        return (int) (Math.max(0, burn) / STEP);
    }

    void save(ValueOutput out) {
        out.putLong("Burn", burn);
        out.putLong("BurnTotal", total);
        out.putInt("Owed", owed);
    }

    void load(ValueInput in) {
        burn = in.getLongOr("Burn", 0);
        total = in.getLongOr("BurnTotal", 0);
        owed = in.getIntOr("Owed", 0);
    }
}
