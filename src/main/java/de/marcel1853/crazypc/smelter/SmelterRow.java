package de.marcel1853.crazypc.smelter;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.BlastingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** Eine Reihe des Schmelzofens: Eingang 2i, Ausgang 2i + 1, eigener Fortschritt. Benutzt die Rezepte von Ofen und Schmelzofen. */
final class SmelterRow {
    private final SmelterTier tier;
    final int in, out;
    private final RecipeManager.CachedCheck<SingleRecipeInput, SmeltingRecipe> smelting = RecipeManager.createCheck(RecipeType.SMELTING);
    private final RecipeManager.CachedCheck<SingleRecipeInput, BlastingRecipe> blasting = RecipeManager.createCheck(RecipeType.BLASTING);
    private @Nullable AbstractCookingRecipe recipe;
    private ItemStack result = ItemStack.EMPTY;
    /** Fortschritt in halben Ticks wie bei den Maschinen, damit jedes Tempo-Upgrade genau 50 % bringt. */
    int work;
    private int need = 1;
    private boolean room;

    SmelterRow(SmelterTier tier, int index) {
        this.tier = tier;
        in = index * 2;
        out = in + 1;
    }

    /** Rezept suchen; nur nötig, wenn sich der Inhalt geändert hat. */
    void find(ServerLevel level, List<ItemStack> items) {
        AbstractCookingRecipe old = recipe;
        recipe = null;
        ItemStack stack = items.get(in);
        if (!stack.isEmpty()) {
            SingleRecipeInput input = new SingleRecipeInput(stack);
            int usual = 200;
            recipe = smelting.getRecipeFor(input, level).map(RecipeHolder::value).orElse(null);
            if (recipe == null && !tier.burns()) {
                recipe = blasting.getRecipeFor(input, level).map(RecipeHolder::value).orElse(null);
                usual = 100;
            }
            if (recipe != null) {
                result = recipe.assemble(input, level.registryAccess());
                need = Math.max(2, 2 * tier.time * recipe.getCookingTime() / usual);
            }
            if (result.isEmpty()) recipe = null;
        }
        // Nach dem Laden der Welt ist old leer, der gespeicherte Fortschritt gilt dann weiter
        if (recipe == null || old != null && old != recipe) work = 0;
        ItemStack there = items.get(out);
        room = recipe != null && (there.isEmpty() || ItemStack.isSameItemSameComponents(there, result) && there.getCount() + result.getCount() <= there.getMaxStackSize());
    }

    boolean ready() {
        return recipe != null && room;
    }

    boolean blocked() {
        return recipe != null && !room;
    }

    /** Einen Tick schmelzen; true, wenn ein Stück fertig wurde. */
    boolean advance(List<ItemStack> items, int speed) {
        work += 2 + speed;
        if (work < need) return false;
        work -= need;   // der Rest zählt fürs nächste Stück
        items.get(in).shrink(1);
        if (items.get(out).isEmpty()) items.set(out, result.copy());
        else items.get(out).grow(result.getCount());
        return true;
    }

    float experience() {
        return recipe == null ? 0 : recipe.getExperience();
    }

    double progress() {
        return recipe == null ? 0 : Math.min(1, work / (double) need);
    }

    /** Für das Fenster: Fortschritt in Promille, −1 ohne Rezept, −2 bei vollem Ausgang. */
    int shown() {
        return recipe == null ? -1 : !room ? -2 : (int) (progress() * 1000);
    }
}
