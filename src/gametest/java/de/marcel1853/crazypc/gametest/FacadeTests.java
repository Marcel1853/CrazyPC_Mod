package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.conduit.ConduitBlock;
import de.marcel1853.crazypc.conduit.ConduitBlockEntity;
import de.marcel1853.crazypc.conduit.ConduitGeometry;
import de.marcel1853.crazypc.conduit.ConduitTypes;
import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.core.init.ModItems;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Spieltests: Fassaden verdecken Leitungen, der Schraubenschlüssel macht sie sichtbar und trennt nach Sorten. */
final class FacadeTests {
    private FacadeTests() {
    }

    private static final BlockPos LINE = new BlockPos(2, 1, 3);
    private static final int NET = 5;

    private static void use(GameTestHelper h, Player p, ItemStack stack, BlockPos pos, boolean sneak) {
        p.setShiftKeyDown(sneak);
        p.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos at = h.absolutePos(pos);
        stack.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.NORTH, at, false)));
    }

    /** Von Norden auf die Mitte dieser Leitung zielen. */
    private static void aim(GameTestHelper h, Player p, int type) {
        float[] point = ConduitGeometry.point(ConduitGeometry.fixedSlot(type));
        Vec3 target = Vec3.atLowerCornerOf(h.absolutePos(LINE)).add(point[0] / 16.0, point[1] / 16.0, point[2] / 16.0);
        p.setPos(target.x, target.y - p.getEyeHeight(), target.z - 2);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, target);
    }

    private static VoxelShape shape(GameTestHelper h, Player p) {
        return h.getBlockState(LINE).getShape(h.getLevel(), h.absolutePos(LINE), CollisionContext.of(p));
    }

    private static boolean hit(GameTestHelper h, Player p) {
        BlockState s = h.getBlockState(LINE);
        return s.onDestroyedByPlayer(h.getLevel(), h.absolutePos(LINE), p, p.getMainHandItem(), true, Fluids.EMPTY.defaultFluidState());
    }

    static void fassade(GameTestHelper h) {
        ConduitBlockEntity be = ConduitTests.line(h, LINE, NET, ConduitTypes.POWER, ConduitTypes.WATER);
        BlockPos stone = new BlockPos(5, 1, 1), chest = new BlockPos(5, 1, 3), slab = new BlockPos(5, 1, 5);
        h.setBlock(stone, Blocks.STONE);
        h.setBlock(chest, Blocks.CHEST);
        h.setBlock(slab, Blocks.STONE_SLAB);
        Player p = h.makeMockPlayer(GameType.SURVIVAL);
        ItemStack facade = new ItemStack(ModItems.FACADE.get(), 3);
        use(h, p, facade, LINE, false);
        use(h, p, facade, chest, true);
        use(h, p, facade, slab, true);
        h.assertTrue(be.facade() == null && !facade.has(ModComponents.FACADE.get()) && facade.getCount() == 3, "Kiste oder Stufe als Fassade");
        use(h, p, facade, stone, true);
        use(h, p, facade, LINE, false);
        h.assertTrue(be.facade() == Blocks.STONE.defaultBlockState() && facade.getCount() == 2, "Fassade nicht angebracht");
        use(h, p, facade, LINE, false);
        h.assertTrue(facade.getCount() == 2, "Gleiche Fassade doppelt verbraucht");

        // Ohne Schlüssel ein ganzer Block, mit Schlüssel die Leitungen; laufen kann man immer darauf
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        h.assertTrue(Block.isShapeFullBlock(shape(h, p)), "Fassade ist kein ganzer Block");
        ItemStack wrench = new ItemStack(ModItems.WRENCH.get());
        p.setItemInHand(InteractionHand.OFF_HAND, wrench);
        h.assertTrue(!Block.isShapeFullBlock(shape(h, p)), "Schraubenschlüssel in der Nebenhand zeigt nichts");
        p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        p.setItemInHand(InteractionHand.MAIN_HAND, wrench);
        h.assertTrue(!Block.isShapeFullBlock(shape(h, p)), "Schraubenschlüssel zeigt die Leitungen nicht");
        h.assertTrue(Block.isShapeFullBlock(h.getBlockState(LINE).getCollisionShape(h.getLevel(), h.absolutePos(LINE), CollisionContext.of(p))), "Man fällt durch die Fassade");

        // Nur Strom sichtbar: das Netzwerkkabel lässt sich weder treffen noch abbauen
        wrench.set(ModComponents.WRENCH_VIEW.get(), 2);
        aim(h, p, NET);
        int type = ConduitBlock.aimed(h.getLevel(), h.absolutePos(LINE), p);
        h.assertTrue(type != NET, "Ausgeblendete Leitung getroffen");
        wrench.set(ModComponents.WRENCH_VIEW.get(), 3);   // Item-Pipes gibt es hier nicht
        h.assertTrue(shape(h, p).isEmpty(), "Block ohne sichtbare Leitung ist noch zu treffen");
        hit(h, p);
        h.assertTrue(be.count() == 3, "Ausgeblendete Leitung abgebaut");
        wrench.set(ModComponents.WRENCH_VIEW.get(), 1);
        aim(h, p, NET);
        hit(h, p);
        h.assertTrue(!be.has(NET) && be.count() == 2 && be.facade() != null, "Schlüssel baut das Falsche ab");

        // Umschalten mit Schleichen, Speichern und Laden
        p.setShiftKeyDown(false);
        wrench.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        h.assertTrue(wrench.get(ModComponents.WRENCH_VIEW.get()) == 1, "wechselt ohne Schleichen");
        p.setShiftKeyDown(true);
        for (int i = 0; i < 5; i++) wrench.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        h.assertTrue(wrench.get(ModComponents.WRENCH_VIEW.get()) == 0, "Sichten laufen nicht im Kreis");
        var reg = h.getLevel().registryAccess();
        ConduitBlockEntity again = (ConduitBlockEntity) BlockEntity.loadStatic(be.getBlockPos(), be.getBlockState(), be.saveWithFullMetadata(reg), reg);
        h.assertTrue(again.facade() == be.facade(), "Fassade geht beim Speichern verloren");

        // Ohne Schlüssel fällt nur die Fassade ab, die Leitungen bleiben
        p.setShiftKeyDown(false);
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        hit(h, p);
        h.assertTrue(be.facade() == null && be.count() == 2 && !be.isRemoved(), "Fassade abbauen nimmt Leitungen mit");
        h.assertItemEntityPresent(ModItems.FACADE.get(), LINE, 2);

        // Letzte Leitung hinter der Fassade: beides fällt heraus
        BlockPos other = new BlockPos(2, 1, 6);
        ConduitBlockEntity last = ConduitTests.line(h, other, ConduitTypes.POWER);
        last.setFacade(Blocks.GLASS.defaultBlockState());
        h.getLevel().destroyBlock(h.absolutePos(other), true);
        h.assertItemEntityPresent(ModItems.FACADE.get(), other, 2);
        h.assertItemEntityPresent(ModItems.CONDUITS.get(ConduitTypes.POWER).get(), other, 2);
        h.succeed();
    }
}
