package de.marcel1853.crazypc.conduit;

import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.function.IntSupplier;

/** Filter, Upgrade und Mini-PC des Reiters, der im Anschlussfenster gerade offen ist (nur Server). */
record ConnectorContainer(ConduitBlockEntity conduit, Direction side, IntSupplier type) implements Container {
    @Override
    public int getContainerSize() {
        return ConnectorSettings.SIZE;
    }

    private boolean usable() {
        return ConduitMenu.filters(type.getAsInt()) || type.getAsInt() == ConduitTypes.POWER || type.getAsInt() == ConduitTypes.REDSTONE;
    }

    @Override
    public boolean isEmpty() {
        for (int i = 0; i < ConnectorSettings.SIZE; i++) if (!getItem(i).isEmpty()) return false;
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return usable() ? conduit.settings(conduit.slotOf(type.getAsInt()), side).items.get(slot) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        ItemStack stack = getItem(slot);
        if (stack.isEmpty()) return ItemStack.EMPTY;
        ItemStack out = stack.split(count);
        setChanged();
        return out;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack stack = getItem(slot);
        if (!stack.isEmpty()) setItem(slot, ItemStack.EMPTY);
        return stack;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (!usable()) return;
        conduit.editSettings(type.getAsInt(), side).items.set(slot, stack);
        setChanged();
    }

    @Override
    public void setChanged() {
        conduit.settingsChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return true;   // prüft das Fenster selbst
    }

    @Override
    public void clearContent() {
        for (int i = 0; i < ConnectorSettings.SIZE; i++) if (!getItem(i).isEmpty()) setItem(i, ItemStack.EMPTY);
    }
}
