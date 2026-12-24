package de.marcel1853.crazypc.block;

import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** Der ganze Tank (alle verbundenen Blöcke) als Wasserbehälter für NeoForge. */
public record TankFluids(TankBlockEntity tank) implements ResourceHandler<FluidResource> {
    private static final FluidResource WATER = FluidResource.of(Fluids.WATER);

    @Override
    public int size() {
        return 1;
    }

    @Override
    public FluidResource getResource(int index) {
        return tank.total() == 0 || holdsCoolant() ? FluidResource.EMPTY : WATER;
    }

    private boolean holdsCoolant() {
        return tank.coolant() && tank.total() > 0;
    }

    @Override
    public long getAmountAsLong(int index) {
        return holdsCoolant() ? 0 : tank.total();
    }

    @Override
    public long getCapacityAsLong(int index, FluidResource resource) {
        return tank.snapshot().capacity();
    }

    @Override
    public boolean isValid(int index, FluidResource resource) {
        return resource.is(Fluids.WATER);
    }

    @Override
    public int insert(int index, FluidResource resource, int amount, TransactionContext tx) {
        return isValid(index, resource) ? tank.fill(amount, false, tx) : 0;
    }

    @Override
    public int extract(int index, FluidResource resource, int amount, TransactionContext tx) {
        if (!isValid(index, resource) || holdsCoolant()) return 0;
        int take = (int) Math.min(amount, tank.total());
        return take > 0 && tank.drain(take, tx) ? take : 0;
    }
}
