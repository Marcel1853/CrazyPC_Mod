package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.client.os.LuaLibrary;
import de.marcel1853.crazypc.computer.PartKind;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.core.init.ModItems;
import de.marcel1853.crazypc.robot.RobotBlock;
import de.marcel1853.crazypc.robot.RobotBlockEntity;
import de.marcel1853.crazypc.robot.RobotCore;
import de.marcel1853.crazypc.robot.RobotMenu;
import de.marcel1853.crazypc.robot.RobotModule;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

import java.util.stream.Collectors;

/** Spieltests für den Roboter: fahren, ohne dass das Programm abbricht, Gesichter, Steckplätze und Abbau. */
final class RobotTests {
    private RobotTests() {
    }

    private static RobotBlockEntity robot(GameTestHelper h, BlockPos pos, int drive) {
        h.setBlock(pos, ModBlocks.ROBOT.get());
        RobotBlockEntity be = h.getBlockEntity(pos, RobotBlockEntity.class);
        ItemStack stick = new ItemStack(ModItems.USB_STICK_1.get());
        stick.set(ModComponents.DRIVE_ID.get(), drive);
        be.core().medium.setItem(0, stick);
        be.energy.set(RobotBlockEntity.CAPACITY);
        return be;
    }

    /** Als robot.lua laufen lassen und danach nicht aufhören. */
    private static void endless(GameTestHelper h, int drive) {
        TestRig.writeFile(h, drive, "robot.lua", "dofile('startup.lua') while true do sleep(1) end");
    }

    /** Fährt eine kleine Runde. Das Programm läuft dabei durch, Inventar und Computer ziehen mit um. */
    static void fahren(GameTestHelper h) {
        BlockPos start = new BlockPos(4, 2, 4), end = new BlockPos(4, 2, 3);
        RobotBlockEntity be = robot(h, start, 9824);
        be.core().items.setItem(5, new ItemStack(Items.DIAMOND, 7));
        h.setBlock(new BlockPos(6, 3, 3), Blocks.STONE);
        h.setBlock(end.north(), ModBlocks.SPEAKER.get());   // am Ende links von ihm
        TestRig.script(h, 9824, """
                local voll = robot.getEnergy()
                local function go(name) check(name, function() assert(robot[name]()) end) end
                go("forward") go("turnRight")
                check("Richtung", function() assert(robot.getFacing() == "east", robot.getFacing()) end)
                go("forward") go("up")
                check("Stein im Weg", function()
                  local ok, why = robot.forward()
                  assert(ok == false and type(why) == "string" and not robot.isFree("front") and robot.isFree("down"))
                end)
                go("down") go("back")
                check("Geräteseite", function() assert(peripheral.getType("left") == "speaker", table.concat(peripheral.getNames(), ",")) end)
                check("Inventar", function() assert(robot.getItem(6).count == 7 and robot.getItem(1) == nil) end)
                check("Strom", function() assert(robot.getEnergy() <= voll - 210, voll - robot.getEnergy()) end)
                """);
        endless(h, 9824);
        h.runAfterDelay(5, () -> be.core().start(null));
        h.succeedWhen(() -> {
            String res = TestRig.readFile(h, 9824, "ergebnis.txt");
            h.assertTrue(res != null && res.contains("FERTIG"), "Kein Ergebnis: " + TestRig.screen(be.core().be().getComputer().terminal));
            h.assertTrue(!res.contains("FEHLER"), res);
            h.assertTrue(h.getBlockState(start).isAir() && h.getBlockState(end).is(ModBlocks.ROBOT.get()), "Roboter steht falsch");
            RobotBlockEntity now = h.getBlockEntity(end, RobotBlockEntity.class);
            h.assertTrue(now.getFacing() == Direction.EAST && now.getComputer().isOn() && !be.getComputer().isOn(), "Computer nicht mitgezogen");
            h.assertTrue(be.core().medium.isEmpty() && !now.core().medium.isEmpty() && be.energy.getAmountAsInt() == 0, "alter Block nicht leer");
            h.assertTrue(items(h).isEmpty(), "beim Fahren ist etwas herausgefallen");
        });
    }

    /** Eigene und fertige Gesichter, Steckplätze, Akku-Modul und was beim Abbauen herausfällt. */
    static void gesicht(GameTestHelper h) {
        BlockPos pos = new BlockPos(4, 2, 4);
        RobotBlockEntity be = robot(h, pos, 9825);
        RobotCore core = be.core();
        ItemStack battery = new ItemStack(ModItems.ROBOT_BATTERY.get(), 2);
        core.items.setItem(0, new ItemStack(Items.IRON_PICKAXE));
        core.items.setItem(1, battery);
        core.items.setItem(2, new ItemStack(Items.DIRT));
        h.assertTrue(!RobotCore.fits(RobotCore.BACK, new ItemStack(Items.IRON_PICKAXE)) && RobotCore.fits(RobotCore.LEFT, new ItemStack(Items.IRON_PICKAXE))
                && RobotCore.fits(RobotCore.BACK, battery) && RobotCore.fits(RobotCore.RIGHT, battery) && !RobotCore.fits(RobotCore.LEFT, new ItemStack(Items.DIRT)), "Steckplätze");
        String want = LuaLibrary.table("robot").stream().map(e -> "[\"" + e.name() + "\"] = true").collect(Collectors.joining(", "));
        TestRig.script(h, 9825, "local want = {" + want + "}\n" + """
                check("Nachschlagewerk", function()
                  for n in pairs(want) do assert(type(robot[n]) == "function", "gibt es nicht: " .. n) end
                  for n in pairs(robot) do assert(want[n], "fehlt: " .. n) end
                end)
                check("fertige Gesichter", function() for _, n in ipairs(robot.getFaces()) do robot.face(n) end end)
                check("falsche Gesichter", function()
                  assert(not pcall(robot.face, "gibtsnicht"))
                  assert(not pcall(robot.face, {("1"):rep(27)}))
                  assert(not pcall(robot.face, {}))
                end)
                check("Bild aus paintutils", function() robot.face({{colors.red, 0, colors.blue}, {0, colors.lime}}) end)
                check("eigenes Gesicht", function() robot.face({"1 1", "", "eee"}, {["1"] = 0x123456}) end)
                check("Werkzeug links", function() assert(robot.equip("left")) assert(robot.getEquipment("left").name == "minecraft:iron_pickaxe" and robot.getItem() == nil) end)
                check("Modul hinten", function()
                  robot.select(2)
                  assert(robot.equip("back"))
                  assert(robot.getSelected() == 2 and robot.getItem().count == 1 and robot.getMaxEnergy() == 160000, robot.getMaxEnergy())
                end)
                check("Erde passt nicht", function() robot.select(3) local ok, why = robot.equip("left") assert(ok == false and why) end)
                """);
        endless(h, 9825);
        h.runAfterDelay(5, () -> be.core().start(null));
        boolean[] broken = {false};
        h.succeedWhen(() -> {
            String res = TestRig.readFile(h, 9825, "ergebnis.txt");
            h.assertTrue(res != null && res.contains("FERTIG"), "Kein Ergebnis: " + TestRig.screen(be.getComputer().terminal));
            h.assertTrue(!res.contains("FEHLER"), res);
            if (!broken[0]) {
                var f = core.face();
                h.assertTrue(f.own() && f.pixels.length() == 26 * 22 && f.pixels.strip().startsWith("1 1") && f.colors[1] == 0xFF123456, "Bild: " + f.pixels);
                h.assertTrue(core.modules(RobotModule.BATTERY) == 1, "Akku-Modul");
                h.assertTrue(be.getUpdateTag(h.getLevel().registryAccess()).contains("Pixels"), "Gesicht kommt nicht beim Spieler an");
                broken[0] = true;
                h.setBlock(pos, Blocks.AIR);
            }
            String out = items(h);
            for (String s : new String[]{"iron_pickaxe", "robot_battery", "dirt", "usb_stick_1"}) h.assertTrue(out.contains(s), "fehlt beim Abbauen: " + s + " in " + out);
        });
    }

    /** Medium, Start, Stopp, Fehler und Logs mit Tabs über das Fenster des Roboters. */
    static void medium(GameTestHelper h) {
        RobotBlockEntity be = robot(h, new BlockPos(4, 2, 4), 9826);
        RobotCore core = be.core();
        ItemStack stick = core.medium.getItem(0).copy();
        for (var item : new net.minecraft.world.item.Item[]{ModItems.FLOPPY_DISK.get(), ModItems.USB_STICK_3.get(), TestRig.part(PartKind.HDD).getItem(), TestRig.part(PartKind.NVME).getItem()})
            h.assertTrue(core.medium.canPlaceItem(0, new ItemStack(item)), "passt nicht: " + item);
        h.assertTrue(!core.medium.canPlaceItem(0, new ItemStack(Items.DIRT)), "Erde ist kein Medium");
        core.medium.setItem(0, ItemStack.EMPTY);
        var player = h.makeMockServerPlayerInLevel();
        player.setPos(net.minecraft.world.phys.Vec3.atCenterOf(h.absolutePos(new BlockPos(4, 2, 2))));
        be.openTerminal(player);
        h.assertTrue(player.containerMenu instanceof RobotMenu, "Rechtsklick öffnet nicht das Roboterfenster");
        RobotMenu menu = (RobotMenu) player.containerMenu;
        Runnable run = () -> menu.clickMenuButton(player, RobotMenu.RUN);

        run.run();
        h.assertTrue(!be.getComputer().isOn() && log(core, 0).toLowerCase().contains("medium"), "ohne Medium: " + log(core, 0));
        player.getInventory().setItem(0, stick);
        menu.quickMoveStack(player, RobotMenu.MEDIUM + 1 + 27);
        h.assertTrue(!core.medium.isEmpty() && player.getInventory().getItem(0).isEmpty(), "Umschalt-Klick steckt das Medium nicht ein");
        run.run();
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(!be.getComputer().isOn() && log(core, 0).contains("robot.lua") && core.mood().equals("error"), "ohne Datei: " + log(core, 0)))
                .thenExecute(() -> {
                    TestRig.writeFile(h, 9826, "robot.lua", "print('davor') local x = nil + 1");
                    run.run();
                })
                .thenWaitUntil(() -> h.assertTrue(!be.getComputer().isOn() && log(core, 0).contains("davor") && log(core, 0).contains("robot.lua:1") && core.mood().equals("error"), "Fehler: " + log(core, 0)))
                .thenExecute(() -> {
                    TestRig.writeFile(h, 9826, "robot.lua", """
                            local t = robot.tab("Action Log")
                            for i = 1, 40 do t.print("Zeile " .. i) end
                            print("im Log", (robot.tab("Action Log").getSize()), pcall(robot.tab, ""))
                            for i = 1, 4 do robot.tab("Tab " .. i) end
                            print("Grenze", (pcall(robot.tab, "zu viel")))
                            """);
                    run.run();
                    menu.clickMenuButton(player, RobotMenu.TABS + 1);
                })
                .thenWaitUntil(() -> {
                    String main = log(core, 0);
                    h.assertTrue(!be.getComputer().isOn() && main.contains("im Log") && main.contains("52") && !main.contains("davor") && !main.contains("Zeile"), "Log: " + main);
                    h.assertTrue(core.log.tabs().size() == 6 && main.matches("(?s).*Grenze\\s+false.*") && core.mood().equals("off"), "Tabs: " + core.log.tabs().size() + main);
                    var all = core.log.tabs().get(1).screen().withHistory();
                    h.assertTrue(all.getHeight() > 40 && all.getLine(0).strip().equals("Zeile 1") && all.getLine(39).strip().equals("Zeile 40"), "Verlauf: " + all.getHeight());
                })
                .thenExecute(() -> {
                    TestRig.writeFile(h, 9826, "robot.lua", "print('läuft') while true do sleep(1) end");
                    run.run();
                })
                .thenWaitUntil(() -> h.assertTrue(be.getComputer().isOn() && log(core, 0).contains("läuft") && core.log.tabs().size() == 1, "läuft nicht: " + log(core, 0)))
                .thenExecute(run)
                .thenExecute(() -> h.assertTrue(!be.getComputer().isOn() && log(core, 0).contains("läuft"), "Stopp: " + log(core, 0)))
                .thenExecute(run)
                .thenIdle(5)
                .thenExecute(() -> {
                    h.assertTrue(be.getComputer().isOn(), "startet nicht noch einmal");
                    core.medium.setItem(0, ItemStack.EMPTY);
                    h.assertTrue(!be.getComputer().isOn(), "läuft ohne Medium weiter");
                    player.closeContainer();
                })
                .thenSucceed();
    }

    private static String log(RobotCore core, int tab) {
        return TestRig.screen(core.log.tabs().get(tab).screen());
    }

    private static String items(GameTestHelper h) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(new BlockPos(4, 2, 4))).inflate(4)).stream()
                .map(e -> net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(e.getItem().getItem()).getPath()).collect(Collectors.joining(","));
    }
}
