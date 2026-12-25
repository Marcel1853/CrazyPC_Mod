package de.marcel1853.crazypc.port;

import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.capabilities.ICapabilityProvider;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import org.jspecify.annotations.Nullable;

/**
 * Strom, Items und Flüssigkeiten fremder Blöcke. Der übrige Code kennt nur die neuen Schnittstellen mit Übertragungen;
 * nach außen gelten die von NeoForge 1.21.1 (IEnergyStorage, IItemHandler, IFluidHandler), damit andere Mods passen.
 */
public final class Capabilities {
    private Capabilities() {
    }

    /** N: Schnittstelle von NeoForge 1.21.1, H: die im übrigen Code. */
    public record Kind<N, H>(BlockCapability<N, @Nullable Direction> real, Function<N, H> in, Function<H, N> out) {
    }

    public static final class Energy {
        public static final Kind<?, EnergyHandler> BLOCK = new Kind<>(net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.BLOCK, Foreign::energy, Exposed::energy);
    }

    public static final class Item {
        public static final Kind<?, ResourceHandler<ItemResource>> BLOCK = new Kind<>(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK, Foreign::items, Exposed::items);
    }

    public static final class Fluid {
        public static final Kind<?, ResourceHandler<FluidResource>> BLOCK = new Kind<>(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK, Foreign::fluids, Exposed::fluids);
    }

    public static <N, H> @Nullable H find(Level level, Kind<N, H> kind, BlockPos pos, @Nullable Direction side) {
        N n = level.getCapability(kind.real, pos, side);
        return n == null ? null : kind.in.apply(n);
    }

    public static <N, H, B extends BlockEntity> void register(RegisterCapabilitiesEvent event, Kind<N, H> kind, BlockEntityType<B> type,
                                                              ICapabilityProvider<? super B, @Nullable Direction, ? extends H> get) {
        event.registerBlockEntity(kind.real, type, (be, side) -> {
            H h = get.getCapability(be, side);
            return h == null ? null : kind.out.apply(h);
        });
    }
}
