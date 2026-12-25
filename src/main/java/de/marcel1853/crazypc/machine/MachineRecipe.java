package de.marcel1853.crazypc.machine;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import de.marcel1853.crazypc.core.init.ModRecipes;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import de.marcel1853.crazypc.port.ItemStackTemplate;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

import java.util.List;

/** Maschinenrezept: Zutaten mit Anzahl (ohne feste Plätze), Ergebnis und Dauer in Ticks. */
public record MachineRecipe(MachineKind kind, List<SizedIngredient> ingredients, ItemStackTemplate result, int time) implements Recipe<MachineInput> {

    public static RecipeSerializer<MachineRecipe> serializer(MachineKind kind) {
        MapCodec<MachineRecipe> codec = RecordCodecBuilder.mapCodec(i -> i.group(
                SizedIngredient.NESTED_CODEC.listOf(1, kind.inputs).fieldOf("ingredients").forGetter(MachineRecipe::ingredients),
                ItemStackTemplate.CODEC.fieldOf("result").forGetter(MachineRecipe::result),
                Codec.intRange(1, 72_000).optionalFieldOf("time", 100).forGetter(MachineRecipe::time)
        ).apply(i, (in, out, time) -> new MachineRecipe(kind, in, out, time)));
        StreamCodec<RegistryFriendlyByteBuf, MachineRecipe> stream = StreamCodec.composite(
                SizedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()), MachineRecipe::ingredients,
                ItemStackTemplate.STREAM_CODEC, MachineRecipe::result,
                ByteBufCodecs.VAR_INT, MachineRecipe::time,
                (in, out, time) -> new MachineRecipe(kind, in, out, time));
        return new RecipeSerializer<>() {
            @Override
            public MapCodec<MachineRecipe> codec() {
                return codec;
            }

            @Override
            public StreamCodec<RegistryFriendlyByteBuf, MachineRecipe> streamCodec() {
                return stream;
            }
        };
    }

    /** Passt, wenn von jeder Zutat genug da ist und nichts Fremdes in den Plätzen liegt. */
    @Override
    public boolean matches(MachineInput input, Level level) {
        for (ItemStack stack : input.items()) {
            if (!stack.isEmpty() && !uses(stack)) return false;
        }
        for (SizedIngredient in : ingredients) {
            int have = 0;
            for (ItemStack stack : input.items()) if (in.ingredient().test(stack)) have += stack.getCount();
            if (have < in.count()) return false;
        }
        return true;
    }

    /** Ist der Gegenstand eine Zutat dieses Rezepts (Anzahl egal)? */
    public boolean uses(ItemStack stack) {
        for (SizedIngredient in : ingredients) if (in.ingredient().test(stack)) return true;
        return false;
    }

    /** Zutaten aus den Plätzen nehmen (vorher muss {@link #matches} zutreffen). */
    public void consume(List<ItemStack> stacks) {
        for (SizedIngredient in : ingredients) {
            int left = in.count();
            for (ItemStack stack : stacks) {
                if (left <= 0) break;
                if (!in.ingredient().test(stack)) continue;
                int n = Math.min(left, stack.getCount());
                stack.shrink(n);
                left -= n;
            }
        }
    }

    @Override
    public ItemStack assemble(MachineInput input, HolderLookup.Provider lookup) {
        return result.create();
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider lookup) {
        return result.create();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    /** Kein Eintrag im Rezeptbuch von Minecraft; die Rezepte stehen im Wiki und in JEI. */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public boolean showNotification() {
        return false;
    }

    @Override
    public RecipeSerializer<MachineRecipe> getSerializer() {
        return ModRecipes.SERIALIZERS.get(kind).get();
    }

    @Override
    public RecipeType<MachineRecipe> getType() {
        return ModRecipes.TYPES.get(kind).get();
    }
}
