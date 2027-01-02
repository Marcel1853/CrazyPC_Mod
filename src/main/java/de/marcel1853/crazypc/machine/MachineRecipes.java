package de.marcel1853.crazypc.machine;

import de.marcel1853.crazypc.core.init.ModRecipes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;

import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.List;

/** Zugriff auf die Maschinenrezepte. Der Client bekommt sie beim Beitritt vom Server geschickt (für Fenster und JEI). */
public final class MachineRecipes {
    private MachineRecipes() {
    }

    private static @Nullable RecipeManager client;

    public static void setClient(@Nullable RecipeManager map) {
        client = map;
    }

    public static List<RecipeHolder<MachineRecipe>> onClient(MachineKind kind) {
        return client == null ? List.of() : client.getAllRecipesFor(ModRecipes.TYPES.get(kind).get());
    }

    /** Kommt der Gegenstand in irgendeinem Rezept dieser Maschine vor? */
    public static boolean accepts(Level level, MachineKind kind, ItemStack stack) {
        for (RecipeHolder<MachineRecipe> r : all(level, kind)) if (r.value().uses(stack)) return true;
        return false;
    }

    /** So viel von diesem Gegenstand braucht ein Durchgang. */
    public static int unit(Level level, MachineKind kind, ItemStack stack) {
        for (RecipeHolder<MachineRecipe> r : all(level, kind)) {
            for (var in : r.value().ingredients()) if (in.ingredient().test(stack)) return in.count();
        }
        return 1;
    }

    /** Das wird aus diesem Gegenstand; leer, wenn kein Rezept ihn nimmt. */
    public static ItemStack result(Level level, MachineKind kind, ItemStack stack) {
        for (RecipeHolder<MachineRecipe> r : all(level, kind)) if (r.value().uses(stack)) return r.value().result().create();
        return ItemStack.EMPTY;
    }

    private static Collection<RecipeHolder<MachineRecipe>> all(Level level, MachineKind kind) {
        return level.getRecipeManager().getAllRecipesFor(ModRecipes.TYPES.get(kind).get());
    }
}
