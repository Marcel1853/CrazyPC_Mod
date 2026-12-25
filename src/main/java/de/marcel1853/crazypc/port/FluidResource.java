package de.marcel1853.crazypc.port;

import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;

/** Eine Flüssigkeit mit ihren Eigenschaften, ohne Menge. */
public final class FluidResource {
    public static final FluidResource EMPTY = new FluidResource(FluidStack.EMPTY);
    private final FluidStack one;

    private FluidResource(FluidStack one) {
        this.one = one;
    }

    public static FluidResource of(FluidStack s) {
        return s.isEmpty() ? EMPTY : new FluidResource(s.copyWithAmount(1));
    }

    public static FluidResource of(Fluid f) {
        return f == Fluids.EMPTY ? EMPTY : new FluidResource(new FluidStack(f, 1));
    }

    public Fluid getFluid() {
        return one.getFluid();
    }

    public boolean isEmpty() {
        return one.isEmpty();
    }

    public boolean is(Fluid f) {
        return one.is(f);
    }

    public boolean isComponentsPatchEmpty() {
        return one.isComponentsPatchEmpty();
    }

    public boolean matches(FluidStack s) {
        return FluidStack.isSameFluidSameComponents(one, s);
    }

    public FluidStack toStack(int n) {
        return isEmpty() ? FluidStack.EMPTY : one.copyWithAmount(n);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof FluidResource r && matches(r.one);
    }

    @Override
    public int hashCode() {
        return FluidStack.hashFluidAndComponents(one);
    }
}
