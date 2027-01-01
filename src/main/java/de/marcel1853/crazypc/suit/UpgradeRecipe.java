package de.marcel1853.crazypc.suit;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import de.marcel1853.crazypc.core.init.ModRecipes;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;

import java.util.List;

/** Formloses Rezept, das Verzauberungen, Name und Ladung des umgebauten Rüstungsteils behält. */
public class UpgradeRecipe extends ShapelessRecipe {
    private static final MapCodec<UpgradeRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Recipe.CommonInfo.MAP_CODEC.forGetter(r -> r.common), CraftingRecipe.CraftingBookInfo.MAP_CODEC.forGetter(r -> r.book),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(r -> r.out),
            Ingredient.CODEC.listOf(1, 9).fieldOf("ingredients").forGetter(r -> r.parts)).apply(i, UpgradeRecipe::new));
    private static final StreamCodec<RegistryFriendlyByteBuf, UpgradeRecipe> STREAM = StreamCodec.composite(
            Recipe.CommonInfo.STREAM_CODEC, r -> r.common, CraftingRecipe.CraftingBookInfo.STREAM_CODEC, r -> r.book,
            ItemStackTemplate.STREAM_CODEC, r -> r.out, Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list(9)), r -> r.parts, UpgradeRecipe::new);

    private final Recipe.CommonInfo common;
    private final CraftingRecipe.CraftingBookInfo book;
    private final ItemStackTemplate out;
    private final List<Ingredient> parts;

    public UpgradeRecipe(Recipe.CommonInfo common, CraftingRecipe.CraftingBookInfo book, ItemStackTemplate out, List<Ingredient> parts) {
        super(common, book, out, parts);
        this.common = common;
        this.book = book;
        this.out = out;
        this.parts = parts;
    }

    public static RecipeSerializer<UpgradeRecipe> serializer() {
        return new RecipeSerializer<>(CODEC, STREAM);
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        return keep(super.assemble(input), input);
    }

    /** Übernimmt alles, was am Rüstungsteil verändert wurde; Abnutzung und Besatz haben an der Technik-Rüstung keine Wirkung. */
    static ItemStack keep(ItemStack result, CraftingInput input) {
        for (ItemStack s : input.items()) if (s.has(DataComponents.EQUIPPABLE)) result.applyComponents(s.getComponentsPatch());
        result.remove(DataComponents.DAMAGE);
        result.remove(DataComponents.TRIM);
        return result;
    }

    @Override
    @SuppressWarnings("unchecked")
    public RecipeSerializer<ShapelessRecipe> getSerializer() {
        return (RecipeSerializer<ShapelessRecipe>) (RecipeSerializer<?>) ModRecipes.UPGRADE.get();
    }
}
