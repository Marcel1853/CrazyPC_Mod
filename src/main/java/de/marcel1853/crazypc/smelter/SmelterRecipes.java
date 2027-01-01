package de.marcel1853.crazypc.smelter;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

/** Was nimmt welche Stufe an? Gilt auf Server und Client. */
public final class SmelterRecipes {
    private SmelterRecipes() {
    }

    /** Das wird daraus; leer, wenn diese Stufe es nicht schmilzt. */
    static ItemStack result(ServerLevel level, SmelterTier tier, ItemStack stack) {
        SingleRecipeInput in = new SingleRecipeInput(stack);
        ItemStack made = level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, in, level).map(r -> r.value().assemble(in, level.registryAccess())).orElse(ItemStack.EMPTY);
        if (!made.isEmpty() || tier.burns()) return made;
        return level.getRecipeManager().getRecipeFor(RecipeType.BLASTING, in, level).map(r -> r.value().assemble(in, level.registryAccess())).orElse(ItemStack.EMPTY);
    }

    public static boolean accepts(Level level, SmelterTier tier, ItemStack stack) {
        SingleRecipeInput in = new SingleRecipeInput(stack);
        return level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, in, level).isPresent()
                || !tier.burns() && level.getRecipeManager().getRecipeFor(RecipeType.BLASTING, in, level).isPresent();
    }
}
