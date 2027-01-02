package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.core.init.ModItems;
import de.marcel1853.crazypc.plan.BuildPlan;
import de.marcel1853.crazypc.plan.PlanCapture;
import de.marcel1853.crazypc.plan.PlanException;
import de.marcel1853.crazypc.plan.PlanInfo;
import de.marcel1853.crazypc.plan.PlanPlace;
import de.marcel1853.crazypc.plan.PlanStore;
import de.marcel1853.crazypc.robot.RobotCore;
import de.marcel1853.crazypc.suit.SuitModule;
import de.marcel1853.crazypc.suit.SuitModules;
import de.marcel1853.crazypc.suit.SuitSession;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

import java.io.IOException;

/** Die Blueprint-Bausteine für Roboter und Technik-Rüstung, wirklich ausgeführt. Aufbau einer Zeile: {@link NodeRig#cases}. */
final class NodeRobotTests {
    private NodeRobotTests() {
    }

    /** Vor dem Roboter steht eine Kiste, hinter, über und unter ihm liegt Stein. „Geht nicht“ muss immer einen Grund nennen. */
    private static final String ROBOT = """
            da_robot_look ¦¦ gleich(o.frei, false) gleich(o.name, w.seite == "front" and "minecraft:chest" or "minecraft:stone")
            ac_robot_work ¦ was=dig;seite=back ¦ gleich(o._then, 1) gleich(o._sonst, nil)
            ac_robot_work ¦ was=dig;seite=up ¦ gleich(o._then, 1)
            ac_robot_work ¦ was=dig;seite=down ¦ gleich(o._then, 1)
            da_robot_look ¦ seite=up ¦ gleich(o.frei, true) gleich(o.name, "")
            ac_robot_select ¦ fach=1 ¦ gleich(robot.getItem().name, "minecraft:cobblestone")
            ac_robot_work ¦ was=place ¦ if w.seite == "front" then gleich(o._sonst, 1) grund() else gleich(o._then, 1) end
            ac_robot_work ¦ was=attack ¦ if not o._then then gleich(o._sonst, 1) grund() end
            ac_robot_work ¦ was=collect ¦ if not o._then then gleich(o._sonst, 1) grund() end
            ac_robot_select ¦ fach=2 ¦ gleich(robot.getItem().count, 8)
            ac_robot_items ¦ was=put;anzahl=3 ¦ if w.seite == "front" then gleich(o._then, 1) gleich(robot.getItem().count, 5) else gleich(o._sonst, 1) grund() end
            ac_robot_items ¦ was=take;anzahl=1 ¦ if w.seite == "front" then gleich(o._then, 1) else gleich(o._sonst, 1) grund() end
            ac_robot_items ¦ was=drop;anzahl=1 ¦ if not o._then then gleich(o._sonst, 1) grund() end
            ac_robot_face ¦¦ gleich(o._then, 1)
            da_robot_status ¦¦ assert(o.strom > 50 and o.strom <= 100, o.strom) assert(o.faecher >= 1, o.faecher) gleich(o.richtung, "north") gleich(type(o.alles), "table")
            da_robot_plan ¦¦ gleich(o.width, 2) gleich(o.height, 1) gleich(o.length, 1) gleich(o.x, 4) gleich(o.y, 1) gleich(o.z, 5)
            da_robot_layer ¦ schicht=1 ¦ gleich(o.anzahl, 2) gleich(#o.liste, 2)
            ac_robot_build ¦¦ gleich(o._sonst, 1) grund()
            ac_robot_work ¦ was=dig;seite=back ¦ gleich(o._then, 1)
            ac_robot_work ¦ was=dig;seite=up ¦ gleich(o._then, 1)
            ac_robot_work ¦ was=dig;seite=down ¦ gleich(o._then, 1)
            ac_robot_move ¦¦ if w.wohin == "forward" then gleich(o._sonst, 1) grund() else gleich(o._then, 1) end
            ac_robot_move ¦ wohin=forward ¦ gleich(o._then, 1) gleich(robot.getFacing(), "north")
            ac_robot_build_all ¦¦ gleich(o._then, 1) gleich(#robot.getPlanLayer(1), 0)
            ac_robot_work ¦ was=dig;seite=front ¦ gleich(o._then, 1)
            """;

    private static final String SUIT = """
            ev_suit_key ¦¦ gleich(o.taste, 3) ¦ "suit_key", 3
            ev_suit_hurt ¦¦ gleich(o.schaden, 4) ¦ "suit_hurt", 4
            ac_suit_line ¦ zeile=1;text=42 ¦ gleich(o._then, 1)
            ac_suit_bar ¦ zeile=2;text=Akku;prozent=30 ¦ gleich(o._then, 1)
            ac_suit_face ¦¦ gleich(o._then, 1)
            ac_suit_module ¦ an=false ¦ gleich(suit.getModules()[w.modul], false)
            ac_suit_module ¦ an=true ¦ gleich(suit.getModules()[w.modul], true)
            ac_suit_display ¦¦ gleich(o._then, 1)
            ac_suit_scan ¦¦ gleich(o._then, 1)
            da_suit_status ¦¦ assert(o.strom > 40 and o.strom <= 100, o.strom) gleich(o.leben, 100) gleich(o.hunger, 20) gleich(type(o.schild), "number")
            """;

    static final String ALL = ROBOT + SUIT;

    static void roboter(GameTestHelper h) {
        BlockPos home = new BlockPos(4, 2, 5), chest = home.north(), a = new BlockPos(1, 2, 1), b = a.east();
        h.setBlock(a.below(), Blocks.STONE);
        h.setBlock(b.below(), Blocks.STONE);
        h.setBlock(a, Blocks.STONE);
        h.setBlock(b, Blocks.STONE);
        ItemStack sheet = new ItemStack(ModItems.BUILDING_PLAN.get());
        try {
            BuildPlan plan = PlanCapture.read(h.getLevel(), h.absolutePos(a), h.absolutePos(b));
            sheet.set(ModComponents.PLAN.get(), new PlanInfo(PlanStore.save(h.getLevel().getServer(), plan), "Probe", plan.width, plan.height, plan.length, plan.blocks()));
        } catch (PlanException | IOException e) {
            throw new IllegalStateException(e);
        }
        sheet.set(ModComponents.PLAN_PLACE.get(), new PlanPlace(h.getLevel().dimension(), h.absolutePos(a), 0));
        h.setBlock(a, Blocks.AIR);
        h.setBlock(b, Blocks.AIR);
        h.setBlock(chest, Blocks.CHEST);
        NodeDeviceTests.fill(h, chest, 0, Items.STONE, 2);
        for (BlockPos p : new BlockPos[]{home.south(), home.above(), home.below()}) h.setBlock(p, Blocks.STONE);
        RobotCore core = RobotTests.robot(h, home, 9992).core();
        core.gear.setItem(RobotCore.LEFT, new ItemStack(Items.DIAMOND_PICKAXE));
        core.items.setItem(1, new ItemStack(Items.DIRT, 8));
        core.sheet.setItem(0, sheet);
        TestRig.script(h, 9992, NodeRig.START + "function grund() assert(type(o.grund) == 'string' and #o.grund > 0, 'kein Grund') end\n" + NodeRig.cases(ROBOT));
        RobotTests.endless(h, 9992);
        h.runAfterDelay(5, () -> core.start(null));
        NodeDeviceTests.finish(h, 9992, core.screen(), () -> h.assertTrue(h.getBlockState(a).is(Blocks.STONE) && h.getBlockState(b).is(Blocks.STONE), "Bauplan nicht gebaut"));
    }

    static void ruestung(GameTestHelper h) {
        TestRig.script(h, 9993, NodeRig.START + NodeRig.cases(SUIT));
        TestRig.writeFile(h, 9993, "suit.lua", "dofile('startup.lua') while true do sleep(1) end");
        ServerPlayer p = SuitTests.pilot(h, 9993);
        for (SuitModule m : SuitModule.ALL) SuitModules.insert(p.getItemBySlot(m.slot), SuitModuleTests.item(m));
        SuitTests.drive(h, p);
        NodeDeviceTests.finish(h, 9993, null, () -> {
            p.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
            SuitSession.close(p);
            OfficeTests.leave(h, p);
        });
    }
}
