package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.robot.RobotBlockEntity;
import de.marcel1853.crazypc.robot.RobotCore;
import de.marcel1853.crazypc.security.PlayerRef;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

import java.util.function.Consumer;

/** Spieltests für die Arbeit des Roboters: abbauen, setzen, Kisten, Werkzeug – und wo er nicht darf. */
final class RobotWorkTests {
    private static final BlockPos ROBOT = new BlockPos(4, 2, 4), FRONT = ROBOT.north(), CHEST = ROBOT.south();

    private RobotWorkTests() {
    }

    private static String result(GameTestHelper h, RobotBlockEntity be, int drive) {
        String res = TestRig.readFile(h, drive, "ergebnis.txt");
        h.assertTrue(res != null && res.contains("FERTIG"), "Kein Ergebnis: " + TestRig.screen(be.core().be().getComputer().terminal));
        h.assertTrue(!res.contains("FEHLER"), res);
        return res;
    }

    static void arbeiten(GameTestHelper h) {
        RobotBlockEntity be = RobotTests.robot(h, ROBOT, 9827);
        RobotCore core = be.core();
        core.gear.setItem(RobotCore.LEFT, new ItemStack(Items.IRON_PICKAXE));
        ItemStack shovel = new ItemStack(Items.IRON_SHOVEL);
        shovel.setDamageValue(shovel.getMaxDamage() - 1);
        core.gear.setItem(RobotCore.RIGHT, shovel);
        core.items.setItem(0, new ItemStack(Items.DIRT, 10));
        h.setBlock(FRONT, Blocks.STONE);
        h.setBlock(CHEST, Blocks.CHEST);
        h.setBlock(ROBOT.below(), Blocks.OBSIDIAN);
        h.setBlock(FRONT.below(), Blocks.OAK_PLANKS);   // sonst fallen die Items zu tief
        TestRig.script(h, 9827, """
                local function no(ok, why) assert(ok == false and type(why) == "string", tostring(ok) .. " " .. tostring(why)) end
                check("falsches Werkzeug", function() no(robot.dig("down")) end)
                check("Stein", function()
                  assert(robot.inspect().name == "minecraft:stone")
                  local voll = robot.getEnergy()
                  assert(robot.dig())
                  assert(voll - robot.getEnergy() >= 60)
                  assert(robot.isFree("front") and robot.inspect() == nil)
                  assert(robot.getItem(2).name == "minecraft:cobblestone", "nicht eingesammelt")
                  no(robot.dig())
                end)
                check("setzen", function()
                  robot.select(2)
                  assert(robot.place())
                  assert(robot.getItem() == nil and robot.inspect("front").name == "minecraft:cobblestone")
                  no(robot.place())
                  robot.select(1)
                  no(robot.place())
                  no(robot.put("front"))
                  no(robot.drop())
                  assert(robot.dig())
                end)
                check("Kiste", function()
                  robot.select(1)
                  no(robot.take("back"))
                  local n = robot.put("back", 4)
                  assert(n == 4 and robot.getItem().count == 6, n)
                  n = robot.take("back", 3)
                  assert(n == 3 and robot.getItem().count == 9, n)
                end)
                check("fallen lassen", function()
                  assert(robot.drop("front", 2) == 2 and robot.getItem().count == 7)
                  sleep(1)
                  local n = robot.collect()
                  assert(n == 2 and robot.getItem().count == 9, n)
                end)
                check("Schaufel bricht", function()
                  assert(robot.place("front"))
                  assert(robot.dig("front"))
                  assert(robot.getEquipment("right") == nil and robot.getItem().count == 9)
                end)
                check("Kiste abbauen", function() assert(robot.dig("back")) assert(robot.getItem().count == 10, robot.getItem().count) end)
                check("falsche Angaben", function() assert(not pcall(robot.dig, "quatsch")) assert(not pcall(robot.put, "front", "viel")) end)
                """);
        RobotTests.endless(h, 9827);
        h.runAfterDelay(5, () -> core.start(null));
        h.succeedWhen(() -> {
            result(h, be, 9827);
            // Stein und Bruchstein; Erde schafft die Schaufel, die Kiste die bloße Hand
            int worn = core.gear.getItem(RobotCore.LEFT).getDamageValue();
            h.assertTrue(worn == 2, "Spitzhacke abgenutzt: " + worn);
            h.assertTrue(h.getBlockState(ROBOT.below()).is(Blocks.OBSIDIAN) && h.getBlockState(CHEST).isAir(), "Blöcke");
        });
    }

    /** Eine Grundstücks-Mod verbietet dem Besitzer des Roboters alles nördlich der Linie, dazu ein fremdes gesichertes Netz. */
    static void schutz(GameTestHelper h) {
        PlayerRef me = SecurityTests.someone("Baumeister"), other = SecurityTests.someone("Nachbar");
        RobotBlockEntity be = RobotTests.robot(h, ROBOT.south(), 9828);
        be.setNetOwner(me);
        RobotCore core = be.core();
        core.gear.setItem(RobotCore.LEFT, new ItemStack(Items.IRON_PICKAXE));
        core.items.setItem(0, new ItemStack(Items.DIRT, 10));
        BlockPos claim = h.absolutePos(FRONT), pc = h.absolutePos(ROBOT.west());
        h.setBlock(ROBOT.west(), ModBlocks.COMPUTER.get());
        NetTests.conduit(h, ROBOT.west().north(), 14);
        SecurityTests.lock(h, ROBOT.west().north(2), other);
        Consumer<BreakBlockEvent> noBreak = e -> {
            if (mine(e.getPlayer(), me) && e.getPos().equals(claim)) e.setCanceled(true);
        };
        Consumer<BlockEvent.EntityPlaceEvent> noPlace = e -> {
            if (e.getEntity() instanceof Player p && mine(p, me) && e.getPos().equals(claim)) e.setCanceled(true);
        };
        Consumer<PlayerInteractEvent.RightClickBlock> noUse = e -> {
            if (mine(e.getEntity(), me) && e.getPos().equals(claim)) e.setCanceled(true);
        };
        NeoForge.EVENT_BUS.addListener(BreakBlockEvent.class, noBreak);
        NeoForge.EVENT_BUS.addListener(BlockEvent.EntityPlaceEvent.class, noPlace);
        NeoForge.EVENT_BUS.addListener(PlayerInteractEvent.RightClickBlock.class, noUse);
        TestRig.script(h, 9828, """
                local function no(ok, why) assert(ok == false and type(why) == "string", tostring(ok) .. " " .. tostring(why)) end
                check("erlaubt", function() assert(robot.forward()) end)
                check("fahren", function() no(robot.forward()) end)
                check("setzen", function() no(robot.place()) assert(robot.isFree("front") and robot.getItem(1).count == 10) end)
                fs.open("bereit.txt", "w").close()
                while not fs.exists("kiste.txt") do sleep(0.1) end
                check("Kiste", function() no(robot.put()) no(robot.take()) no(robot.dig()) assert(robot.inspect().name == "minecraft:chest") end)
                check("fremdes Netz", function() assert(robot.turnLeft()) assert(robot.inspect().name == "crazypc:computer") no(robot.dig()) end)
                """);
        RobotTests.endless(h, 9828);
        h.runAfterDelay(5, () -> core.start(null));
        boolean[] chest = {false};
        h.succeedWhen(() -> {
            if (!chest[0] && TestRig.readFile(h, 9828, "bereit.txt") != null) {
                chest[0] = true;
                h.setBlock(FRONT, Blocks.CHEST);
                TestRig.writeFile(h, 9828, "kiste.txt", "da");
            }
            result(h, be, 9828);
            h.assertTrue(h.getLevel().getBlockState(pc).is(ModBlocks.COMPUTER.get()), "fremder Computer abgebaut");
            h.assertTrue(core.be().netOwner().is(me.id()) && core.gear.getItem(RobotCore.LEFT).getDamageValue() == 0, "Besitzer oder Werkzeug");
            NeoForge.EVENT_BUS.unregister(noBreak);
            NeoForge.EVENT_BUS.unregister(noPlace);
            NeoForge.EVENT_BUS.unregister(noUse);
        });
    }

    /** Mit dem Schwert: Das Schwein ist nach zwei Schlägen weg, Haustier und Namensschild bleiben verschont. */
    static void kaempfen(GameTestHelper h) {
        RobotBlockEntity be = RobotTests.robot(h, ROBOT, 9829);
        RobotCore core = be.core();
        core.gear.setItem(RobotCore.LEFT, new ItemStack(Items.IRON_PICKAXE));
        core.gear.setItem(RobotCore.RIGHT, new ItemStack(Items.IRON_SWORD));
        for (BlockPos p : new BlockPos[]{FRONT, CHEST}) {
            h.setBlock(p.below(), Blocks.OAK_PLANKS);
            for (BlockPos side : new BlockPos[]{p.west(), p.east(), p == FRONT ? p.north() : p.south()}) h.setBlock(side, Blocks.GLASS);
        }
        var pig = h.spawnWithNoFreeWill(EntityTypes.PIG, FRONT);
        var wolf = h.spawnWithNoFreeWill(EntityTypes.WOLF, CHEST);
        var player = h.makeMockServerPlayerInLevel();
        wolf.tame(player);
        h.getLevel().getServer().getPlayerList().remove(player);
        var cow = h.spawnWithNoFreeWill(EntityTypes.COW, CHEST);
        cow.setCustomName(net.minecraft.network.chat.Component.literal("Berta"));
        TestRig.script(h, 9829, """
                local function no(ok, why) assert(ok == false and type(why) == "string", tostring(ok) .. " " .. tostring(why)) end
                check("Schwein", function()
                  local n = 0
                  while robot.attack() do n = n + 1 end
                  assert(n == 2, n)
                  sleep(0.5)
                  robot.collect()
                  assert(robot.getItem(1).name == "minecraft:porkchop")
                end)
                check("verschont", function() no(robot.attack("back")) end)
                check("niemand da", function() no(robot.attack("up")) end)
                """);
        RobotTests.endless(h, 9829);
        h.runAfterDelay(5, () -> core.start(null));
        h.succeedWhen(() -> {
            result(h, be, 9829);
            h.assertTrue(!pig.isAlive() && wolf.isAlive() && wolf.getHealth() == wolf.getMaxHealth() && cow.getHealth() == cow.getMaxHealth(), "falsche Tiere getroffen");
            h.assertTrue(core.gear.getItem(RobotCore.RIGHT).getDamageValue() == 2 && core.gear.getItem(RobotCore.LEFT).getDamageValue() == 0, "Abnutzung");
        });
    }

    private static boolean mine(Player p, PlayerRef owner) {
        return owner.is(p.getUUID());
    }
}
