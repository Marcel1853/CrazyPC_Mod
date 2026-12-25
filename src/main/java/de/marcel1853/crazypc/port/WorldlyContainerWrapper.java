package de.marcel1853.crazypc.port;

import net.minecraft.core.Direction;
import net.minecraft.world.WorldlyContainer;
import org.jspecify.annotations.Nullable;

/** Behälter, der nicht an jeder Seite alles annimmt oder hergibt (Maschinen, Generator, Drucker). */
public class WorldlyContainerWrapper extends VanillaContainerWrapper {
    private final WorldlyContainer sided;
    private final @Nullable Direction side;
    private final VanillaContainerWrapper plain;   // ohne Seite, mit echten Platznummern

    public WorldlyContainerWrapper(WorldlyContainer box, @Nullable Direction side) {
        super(box);
        sided = box;
        plain = new VanillaContainerWrapper(box);
        this.side = side;
    }

    private int slot(int index) {
        return side == null ? index : sided.getSlotsForFace(side)[index];
    }

    @Override
    public int size() {
        return side == null ? super.size() : sided.getSlotsForFace(side).length;
    }

    @Override
    public ItemResource getResource(int index) {
        return super.getResource(slot(index));
    }

    @Override
    public long getAmountAsLong(int index) {
        return super.getAmountAsLong(slot(index));
    }

    @Override
    public boolean isValid(int index, ItemResource r) {
        return allowed(slot(index), r);
    }

    private boolean allowed(int slot, ItemResource r) {
        return super.isValid(slot, r) && (side == null || sided.canPlaceItemThroughFace(slot, r.toStack(), side));
    }

    @Override
    public int insert(int index, ItemResource r, int amount, TransactionContext tx) {
        return isValid(index, r) ? plain.insert(slot(index), r, amount, tx) : 0;
    }

    @Override
    public int extract(int index, ItemResource r, int amount, TransactionContext tx) {
        int slot = slot(index);
        if (side != null && !sided.canTakeItemThroughFace(slot, r.toStack(), side)) return 0;
        return plain.extract(slot, r, amount, tx);
    }
}
