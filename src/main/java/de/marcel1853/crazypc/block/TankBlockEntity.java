package de.marcel1853.crazypc.block;

import de.marcel1853.crazypc.core.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.ArrayList;
import java.util.List;

/**
 * Wassertank: verschmilzt mit Nachbartanks zu einem großen Tank. Das Wasser setzt sich unten ab: der erste Block der
 * Gruppe füllt die Lagen von unten nach oben, so sieht man durch das Glas den Füllstand des ganzen Tanks.
 * Eine Pumpe, die über Wasserleitungen (oder direkt) an einem Tank mit Wasser hängt, braucht keine Quelle daneben.
 * Statt Wasser kann der Tank Kühlflüssigkeit halten (nie beides gemischt); eine Pumpe daran kühlt stärker.
 */
public class TankBlockEntity extends StorageBlockEntity {
    /** Millieimer je Block (16 Eimer). */
    public static final int CAPACITY = 16_000, BUCKET = 1_000;

    private int water;
    private boolean coolant;   // Inhalt ist Kühlflüssigkeit statt Wasser

    public TankBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TANK.get(), pos, state);
    }

    public int water() {
        return water;
    }

    /** Wasser in der ganzen Gruppe. */
    public long total() {
        long t = 0;
        for (TankBlockEntity tk : members(group(), TankBlockEntity.class)) t += tk.water;
        return t;
    }

    @Override
    public boolean coolant() {
        return coolant;
    }

    @Override
    protected int amount() {
        return water;
    }

    @Override
    protected int capacityEach() {
        return CAPACITY;
    }

    public int fill(int amount) {
        return fill(amount, false);
    }

    /** Fügt bis zu amount hinzu (irgendwo in der Gruppe); liefert, wie viel hineinging. Andere Flüssigkeit: 0. */
    public int fill(int amount, boolean asCoolant) {
        List<TankBlockEntity> tanks = members(group(), TankBlockEntity.class);
        for (TankBlockEntity tk : tanks) if (tk.water > 0 && tk.coolant != asCoolant) return 0;
        int left = amount;
        for (TankBlockEntity tk : tanks) {
            int put = Math.min(left, CAPACITY - tk.water);
            if (put <= 0) continue;
            tk.water += put;
            tk.coolant = asCoolant;
            tk.setChanged();
            left -= put;
            if (left == 0) break;
        }
        return amount - left;
    }

    /** Nimmt genau amount heraus, wenn so viel da ist. */
    public boolean drain(int amount) {
        List<TankBlockEntity> tanks = members(group(), TankBlockEntity.class);
        long t = 0;
        for (TankBlockEntity tk : tanks) t += tk.water;
        if (t < amount) return false;
        int left = amount;
        for (int i = tanks.size() - 1; i >= 0 && left > 0; i--) {
            TankBlockEntity tk = tanks.get(i);
            int take = Math.min(left, tk.water);
            tk.water -= take;
            tk.setChanged();
            left -= take;
        }
        return true;
    }

    @Override
    protected void settle(Group g) {
        List<TankBlockEntity> tanks = members(g, TankBlockEntity.class);
        long total = 0;
        boolean cool = false;
        for (TankBlockEntity tk : tanks) {
            total += tk.water;
            if (tk.water > 0 && tk.coolant) cool = true;
        }
        // Lage für Lage von unten auffüllen; innerhalb einer Lage gleich verteilt
        for (int y = g.minY(); y <= g.maxY(); y++) {
            List<TankBlockEntity> layer = new ArrayList<>();
            for (TankBlockEntity tk : tanks) if (tk.worldPosition.getY() == y) layer.add(tk);
            if (layer.isEmpty()) continue;
            long here = Math.min(total, (long) CAPACITY * layer.size());
            total -= here;
            int each = (int) (here / layer.size());
            long rest = here - (long) each * layer.size();
            for (TankBlockEntity tk : layer) {
                int amount = each + (rest > 0 ? 1 : 0);
                if (rest > 0) rest--;
                if (tk.water != amount || tk.coolant != cool) {
                    tk.water = amount;
                    tk.coolant = cool;
                    tk.setChanged();
                }
                // Wasserhöhe in Schritten von 2 Pixeln; ein Rest unter einem Schritt zeigt noch die unterste Stufe
                int h = amount <= 0 ? 0 : Math.max(2, Math.min(16, Math.round(amount * 8f / CAPACITY) * 2));
                tk.setLook(h == 0 ? 0 : h | (cool ? 32 : 0));   // Bit 32: Kühlflüssigkeit
            }
        }
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("Water", water);
        out.putBoolean("Coolant", coolant);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        water = in.getIntOr("Water", 0);
        coolant = in.getBooleanOr("Coolant", false);
    }
}
