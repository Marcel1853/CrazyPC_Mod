package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.plan.BuildPlan;
import de.marcel1853.crazypc.plan.BuildPlanItem;
import de.marcel1853.crazypc.plan.PlanCapture;
import de.marcel1853.crazypc.plan.PlanException;
import de.marcel1853.crazypc.plan.PlanInfo;
import de.marcel1853.crazypc.plan.PlanPlace;
import de.marcel1853.crazypc.plan.PlanView;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Spieltests für das Hologramm: drehen, mit der Welt vergleichen, festsetzen. */
final class PlanViewTests {
    private PlanViewTests() {
    }

    /** Zwei Ecken in der Welt aufnehmen: egal in welcher Reihenfolge, Luft und Leeres zählen nicht. */
    static void aufnehmen(GameTestHelper h) {
        BlockState stairs = Blocks.OAK_STAIRS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST);
        h.setBlock(new BlockPos(1, 2, 1), Blocks.STONE);
        h.setBlock(new BlockPos(3, 3, 2), stairs);
        BlockPos a = h.absolutePos(new BlockPos(3, 2, 1)), b = h.absolutePos(new BlockPos(1, 3, 2));
        try {
            BuildPlan p = PlanCapture.read(h.getLevel(), a, b);
            h.assertTrue(p.width == 3 && p.height == 2 && p.length == 2 && p.blocks() == 2, "Maße: " + p.width + ", " + p.height + ", " + p.length + ", " + p.blocks());
            BlockPos min = BlockPos.min(a, b);
            for (BlockPos q : BlockPos.betweenClosed(BlockPos.ZERO, new BlockPos(2, 1, 1))) {
                h.assertTrue(p.get(q) == h.getLevel().getBlockState(min.offset(q)), "gleich bei " + q);
            }
        } catch (PlanException e) {
            throw new IllegalStateException(e);
        }
        failed(h, a, a.above(), "In diesem Bereich steht nichts");
        failed(h, a, a.east(256), "Das Bauwerk ist zu groß");
        failed(h, a.east(4_000_000), a.east(4_000_010), "Ein Teil ist zu weit weg, geh näher heran");
        h.succeed();
    }

    private static void failed(GameTestHelper h, BlockPos a, BlockPos b, String message) {
        try {
            PlanCapture.read(h.getLevel(), a, b);
        } catch (PlanException e) {
            h.assertTrue(message.equals(e.getMessage()), "Meldung: " + e.getMessage());
            return;
        }
        h.fail("hätte scheitern müssen: " + message);
    }

    static void hologramm(GameTestHelper h) {
        BuildPlan plan = PlanTests.example();   // 5 breit, 5 hoch, 1 tief
        for (int t = 0; t < 4; t++) {
            PlanView v = new PlanView(plan, t);
            boolean side = t % 2 == 1;
            h.assertTrue(v.width == (side ? 1 : 5) && v.length == (side ? 5 : 1) && v.height == 5, "Maße nach Drehung " + t);
            BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
            int blocks = 0;
            for (int c = 0; c < v.cells(); c++) {
                v.pos(c, m);
                h.assertTrue(v.kind(c) == v.kind(m.getX(), m.getY(), m.getZ()), "Hin und zurück, Drehung " + t + ", " + m);
                if (v.kind(c) == 0) continue;
                blocks++;
                BlockState s = v.state(v.kind(c));
                Direction want = new Direction[]{Direction.WEST, Direction.NORTH, Direction.EAST, Direction.SOUTH}[t];
                if (s.is(Blocks.OAK_STAIRS)) h.assertTrue(s.getValue(BlockStateProperties.HORIZONTAL_FACING) == want, "Treppe dreht sich mit: " + s);
            }
            h.assertTrue(blocks == plan.blocks(), "Blöcke nach Drehung " + t + ": " + blocks);
        }
        // Eine Ecke von oben gesehen: im Uhrzeigersinn wird aus Westen Norden
        h.assertTrue(new PlanView(plan, 0).state(new PlanView(plan, 0).kind(1, 0, 0)).is(Blocks.STONE)
                && new PlanView(plan, 1).state(new PlanView(plan, 1).kind(0, 0, 1)).is(Blocks.STONE), "Westende liegt nach der Drehung im Norden");

        BlockState stairs = Blocks.OAK_STAIRS.defaultBlockState(), door = Blocks.OAK_DOOR.defaultBlockState();
        h.assertTrue(PlanView.same(door, door.setValue(BlockStateProperties.OPEN, true)), "offene Tür ist richtig");
        h.assertTrue(!PlanView.same(stairs, stairs.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH)), "Treppe falsch herum");
        h.assertTrue(PlanView.same(Blocks.GRASS_BLOCK.defaultBlockState(), Blocks.DIRT.defaultBlockState()) && !PlanView.same(Blocks.STONE.defaultBlockState(), Blocks.DIRT.defaultBlockState()), "Erde und Gras");

        PlanInfo info = new PlanInfo("0123456789abcdef0123456789abcdef", "Haus", 6, 5, 1, 20);
        PlanPlace start = new PlanPlace(Level.OVERWORLD, new BlockPos(10, 64, -7), 0), p = start;
        for (int i = 0; i < 4; i++) p = p.turned(info);
        h.assertTrue(p.equals(start) && !start.turned(info).equals(start), "vier Drehungen führen zurück: " + p);
        h.assertTrue(PlanPlace.ahead(BlockPos.ZERO, Direction.NORTH, 5, 7).equals(new BlockPos(-2, 0, -6)), "beginnt vor dem Spieler");

        ServerPlayer player = h.makeMockServerPlayerInLevel();
        player.setItemInHand(InteractionHand.MAIN_HAND, BuildPlanItem.create(info));
        BlockPos at = player.blockPosition().offset(3, 0, 3);
        BuildPlanItem.place(player, InteractionHand.MAIN_HAND, at, 5);
        PlanPlace fixed = player.getMainHandItem().get(ModComponents.PLAN_PLACE.get());
        h.assertTrue(fixed != null && fixed.at().equals(at) && fixed.turn() == 1 && fixed.level().equals(h.getLevel().dimension()), "festgesetzt: " + fixed);
        BuildPlanItem.place(player, InteractionHand.MAIN_HAND, at.offset(5000, 0, 0), 0);
        h.assertTrue(fixed.equals(player.getMainHandItem().get(ModComponents.PLAN_PLACE.get())), "zu weit weg zählt nicht");
        BuildPlanItem.place(player, InteractionHand.MAIN_HAND, null, 0);
        h.assertTrue(!player.getMainHandItem().has(ModComponents.PLAN_PLACE.get()), "gelöst");
        h.getLevel().getServer().getPlayerList().remove(player);
        h.succeed();
    }
}
