package de.marcel1853.crazypc.port;

import net.minecraft.world.Container;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import org.jspecify.annotations.Nullable;

/** Fenster mit Plätzen; ergänzt das Inventar des Spielers in einem Aufruf. */
public abstract class PortMenu extends AbstractContainerMenu {
    protected PortMenu(@Nullable MenuType<?> type, int id) {
        super(type, id);
    }

    protected void addStandardInventorySlots(Container inv, int x, int y) {
        for (int row = 0; row < 3; row++) for (int c = 0; c < 9; c++) addSlot(new Slot(inv, 9 + row * 9 + c, x + c * 18, y + row * 18));
        for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, x + c * 18, y + 58));
    }
}
