package de.marcel1853.crazypc.machine;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;

import java.util.List;

/** Inhalt der Eingangsplätze einer Maschine (die Reihenfolge spielt keine Rolle). */
public record MachineInput(List<ItemStack> items) implements RecipeInput {
    @Override
    public ItemStack getItem(int index) {
        return items.get(index);
    }

    @Override
    public int size() {
        return items.size();
    }
}
