package de.marcel1853.crazypc.block;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/** Brennstoff wie im Ofen: Was brennt, wie lange und was bleibt übrig (leerer Eimer)? */
public final class Fuel {
    private Fuel() {
    }

    public static boolean is(ItemStack stack) {
        return stack.has(DataComponents.COOKING_FUEL);
    }

    /** Brenndauer in Ticks; be ist der Block, in dem es brennt, und zugleich sein Behälter. */
    public static <T extends BlockEntity & Container> int duration(ServerLevel level, T be, ItemStack fuel) {
        LootContext ctx = new LootContext.Builder(new LootParams.Builder(level)
                .withParameter(LootContextParams.BLOCK_STATE, be.getBlockState())
                .withParameter(LootContextParams.BLOCK_ENTITY, be)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(be.getBlockPos()))
                .withParameter(LootContextParams.CONTAINER, be)
                .withOptionalParameter(net.neoforged.neoforge.common.loot.NeoForgeLootContextParams.QUERIED_STACK, fuel)
                .create(LootContextParamSets.CONTAINER_PROCESS)).create(Optional.empty());
        return ResolvableInt.getFromItem(fuel, DataComponents.COOKING_FUEL, CookingFuel::burnTime, ctx, 0);
    }

    public static ItemStack remainder(ItemStack fuel) {
        ItemStackTemplate left = fuel.getCraftingRemainder();
        return left == null ? ItemStack.EMPTY : left.create();
    }
}
