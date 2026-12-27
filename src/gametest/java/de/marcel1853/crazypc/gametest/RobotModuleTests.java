package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.blueprint.Graph;
import de.marcel1853.crazypc.blueprint.LuaCompiler;
import de.marcel1853.crazypc.blueprint.Node;
import de.marcel1853.crazypc.blueprint.NodeLibrary;
import de.marcel1853.crazypc.config.CrazyConfig;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.core.init.ModItems;
import de.marcel1853.crazypc.enet.EnetChunks;
import de.marcel1853.crazypc.enet.RadioBlockEntity;
import de.marcel1853.crazypc.robot.RobotBlockEntity;
import de.marcel1853.crazypc.robot.RobotCore;
import de.marcel1853.crazypc.security.PlayerRef;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Spieltests für die Module des Roboters und seine fertigen Programme. */
final class RobotModuleTests {
    private RobotModuleTests() {
    }

    /** robot.lua = fertiges Programm aus /rom/roboter, eine Einstellung geändert. */
    private static void ready(GameTestHelper h, int drive, String name, String from, String to) {
        TestRig.writeFile(h, drive, "robot.lua", "local h = fs.open('/rom/roboter/" + name + ".lua', 'r') local s = h.readAll() h.close()\n"
                + "local a, n = s:gsub('" + from + "', '" + to + "') assert(n == 1) assert(load(a, '" + name + "'))()");
    }

    private static void result(GameTestHelper h, int drive, RobotBlockEntity robot) {
        String res = TestRig.readFile(h, drive, "ergebnis.txt");
        h.assertTrue(res != null && res.contains("FERTIG"), "Kein Ergebnis: " + TestRig.screen(robot.getComputer().terminal));
        h.assertTrue(!res.contains("FEHLER"), res);
    }

    /** Fernsteuerung vom PC: Daten abfragen, mit Tasten fahren, Schlüssel; während der Fahrt geht kein Befehl verloren. */
    static void funk(GameTestHelper h) {
        BlockPos start = new BlockPos(5, 2, 6), end = new BlockPos(5, 2, 2), pc = new BlockPos(1, 1, 1);
        RobotBlockEntity be = RobotTests.robot(h, start, 9844);
        RobotCore core = be.core();
        core.gear.setItem(RobotCore.BACK, new ItemStack(ModItems.ROBOT_RADIO.get()));
        PlayerRef owner = SecurityTests.someone("Funker");
        be.setNetOwner(owner);
        ready(h, 9844, "funk", "schluessel = nil", "schluessel = \"geheim\"");
        ComputerBlockEntity computer = TestRig.computer(h, pc, 9845);
        TestRig.power(h, pc);
        h.setBlock(pc.south().below(), ModBlocks.CREATIVE_ENERGY.get());
        h.setBlock(pc.south(), ModBlocks.RADIO_MODEM.get());
        h.getBlockEntity(pc.south(), RadioBlockEntity.class).setNet(core.radio().net());
        String script = """
                for i = 1, 60 do if enet.isAvailable() then break end sleep(0.1) end
                enet.open()
                enet.setKey("geheim")
                local function frage(daten)
                  daten.nummer = math.random(1e6)
                  enet.send(id, daten, "roboter")
                  while true do
                    local von, m = enet.receive("roboter", 8)
                    assert(von == id, "keine Antwort")
                    if m.nummer == daten.nummer then return m end
                  end
                end
                check("finden", function()
                  for i = 1, 50 do if enet.lookup("roboter") == id then return end sleep(0.2) end
                  error("nicht gefunden")
                end)
                check("Daten zurück", function()
                  local s = frage({art = "abfrage"}).status
                  assert(s.energy > 0 and s.maxEnergy == 100000 and s.usedSlots == 0 and s.facing == "north" and s.id == id)
                end)
                check("Grund kommt zurück", function()
                  local m = frage({art = "befehl", befehl = "dig"})
                  assert(m.ok == false and type(m.grund) == "string", tostring(m.grund))
                end)
                check("nichts Fremdes", function()
                  enet.send(id, {art = "befehl", befehl = "setNet", a = "weg", nummer = 1}, "roboter")
                  local _, m = enet.receive("roboter", 1)
                  assert(m == nil or m.art == "meldung")
                end)
                check("nichts geht verloren", function()
                  for i = 1, 3 do enet.send(id, {art = "befehl", befehl = "forward", nummer = i}, "roboter") end
                  for i = 1, 3 do local _, m repeat _, m = enet.receive("roboter", 8) until not m or m.art == "antwort" assert(m and m.nummer == i and m.ok, "Befehl " .. i) end
                end)
                check("meldet sich selbst", function()
                  local _, m = enet.receive("roboter", 12)
                  assert(m and m.art == "meldung" and m.status.energy > 0 and m.status.x == nil, "keine Meldung")
                end)
                check("mit Tasten", function()
                  parallel.waitForAny(function() shell.run("roboter", "steuern", tostring(id), "geheim") end, function()
                    sleep(1) os.queueEvent("key", keys.up) sleep(2) os.queueEvent("key", keys.q) sleep(9) error("beendet nicht")
                  end)
                end)
                check("falscher Schlüssel", function()
                  enet.setKey("falsch")
                  enet.send(id, {art = "abfrage"}, "roboter")
                  assert(enet.receive("roboter", 1) == nil)
                end)
                """;
        h.runAfterDelay(5, () -> {
            core.start(null);
            TestRig.script(h, 9845, "local id = " + be.getComputer().getId() + "\n" + script);   // seine Nummer bekommt er erst beim Start
            computer.getComputer().turnOn();
        });
        h.succeedWhen(() -> {
            result(h, 9845, core.be());
            h.assertTrue(core.be().getBlockPos().equals(h.absolutePos(end)), "steht bei " + h.relativePos(core.be().getBlockPos()));
        });
    }

    /** Sensor-Modul: Blöcke und Tiere aus Sicht des Roboters; ohne Modul gibt es einen Grund. */
    static void sensor(GameTestHelper h) {
        BlockPos pos = new BlockPos(4, 2, 4);
        RobotBlockEntity be = RobotTests.robot(h, pos, 9846);
        be.core().items.setItem(0, new ItemStack(ModItems.ROBOT_SENSOR.get()));
        h.setBlock(pos.north(2).east(), Blocks.EMERALD_BLOCK);
        h.setBlock(pos.south(2).below(), Blocks.STONE);
        h.spawnWithNoFreeWill(EntityTypes.PIG, pos.south(2));
        TestRig.script(h, 9846, """
                check("ohne Modul", function()
                  local ok, why = robot.scan(4) assert(ok == false and type(why) == "string")
                  ok, why = robot.getEntities() assert(ok == false and type(why) == "string")
                  assert(robot.equip("left"))
                end)
                local function smaragd(vorn, rechts)
                  local l = robot.scan(4, "minecraft:emerald_block")
                  assert(#l == 1 and l[1].front == vorn and l[1].right == rechts and l[1].up == 0, #l .. " " .. tostring(l[1] and l[1].front) .. " " .. tostring(l[1] and l[1].right))
                end
                check("suchen", function()
                  local vorher = robot.getEnergy()
                  smaragd(2, 1)
                  assert(vorher - robot.getEnergy() >= 80)
                  robot.turnRight()
                  smaragd(1, -2)
                  robot.turnLeft()
                end)
                check("Tiere", function()
                  local l = robot.getEntities(4, "animal")
                  assert(#l == 1 and math.floor(l[1].front + 0.5) == -2, tostring(l[1] and l[1].front))
                  assert(#robot.getEntities(4, "monster") == 0)
                end)
                check("falsche Angaben", function() assert(not pcall(robot.scan, 99)) assert(not pcall(robot.scan, 0)) end)
                """);
        RobotTests.endless(h, 9846);
        h.runAfterDelay(5, () -> be.core().start(null));
        h.succeedWhen(() -> result(h, 9846, be));
    }

    /** Chunk-Loader-Modul: nur bei laufendem Programm, folgt dem Roboter und zählt zur Grenze des Besitzers. */
    static void chunks(GameTestHelper h) {
        BlockPos pos = new BlockPos(4, 2, 4), at = h.absolutePos(pos);
        RobotBlockEntity be = RobotTests.robot(h, pos, 9847);
        RobotCore core = be.core();
        PlayerRef owner = SecurityTests.someone("Lader");
        be.setNetOwner(owner);
        core.gear.setItem(RobotCore.LEFT, new ItemStack(ModItems.ROBOT_CHUNKS.get()));
        TestRig.script(h, 9847, """
                sleep(0.5)
                check("geladen", function() assert(robot.isChunkLoaded()) end)
                check("fährt weiter", function() assert(robot.forward()) assert(robot.forward()) sleep(0.2) assert(robot.isChunkLoaded()) end)
                """);
        RobotTests.endless(h, 9847);
        var level = h.getLevel();
        int limit = CrazyConfig.enetChunkLimit();
        BlockPos far = at.offset(0, 0, 0).above(50);
        h.runAfterDelay(5, () -> core.start(null));
        int[] step = {0};
        h.succeedWhen(() -> {
            result(h, 9847, core.be());
            if (step[0] == 0) {
                step[0] = 1;
                // Der Roboter belegt einen Platz: Einer weniger als erlaubt geht noch
                int free = 0;
                for (int i = 0; i < limit; i++) if (EnetChunks.claim(level, far.above(i), owner.id(), far, 1)) free++;
                for (int i = 0; i < limit; i++) EnetChunks.release(level, far.above(i), owner.id(), far, 1);
                h.assertTrue(free == limit - 1, "frei: " + free + " von " + limit);
                core.be().getComputer().shutdown();
            }
            h.assertTrue(!core.be().getComputer().isOn(), "läuft noch");
            h.assertTrue(!core.chunkLoading(), "nach dem Stopp noch angemeldet");
        });
    }

    private static int count(GameTestHelper h, BlockPos chest, Item item) {
        BlockEntity be = h.getLevel().getBlockEntity(h.absolutePos(chest));
        int n = 0;
        if (be instanceof Container c) for (int i = 0; i < c.getContainerSize(); i++) if (c.getItem(i).is(item)) n += c.getItem(i).getCount();
        return n;
    }

    /** Fertige Programme: Der Tunnel ist gegraben und liegt in der Kiste, der Baum ist gefällt und neu gepflanzt. */
    static void programme(GameTestHelper h) {
        BlockPos digger = new BlockPos(1, 2, 5), farmer = new BlockPos(5, 2, 5);
        RobotCore tunnel = RobotTests.robot(h, digger, 9848).core(), tree = RobotTests.robot(h, farmer, 9849).core();
        for (BlockPos p : new BlockPos[]{digger, farmer}) h.setBlock(p.south(), Blocks.CHEST);
        tunnel.gear.setItem(RobotCore.LEFT, new ItemStack(Items.IRON_PICKAXE));
        for (int i = 1; i <= 3; i++) for (int y = 0; y < 2; y++) h.setBlock(digger.north(i).above(y), Blocks.STONE);
        ready(h, 9848, "tunnel", "laenge = 16", "laenge = 2");
        tree.gear.setItem(RobotCore.LEFT, new ItemStack(Items.IRON_AXE));
        tree.items.setItem(3, new ItemStack(Items.BIRCH_SAPLING, 2));
        h.setBlock(farmer.north().below(), Blocks.DIRT);
        for (int y = 0; y < 2; y++) h.setBlock(farmer.north().above(y), Blocks.BIRCH_LOG);
        ready(h, 9849, "baum", "pause = 10", "pause = 1");
        h.runAfterDelay(5, () -> {
            tunnel.start(null);
            tree.start(null);
        });
        h.succeedWhen(() -> {
            int stone = count(h, digger.south(), Items.COBBLESTONE), logs = count(h, farmer.south(), Items.BIRCH_LOG);
            h.assertTrue(stone == 4, "Bruchstein in der Kiste: " + stone);
            h.assertTrue(tunnel.be().getBlockPos().equals(h.absolutePos(digger)), "Tunnelroboter nicht zurück");
            h.assertTrue(h.getBlockState(digger.north(3)).is(Blocks.STONE) && h.getBlockState(digger.north(2)).isAir(), "Tunnel");
            h.assertTrue(logs == 2, "Holz in der Kiste: " + logs);
            h.assertTrue(h.getBlockState(farmer.north()).is(Blocks.BIRCH_SAPLING), "nicht neu gepflanzt");
            h.assertTrue(tree.be().getBlockPos().equals(h.absolutePos(farmer)), "Baumroboter nicht zurück");
        });
    }

    private static Node node(Graph g, String id, String... values) {
        Node n = g.add(new NodeLibrary().get(id), 0, 0);
        for (int i = 0; i < values.length; i += 2) n.values.put(values[i], values[i + 1]);
        return n;
    }

    /** Ein Plan aus dem Blueprint-Editor als robot.lua: abbauen, fahren, bei „Geht nicht“ den Grund ausgeben. */
    static void blueprint(GameTestHelper h) {
        BlockPos pos = new BlockPos(4, 2, 5);
        RobotCore core = RobotTests.robot(h, pos, 9850).core();
        core.gear.setItem(RobotCore.LEFT, new ItemStack(Items.IRON_PICKAXE));
        h.setBlock(pos.north(), Blocks.STONE);
        h.setBlock(pos.north(2), Blocks.STONE);
        Graph g = new Graph();
        Node start = node(g, "ev_start"), dig = node(g, "ac_robot_work", "was", "dig"), move = node(g, "ac_robot_move", "wohin", "forward");
        Node again = node(g, "ac_robot_move", "wohin", "forward"), face = node(g, "ac_robot_face", "gesicht", "work"), print = node(g, "ac_print");
        g.connect(start, "then", dig, "in");
        g.connect(dig, "then", move, "in");
        g.connect(move, "then", face, "in");
        g.connect(face, "then", again, "in");
        g.connect(again, "sonst", print, "in");
        g.connect(again, "grund", print, "text");
        TestRig.writeFile(h, 9850, "robot.lua", LuaCompiler.compile(g, "robot").lua());
        h.runAfterDelay(5, () -> core.start(null));
        h.succeedWhen(() -> {
            String log = TestRig.screen(core.log.main());
            h.assertTrue(core.be().getBlockPos().equals(h.absolutePos(pos.north())), "steht bei " + h.relativePos(core.be().getBlockPos()) + ": " + log);
            h.assertTrue(core.items.getItem(0).is(Items.COBBLESTONE) && log.contains("Weg"), log);
        });
    }
}
