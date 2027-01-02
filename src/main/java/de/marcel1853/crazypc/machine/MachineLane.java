package de.marcel1853.crazypc.machine;

import de.marcel1853.crazypc.core.init.ModRecipes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** Eine Reihe einer Maschine: eigene Eingänge, eigener Ausgang, eigenes Rezept und eigener Fortschritt. */
final class MachineLane {
    private final MachineKind kind;
    private final int index;
    @Nullable MachineRecipe recipe;
    /** Fortschritt in halben Ticks, damit jedes Tempo-Upgrade genau 50 % bringt. */
    int work;
    /** Passt das Ergebnis noch in den Ausgang? */
    private boolean room;

    MachineLane(MachineKind kind, int index) {
        this.kind = kind;
        this.index = index;
    }

    List<ItemStack> inputs(List<ItemStack> items) {
        int first = kind.hasLanes() ? index * 2 : 0;
        return items.subList(first, first + kind.inputs);
    }

    /** Passendes Rezept suchen; nur nötig, wenn sich der Inhalt geändert hat. */
    void find(ServerLevel level, List<ItemStack> items) {
        MachineRecipe old = recipe;
        List<ItemStack> in = inputs(items);
        recipe = in.stream().allMatch(ItemStack::isEmpty) ? null : level.getRecipeManager()
                .getRecipeFor(ModRecipes.TYPES.get(kind).get(), new MachineInput(in), level).map(RecipeHolder::value).orElse(null);
        // Nach dem Laden der Welt ist old leer, der gespeicherte Fortschritt gilt dann weiter
        if (recipe == null || old != null && old != recipe) work = 0;
        room = recipe != null && fits(items.get(kind.out(index)), recipe.result().create());
    }

    private static boolean fits(ItemStack out, ItemStack add) {
        return out.isEmpty() || ItemStack.isSameItemSameComponents(out, add) && out.getCount() + add.getCount() <= out.getMaxStackSize();
    }

    boolean ready() {
        return recipe != null && room;
    }

    /** Einen Tick arbeiten; true, wenn dabei etwas fertig wurde. */
    boolean advance(List<ItemStack> items, int speed) {
        work += 2 + speed;
        if (recipe == null || work < recipe.time() * 2) return false;
        ItemStack add = recipe.result().create();
        recipe.consume(inputs(items));
        int slot = kind.out(index);
        if (items.get(slot).isEmpty()) items.set(slot, add);
        else items.get(slot).grow(add.getCount());
        work = 0;
        return true;
    }

    void clear() {
        recipe = null;
        work = 0;
    }

    /** Für das Fenster: Fortschritt in Promille, −1 ohne Rezept, −2 bei vollem Ausgang. */
    int shown() {
        return recipe == null ? -1 : !room ? -2 : Math.min(1000, work * 500 / recipe.time());
    }
}
