package de.marcel1853.crazypc.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/**
 * Die ganze Batterie (alle verbundenen Powercells) als Stromspeicher für NeoForge – Leitungen, Adapter und andere Mods
 * (z. B. die Anzeige von Jade) sehen so an jedem Block den Inhalt des ganzen Verbunds.
 */
public record PowerCellEnergy(PowerCellBlockEntity cell) implements EnergyHandler {
    @Override
    public long getAmountAsLong() {
        return cell.getLevel() == null ? cell.energy.getAmountAsLong() : cell.snapshot().amount();
    }

    @Override
    public long getCapacityAsLong() {
        return cell.getLevel() == null ? PowerCellBlockEntity.CAPACITY : cell.snapshot().capacity();
    }

    @Override
    public int insert(int amount, TransactionContext tx) {
        return move(amount, tx, true);
    }

    @Override
    public int extract(int amount, TransactionContext tx) {
        return move(amount, tx, false);
    }

    /** Erst dieser Block, dann die übrigen der Batterie, zusammen höchstens so viel wie bei einer einzelnen Powercell. */
    private int move(int amount, TransactionContext tx, boolean in) {
        int max = Math.min(amount, PowerCellBlockEntity.RATE);
        int moved = in ? cell.energy.insert(max, tx) : cell.energy.extract(max, tx);
        Level level = cell.getLevel();
        if (moved >= max || level == null) return moved;
        for (BlockPos p : cell.group().members()) {
            if (p.equals(cell.getBlockPos()) || !level.isLoaded(p) || !(level.getBlockEntity(p) instanceof PowerCellBlockEntity c)) continue;
            moved += in ? c.energy.insert(max - moved, tx) : c.energy.extract(max - moved, tx);
            if (moved >= max) break;
        }
        return moved;
    }
}
