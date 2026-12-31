package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.core.init.ModResources;
import de.marcel1853.crazypc.core.init.ModWood;
import de.marcel1853.crazypc.nature.RubberLogBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.HangingSignBlockEntity;
import net.minecraft.world.level.block.entity.ShelfBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Spieltest für das Gummibaumholz und seine Bauteile, dazu die Nuggets. */
final class WoodTests {
    private WoodTests() {
    }

    private static final BlockPos P = new BlockPos(2, 1, 2);

    private static void craft(GameTestHelper h, int w, int height, List<ItemStack> in, String result, int count) {
        CraftingInput input = CraftingInput.of(w, height, in);
        var recipe = h.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, h.getLevel());
        h.assertTrue(recipe.isPresent(), "kein Rezept für " + result);
        ItemStack out = recipe.get().value().assemble(input);
        h.assertTrue(BuiltInRegistries.ITEM.getKey(out.getItem()).toString().equals("crazypc:" + result) && out.getCount() == count, result + ": " + out);
    }

    static void holz(GameTestHelper h) {
        // Jeder Block lässt sich setzen und lässt etwas fallen
        int blocks = 0;
        for (var e : ModBlocks.BLOCKS.getEntries()) {
            String name = e.getId().getPath();
            if (!name.contains("rubber_") || name.contains("leaves") || name.contains("sapling")) continue;
            Block b = e.get();
            h.setBlock(P, b);
            BlockState s = h.getBlockState(P);
            h.assertTrue(s.is(b), name + " steht nicht");
            h.assertFalse(Block.getDrops(s, h.getLevel(), h.absolutePos(P), h.getLevel().getBlockEntity(h.absolutePos(P))).isEmpty(), name + " lässt nichts fallen");
            h.assertTrue(b.asItem() != Items.AIR, name + " hat keinen Gegenstand");
            h.setBlock(P, Blocks.AIR);
            blocks++;
        }
        h.assertTrue(blocks == 18, "Holzblöcke: " + blocks);
        h.setBlock(P, ModWood.SIGN.get());
        h.getBlockEntity(P, SignBlockEntity.class);
        h.setBlock(P, ModWood.HANGING_SIGN.get());
        h.getBlockEntity(P, HangingSignBlockEntity.class);
        h.setBlock(P, ModWood.SHELF.get());
        h.getBlockEntity(P, ShelfBlockEntity.class);

        // Entrinden mit der Axt, die Lage bleibt – auch mit Harzstelle
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
        h.setBlock(P, ModResources.RUBBER_LOG.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X)
                .setValue(RubberLogBlock.RESIN, RubberLogBlock.Resin.EMPTY));
        BlockPos at = h.absolutePos(P);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false);
        p.getMainHandItem().useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, hit));
        BlockState s = h.getBlockState(P);
        h.assertTrue(s.is(ModWood.STRIPPED_LOG.get()) && s.getValue(RotatedPillarBlock.AXIS) == Direction.Axis.X, "nicht entrindet: " + s);
        h.assertTrue(s.is(BlockTags.LOGS) && ModWood.PLANKS.get().defaultBlockState().is(BlockTags.PLANKS)
                && new ItemStack(ModWood.PLANKS.get()).is(ItemTags.PLANKS) && ModWood.FENCE.get().defaultBlockState().is(BlockTags.MINEABLE_WITH_AXE), "Tags fehlen");

        // Rezepte: eigene Bretter, daraus Bauteile; normale Minecraft-Rezepte gehen auch
        ItemStack plank = new ItemStack(ModWood.PLANKS.get()), none = ItemStack.EMPTY;
        craft(h, 1, 1, List.of(new ItemStack(ModResources.RUBBER_LOG.get())), "rubber_planks", 4);
        craft(h, 3, 3, List.of(plank, none, none, plank, plank, none, plank, plank, plank), "rubber_stairs", 4);
        craft(h, 3, 1, List.of(plank, plank, plank), "rubber_slab", 6);
        craft(h, 2, 3, List.of(plank, plank, plank, plank, plank, plank), "rubber_door", 3);
        craft(h, 3, 2, List.of(plank, none, plank, plank, plank, plank), "rubber_boat", 1);
        craft(h, 2, 1, List.of(new ItemStack(Items.CHEST), new ItemStack(ModWood.BOAT_ITEM.get())), "rubber_chest_boat", 1);
        CraftingInput table = CraftingInput.of(2, 2, List.of(plank, plank, plank, plank));
        h.assertTrue(h.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, table, h.getLevel()).get().value().assemble(table).is(Items.CRAFTING_TABLE), "keine Werkbank");

        // Barren ↔ neun Nuggets
        for (String metal : new String[]{"tin", "silver", "nickel", "titanium"}) {
            craft(h, 1, 1, List.of(new ItemStack(ModResources.MATERIALS.get(metal + "_ingot").get())), metal + "_nugget", 9);
            craft(h, 3, 3, java.util.Collections.nCopies(9, new ItemStack(ModResources.MATERIALS.get(metal + "_nugget").get())), metal + "_ingot", 1);
        }

        // Boote geben beim Zerschlagen ihren eigenen Gegenstand
        h.setBlock(P, Blocks.AIR);
        h.assertTrue(h.spawn(ModWood.BOAT.get(), P).getPickResult().is(ModWood.BOAT_ITEM.get())
                && h.spawn(ModWood.CHEST_BOAT.get(), P.east()).getPickResult().is(ModWood.CHEST_BOAT_ITEM.get()), "falsches Boot");
        h.succeed();
    }
}
