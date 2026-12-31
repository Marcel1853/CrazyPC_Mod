package de.marcel1853.crazypc.suit;

import com.mojang.serialization.MapCodec;
import de.marcel1853.crazypc.core.init.ModRecipes;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;

/** Formloses Rezept, das Verzauberungen, Name und Ladung des umgebauten Rüstungsteils behält. */
public class UpgradeRecipe extends ShapelessRecipe {
    private UpgradeRecipe(ShapelessRecipe r) {
        super(r.getGroup(), r.category(), r.getResultItem(null), r.getIngredients());
    }

    /** Gelesen und gesendet wie ein gewöhnliches formloses Rezept. */
    public static RecipeSerializer<UpgradeRecipe> serializer() {
        MapCodec<UpgradeRecipe> codec = RecipeSerializer.SHAPELESS_RECIPE.codec().xmap(UpgradeRecipe::new, r -> r);
        StreamCodec<RegistryFriendlyByteBuf, UpgradeRecipe> stream = RecipeSerializer.SHAPELESS_RECIPE.streamCodec().map(UpgradeRecipe::new, r -> r);
        return new RecipeSerializer<>() {
            @Override
            public MapCodec<UpgradeRecipe> codec() {
                return codec;
            }

            @Override
            public StreamCodec<RegistryFriendlyByteBuf, UpgradeRecipe> streamCodec() {
                return stream;
            }
        };
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return keep(super.assemble(input, registries), input);
    }

    /** Übernimmt alles, was am Rüstungsteil verändert wurde; Abnutzung und Besatz haben an der Technik-Rüstung keine Wirkung. */
    static ItemStack keep(ItemStack result, CraftingInput input) {
        for (ItemStack s : input.items()) if (s.getItem() instanceof ArmorItem || s.getItem() instanceof SuitItem) result.applyComponents(s.getComponentsPatch());
        result.remove(DataComponents.DAMAGE);
        result.remove(DataComponents.TRIM);
        return result;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.UPGRADE.get();
    }
}
