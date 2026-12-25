package de.marcel1853.crazypc.port;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jspecify.annotations.Nullable;

public final class FluidUtil {
    private FluidUtil() {
    }

    public static FluidStack getFirstStackContained(ItemStack s) {
        return net.neoforged.neoforge.fluids.FluidUtil.getFluidContained(s).orElse(FluidStack.EMPTY);
    }

    /** Eimer oder anderen Behälter in der Hand füllen oder leeren. */
    public static boolean interactWithFluidHandler(Player p, InteractionHand hand, BlockPos pos, ResourceHandler<FluidResource> h, @Nullable TransactionContext tx) {
        return net.neoforged.neoforge.fluids.FluidUtil.interactWithFluidHandler(p, hand, Exposed.fluids(h));
    }
}
