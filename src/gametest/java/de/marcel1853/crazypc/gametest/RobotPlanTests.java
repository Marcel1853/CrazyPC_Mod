package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.core.init.ModItems;
import de.marcel1853.crazypc.plan.BuildPlan;
import de.marcel1853.crazypc.plan.PlanCapture;
import de.marcel1853.crazypc.plan.PlanException;
import de.marcel1853.crazypc.plan.PlanInfo;
import de.marcel1853.crazypc.plan.PlanPlace;
import de.marcel1853.crazypc.plan.PlanStore;
import de.marcel1853.crazypc.plan.PlanView;
import de.marcel1853.crazypc.robot.RobotCore;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.io.IOException;

/** Spieltest: Der Roboter baut mit dem fertigen Programm nach, was vorher in der Welt stand. */
final class RobotPlanTests {
    private static final BlockPos A = new BlockPos(1, 22, 1), B = new BlockPos(4, 24, 1), CHEST = new BlockPos(2, 22, 4), HOME = CHEST.south();

    private RobotPlanTests() {
    }

    static void bauen(GameTestHelper h) {
        for (int x = 1; x <= 4; x++) h.setBlock(new BlockPos(x, 21, 1), Blocks.STONE);
        var door = Blocks.OAK_DOOR.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST);
        h.setBlock(A, Blocks.STONE);
        h.getLevel().setBlock(h.absolutePos(A.east()), door, Block.UPDATE_CLIENTS);
        h.getLevel().setBlock(h.absolutePos(A.east().above()), door.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER), Block.UPDATE_CLIENTS);
        h.setBlock(A.east(2), Blocks.OAK_SLAB.defaultBlockState().setValue(BlockStateProperties.SLAB_TYPE, SlabType.DOUBLE));
        h.setBlock(A.east(3), Blocks.OAK_STAIRS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        h.setBlock(A.above(), Blocks.LIGHT);   // gibt es nur im Kreativmodus
        h.setBlock(A.above().east(3), Blocks.GLASS);
        h.setBlock(A.above().east(2), Blocks.WALL_TORCH.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));   // hält erst am Glas
        h.setBlock(A.above(2).east(), Blocks.POTTED_POPPY);
        h.setBlock(B, Blocks.DIRT);   // davon ist nichts in der Kiste
        BuildPlan plan;
        ItemStack sheet = new ItemStack(ModItems.BUILDING_PLAN.get());
        try {
            plan = PlanCapture.read(h.getLevel(), h.absolutePos(A), h.absolutePos(B));
            String id = PlanStore.save(h.getLevel().getServer(), plan);
            sheet.set(ModComponents.PLAN.get(), new PlanInfo(id, "Probe", plan.width, plan.height, plan.length, plan.blocks()));
        } catch (PlanException | IOException e) {
            throw new IllegalStateException(e);
        }
        for (BlockPos p : BlockPos.betweenClosed(A, B)) h.getLevel().setBlock(h.absolutePos(p), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        h.setBlock(CHEST, Blocks.CHEST);
        ChestBlockEntity chest = de.marcel1853.crazypc.gametest.PortTests.be(h, CHEST, ChestBlockEntity.class);
        Item[] items = {Items.STONE, Items.OAK_DOOR, Items.OAK_SLAB, Items.OAK_STAIRS, Items.GLASS, Items.TORCH, Items.FLOWER_POT, Items.POPPY, Items.DIAMOND};
        for (int i = 0; i < items.length; i++) chest.setItem(i, new ItemStack(items[i], items[i] == Items.OAK_SLAB ? 2 : 1));
        RobotCore core = RobotTests.robot(h, HOME, 9841).core();   // der Block wechselt beim Fahren, der Kern bleibt
        TestRig.script(h, 9841, """
                local function no(ok, why) assert(not ok and type(why) == "string", tostring(ok) .. " " .. tostring(why)) end
                check("Plan", function()
                  local p = assert(robot.getPlan())
                  assert(p.name == "Probe" and p.width == 4 and p.height == 3 and p.length == 1, textutils.serialize(p))
                  assert(p.x == 2 and p.y == 1 and p.z == 5, textutils.serialize(p))
                  assert(#robot.getPlanLayer(1) == 4 and #robot.getPlanLayer(2) == 3 and #robot.getPlanLayer(9) == 0)
                  local tuer = robot.getPlanLayer(1)[2]
                  assert(tuer.x == 2 and tuer.items["minecraft:oak_door"] == 1 and tuer.possible)
                end)
                check("geht nicht", function()
                  no(robot.build("up"))
                  no(robot.take("front", 1, "emerald"))
                  assert(not pcall(robot.build, "up", 3))
                end)
                check("bauen", function() dofile("/rom/roboter/bau.lua") end)
                check("fertig", function()
                  assert(#robot.getPlanLayer(1) == 0, textutils.serialize(robot.getPlanLayer(1)))
                  assert(#robot.getPlanLayer(2) == 1, textutils.serialize(robot.getPlanLayer(2)))
                  assert(#robot.getPlanLayer(3) == 1 and fs.exists("bau.txt"))
                end)
                """);
        RobotTests.endless(h, 9841);
        h.assertTrue(!core.sheet.canPlaceItem(0, new ItemStack(Items.PAPER)) && core.sheet.canPlaceItem(0, sheet), "nur Baupläne");
        sheet.set(ModComponents.PLAN_PLACE.get(), new PlanPlace(h.getLevel().dimension(), h.absolutePos(A), 0));
        core.sheet.setItem(0, sheet);
        h.runAfterDelay(5, () -> core.start(null));
        h.succeedWhen(() -> {
            String res = TestRig.readFile(h, 9841, "ergebnis.txt");
            h.assertTrue(res != null && res.contains("FERTIG"), "Kein Ergebnis: " + TestRig.screen(core.screen()));
            h.assertTrue(!res.contains("FEHLER"), res + TestRig.screen(core.screen()));
            for (BlockPos p : BlockPos.betweenClosed(BlockPos.ZERO, new BlockPos(3, 2, 0))) {
                var want = plan.get(p);
                if (want.is(Blocks.LIGHT) || want.is(Blocks.DIRT)) continue;
                h.assertTrue(PlanView.same(want, h.getBlockState(A.offset(p))), p + ": " + h.getBlockState(A.offset(p)));
            }
            h.assertTrue(h.getBlockState(HOME).is(ModBlocks.ROBOT.get()), "Roboter ist nicht wieder an der Kiste");
            String log = TestRig.screen(core.screen());
            h.assertTrue(log.contains("Fehlt: 1") && log.contains("dirt") && core.items.countItem(Items.STONE) == 0, "Bericht: " + log);
        });
    }
}
