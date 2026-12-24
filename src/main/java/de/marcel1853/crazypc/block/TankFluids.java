package de.marcel1853.crazypc.block;

import de.marcel1853.crazypc.core.init.ModFluids;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** Der ganze Tank (alle verbundenen Blöcke) als Flüssigkeitsbehälter für NeoForge. */
public record TankFluids(TankBlockEntity tank) implements ResourceHandler<FluidResource> {
    @Override
    public int size() {
        return 1;
    }

    @Override
    public FluidResource getResource(int index) {
        return tank.total() == 0 ? FluidResource.EMPTY : FluidResource.of(holdsCoolant() ? ModFluids.COOLANT.get() : tank.fluid());
    }

    private boolean holdsCoolant() {
        return tank.coolant() && tank.total() > 0;
    }

    @Override
    public long getAmountAsLong(int index) {
        return tank.total();
    }

    @Override
    public long getCapacityAsLong(int index, FluidResource resource) {
        return tank.snapshot().capacity();
    }

    @Override
    public boolean isValid(int index, FluidResource resource) {
        return !resource.isEmpty() && resource.isComponentsPatchEmpty();
    }

    @Override
    public int insert(int index, FluidResource resource, int amount, TransactionContext tx) {
        if (!isValid(index, resource)) return 0;
        boolean coolant = resource.is(ModFluids.COOLANT.get());
        return tank.fill(amount, coolant ? Fluids.WATER : resource.getFluid(), coolant, tx);
    }

    @Override
    public int extract(int index, FluidResource resource, int amount, TransactionContext tx) {
        if (!isValid(index, resource) || !resource.equals(getResource(index))) return 0;
        int take = (int) Math.min(amount, tank.total());
        return take > 0 && tank.drain(take, tx) ? take : 0;
    }
}
