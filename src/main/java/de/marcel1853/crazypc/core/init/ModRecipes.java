package de.marcel1853.crazypc.core.init;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.machine.MachineKind;
import de.marcel1853.crazypc.machine.MachineRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.Map;

/** Rezeptarten der Maschinen (crazypc:crusher, crazypc:press, crazypc:assembler, crazypc:extractor). */
public final class ModRecipes {
    private ModRecipes() {
    }

    private static final DeferredRegister<RecipeType<?>> TYPE = DeferredRegister.create(Registries.RECIPE_TYPE, CrazyPC.MODID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZER = DeferredRegister.create(Registries.RECIPE_SERIALIZER, CrazyPC.MODID);

    public static final Map<MachineKind, DeferredHolder<RecipeType<?>, RecipeType<MachineRecipe>>> TYPES = new EnumMap<>(MachineKind.class);
    public static final Map<MachineKind, DeferredHolder<RecipeSerializer<?>, RecipeSerializer<MachineRecipe>>> SERIALIZERS = new EnumMap<>(MachineKind.class);

    /** Umbau, der Verzauberungen behält (crazypc:upgrade). */
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<de.marcel1853.crazypc.suit.UpgradeRecipe>> UPGRADE =
            SERIALIZER.register("upgrade", de.marcel1853.crazypc.suit.UpgradeRecipe::serializer);

    static {
        for (MachineKind kind : MachineKind.values()) {
            TYPES.put(kind, TYPE.register(kind.getSerializedName(), id -> RecipeType.simple(id)));
            SERIALIZERS.put(kind, SERIALIZER.register(kind.getSerializedName(), () -> MachineRecipe.serializer(kind)));
        }
    }

    public static void register(IEventBus bus) {
        TYPE.register(bus);
        SERIALIZER.register(bus);
    }
}
