package de.marcel1853.crazypc.block;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Brennstoff wie im Ofen: Was brennt, wie lange und was bleibt übrig (leerer Eimer)? */
public final class Fuel {
    private Fuel() {
    }

    public static boolean is(ItemStack stack) {
        return stack.getBurnTime(RecipeType.SMELTING) > 0;
    }

    /** Brenndauer in Ticks; be ist der Block, in dem es brennt, und zugleich sein Behälter. */
    public static <T extends BlockEntity & Container> int duration(ServerLevel level, T be, ItemStack fuel) {
        return fuel.getBurnTime(RecipeType.SMELTING);
    }

    public static ItemStack remainder(ItemStack fuel) {
        return fuel.getCraftingRemainingItem();
    }
}
