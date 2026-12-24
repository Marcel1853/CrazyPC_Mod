package de.marcel1853.crazypc.core.init;

import de.marcel1853.crazypc.CrazyPC;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Kühlflüssigkeit als richtige Flüssigkeit, damit Anzeigen (Jade), Tanks und Rohre anderer Mods sie kennen. Nur in Tanks, nicht in der Welt. */
public final class ModFluids {
    private ModFluids() {
    }

    private static final DeferredRegister<FluidType> TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, CrazyPC.MODID);
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, CrazyPC.MODID);

    private static final DeferredHolder<FluidType, FluidType> COOLANT_TYPE = TYPES.register("coolant", () -> new FluidType(FluidType.Properties.create()));
    public static final DeferredHolder<Fluid, FlowingFluid> COOLANT = FLUIDS.register("coolant", () -> new BaseFlowingFluid.Source(coolant()));
    public static final DeferredHolder<Fluid, FlowingFluid> FLOWING_COOLANT = FLUIDS.register("flowing_coolant", () -> new BaseFlowingFluid.Flowing(coolant()));

    private static BaseFlowingFluid.Properties coolant() {
        return new BaseFlowingFluid.Properties(COOLANT_TYPE, COOLANT, FLOWING_COOLANT);
    }

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        FLUIDS.register(bus);
    }
}
