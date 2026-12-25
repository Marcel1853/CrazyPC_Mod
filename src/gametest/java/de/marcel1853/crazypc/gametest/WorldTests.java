package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.api.ApiPeripheral;
import de.marcel1853.crazypc.api.ComputerAccess;
import de.marcel1853.crazypc.api.CrazyPcApi;
import de.marcel1853.crazypc.api.LuaApiException;
import de.marcel1853.crazypc.api.LuaMethods;
import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.blueprint.Graph;
import de.marcel1853.crazypc.blueprint.LuaCompiler;
import de.marcel1853.crazypc.blueprint.Node;
import de.marcel1853.crazypc.blueprint.NodeLibrary;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.world.AdapterBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Spieltests: Blöcke auslesen und steuern, Adapter mit Redstone, Mod-API. */
@EventBusSubscriber(modid = CrazyPC.MODID, bus = EventBusSubscriber.Bus.MOD)
final class WorldTests {
    private WorldTests() {
    }

    private static final BlockPos PC = new BlockPos(3, 1, 3);

    // ------------------------------------------------------------------ So bindet eine andere Mod sich ein

    /** Notenblock als „fremde Maschine“ mit eigenen Befehlen. */
    private static final class Machine implements ApiPeripheral {
        static final Machine INSTANCE = new Machine();
        final Set<ComputerAccess> computers = ConcurrentHashMap.newKeySet();

        @Override
        public String type() {
            return "testmod_maschine";
        }

        @Override
        public List<String> extraTypes() {
            return List.of("maschine");
        }

        @Override
        public void methods(LuaMethods m) {
            m.add("plus", (c, a) -> a.getInt(0) + a.getInt(1, 10));
            m.add("status", (c, a) -> Map.of("an", true, "liste", List.of("a", "b"), "pc", c.id()));
            m.addFast("zwei", (c, a) -> new Object[]{a.getTable(0).get("x"), "zweiter"});
            m.add("kaputt", (c, a) -> {
                throw new LuaApiException("Maschine klemmt");
            });
            m.add("absturz", (c, a) -> ((Object) null).toString());
            m.add("melde", (c, a) -> {
                computers.stream().filter(x -> x.id() == c.id()).forEach(x -> x.queueEvent("maschine", x.attachedName(), 7));
                return null;
            });
        }

        @Override
        public void attach(ComputerAccess computer) {
            computers.add(computer);
        }

        @Override
        public void detach(ComputerAccess computer) {
            computers.remove(computer);
        }
    }

    @SubscribeEvent
    static void capabilities(RegisterCapabilitiesEvent event) {
        event.registerBlock(CrazyPcApi.PERIPHERAL, (level, pos, state, be, side) -> Machine.INSTANCE, Blocks.NOTE_BLOCK);
        CrazyPcApi.registerLibrary("testmod", m -> m.add("hallo", (c, a) -> "Hallo " + a.getString(0, "Welt")));
        CrazyPcApi.registerProgram("testmod_programm", "testmod_lief = true");
    }

    // ------------------------------------------------------------------ Tests

    private static void fill(GameTestHelper h, BlockPos pos, int slot, Item item, int count) {
        ((Container) de.marcel1853.crazypc.gametest.PortTests.be(h, pos, BlockEntity.class)).setItem(slot, new ItemStack(item, count));
    }

    private static int count(GameTestHelper h, BlockPos pos, Item item) {
        return ((Container) de.marcel1853.crazypc.gametest.PortTests.be(h, pos, BlockEntity.class)).countItem(item);
    }

    private static void run(GameTestHelper h, int id, ComputerBlockEntity be, String lua) {
        TestRig.script(h, id, lua);
        h.runAfterDelay(5, () -> be.getComputer().turnOn());
        TestRig.succeedWhenScriptPassed(h, id, be);
    }

    /** Alles direkt am Computer: zwei Fässer, Ofen; dazu die Bausteine aus dem Blueprint-Editor. */
    static void auslesen(GameTestHelper h) {
        ComputerBlockEntity be = TestRig.computer(h, PC, 9811);
        TestRig.power(h, PC);
        BlockPos a = PC.east(), b = PC.west(), oven = PC.above();
        h.setBlock(a, Blocks.BARREL);
        h.setBlock(b, Blocks.BARREL);
        h.setBlock(oven, Blocks.FURNACE);
        h.setBlock(PC.south(), Blocks.STONE);
        fill(h, a, 0, Items.DIAMOND, 10);
        fill(h, a, 4, Items.COAL, 64);
        NodeLibrary lib = new NodeLibrary();
        Graph g = new Graph();
        Node start = g.add(lib.get("ev_start"), 0, 0), move = g.add(lib.get("ac_inv_move"), 0, 0), code = g.add(lib.get("lua_code"), 0, 0),
                n = g.add(lib.get("da_inv_count"), 0, 0);
        move.values.putAll(Map.of("in.von", "left", "in.nach", "right", "in.item", "coal", "in.anzahl", "5"));
        n.values.putAll(Map.of("in.kiste", "right", "in.item", "coal"));
        code.values.put("code", "bewegt, gezaehlt = a, b");
        g.connect(start, "then", move, "in");
        g.connect(move, "then", code, "in");
        g.connect(move, "bewegt", code, "a");
        g.connect(n, "zahl", code, "b");
        String plan = LuaCompiler.compile(g, "plan").lua();
        run(h, 9811, be, "local plan = [==[" + plan + "]==]\n" + """
                local voll, leer
                for _, s in ipairs({"left", "right"}) do
                  if #peripheral.call(s, "list") > 0 then voll = s else leer = s end
                end
                check("Typen", function()
                  assert(peripheral.getType(voll) == "minecraft:barrel", tostring(peripheral.getType(voll)))
                  assert(peripheral.hasType(voll, "inventory") and select("#", peripheral.find("inventory")) == 3)
                  assert(not peripheral.isPresent("back") and not peripheral.isPresent("front"), "Stein oder Luft ist kein Gerät")
                end)
                local k = peripheral.wrap(voll)
                check("Inhalt", function()
                  local l = k.list()
                  assert(k.size() == 27 and l[1].name == "minecraft:diamond" and l[1].count == 10 and l[5].count == 64)
                  local d = k.getItemDetail(1)
                  assert(d.maxCount == 64 and #d.displayName > 0 and k.getItemDetail(2) == nil)
                  assert(k.getComparator() > 0)
                end)
                check("Bewegen", function()
                  assert(k.pushItems(leer, 1, 4) == 4 and k.getItemDetail(1).count == 6)
                  assert(k.pushItems(leer, 1, 2, 9) == 2 and peripheral.call(leer, "list")[9].count == 2)
                  assert(k.pullItems(leer, 9) == 2 and k.pushItems(leer, 20) == 0)
                end)
                check("Ofen", function()
                  assert(k.pushItems("top", 5, 3, 2) == 3)            -- Kohle in den Brennstoffplatz
                  assert(k.pushItems("top", 1, 1, 3) == 0)            -- in den Ergebnisplatz geht nichts
                  local o = peripheral.wrap("top")
                  assert(o.getBlock().name == "minecraft:furnace" and o.getBlock().state.lit == false)
                end)
                check("Fehler", function()
                  assert(not pcall(k.pushItems, "gibtsnicht", 1) and not pcall(k.pushItems, leer, 99))
                end)
                check("Bausteine", function()
                  plan = plan:gsub('"(%a+)"', {left = '"' .. voll .. '"', right = '"' .. leer .. '"'})
                  assert(load(plan, "plan"))()
                  assert(bewegt == 5 and gezaehlt == 5, tostring(bewegt) .. " " .. tostring(gezaehlt))
                end)
                check("nichts verdoppelt", function()
                  local n = 0
                  for _, s in ipairs({voll, leer, "top"}) do for _, e in pairs(peripheral.call(s, "list")) do n = n + e.count end end
                  assert(n == 74, "Summe " .. n)
                end)
                """);
    }

    /** Adapter am Kabel: Redstone in beide Richtungen und der Block davor als Gerät. */
    static void adapter(GameTestHelper h) {
        ComputerBlockEntity be = TestRig.computer(h, PC, 9812);
        TestRig.power(h, PC);
        int red = DyeColor.RED.getId();
        BlockPos cable = PC.east(), one = cable.east(), two = cable.above();
        NetTests.conduit(h, cable, red);
        // Adapter 1 liest einen Kessel mit Wasser, Adapter 2 beschreibt ein Schild
        h.setBlock(one.east(), Blocks.WATER_CAULDRON.defaultBlockState().setValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL, 3));
        h.setBlock(one, ModBlocks.ADAPTER.get().defaultBlockState().setValue(AdapterBlock.FACING, Direction.EAST));
        h.setBlock(two, ModBlocks.ADAPTER.get().defaultBlockState().setValue(AdapterBlock.FACING, Direction.UP));
        h.setBlock(two.above(), Blocks.OAK_SIGN);
        BlockPos three = cable.north();
        h.setBlock(three, ModBlocks.ADAPTER.get().defaultBlockState().setValue(AdapterBlock.FACING, Direction.NORTH));
        for (BlockPos p : new BlockPos[]{three.north(), PC.west()}) h.setBlock(p, Blocks.BARREL);
        fill(h, three.north(), 0, Items.DIAMOND, 7);
        fill(h, PC.west(), 0, Items.DIAMOND, 5);
        h.setBlock(one.south(), Blocks.REDSTONE_LAMP);
        TestRig.script(h, 9812, """
                check("Netz", function() sleep(1) assert(select("#", peripheral.find("adapter")) == 3) end)
                check("Items nicht durchs Kabel", function()
                  local nah = peripheral.wrap(peripheral.hasType("left", "inventory") and "left" or "right")
                  local fern
                  for _, n in ipairs(peripheral.getNames()) do if n:find("^barrel_") then fern = n end end
                  assert(peripheral.call(fern, "list")[1].count == 7, "lesen geht weiter")
                  local ok, e = pcall(nah.pushItems, fern, 1) assert(not ok and e:find("Netzwerkkabel"), tostring(e))
                  assert(not pcall(nah.pullItems, fern, 1) and not pcall(peripheral.call, fern, "pushItems", fern, 1))
                  assert(nah.list()[1].count == 5 and peripheral.call(fern, "list")[1].count == 7)
                end)
                local kessel, schild = peripheral.find("fluid_storage"), peripheral.find("sign")
                check("Kessel", function()
                  assert(kessel.tanks()[1].name == "minecraft:water" and kessel.tanks()[1].amount == 1000)
                  assert(kessel.getBlock().state.level == 3)
                end)
                check("Flüssigkeit nicht durchs Kabel", function()
                  local name
                  for _, n in ipairs(peripheral.getNames()) do if peripheral.hasType(n, "fluid_storage") then name = n end end
                  local ok, e = pcall(kessel.pushFluid, name, 1000)
                  assert(not ok and e:find("Netzwerkkabel"), tostring(e))
                  assert(not pcall(kessel.pullFluid, name) and kessel.tanks()[1].amount == 1000)
                end)
                check("Schild", function()
                  assert(schild.setSignText("Hallo", "Grüße"))
                  assert(schild.getSignText()[2] == "Grüße")
                end)
                local a = peripheral.find("adapter", function(_, p) return p.getBlockName():find("cauldron") end)
                check("Redstone", function()
                  a.setAnalogOutput("south", 9)
                  sleep(0.2) assert(not a.getInput(), "eigenes Signal gelesen")
                  assert(a.getAnalogOutput("south") == 9 and a.getAnalogOutput("up") == 0 and not a.getInput("north"))
                  local h = fs.open("bereit.txt", "w") h.write("ja") h.close()
                  local t = os.startTimer(15)
                  while true do
                    local e, n = os.pullEvent()
                    if e == "timer" and n == t then error("kein Ereignis redstone") end
                    -- Der Block berührt auch den Nachbar-Adapter, dessen Meldung kann zuerst kommen
                    if e == "redstone" and type(n) == "string" and n:find("^adapter_") and a.getInput() then break end
                  end
                  assert(a.getAnalogInput("north") == 15 and a.getInput())
                end)
                """);
        h.runAfterDelay(5, () -> be.getComputer().turnOn());
        boolean[] placed = {false};
        h.onEachTick(() -> {
            if (placed[0] || TestRig.readFile(h, 9812, "bereit.txt") == null) return;
            placed[0] = true;
            h.runAfterDelay(4, () -> {
                h.assertTrue(h.getBlockState(one.south()).getValue(RedstoneLampBlock.LIT), "Lampe am Adapter leuchtet nicht");
                h.setBlock(one.north(), Blocks.REDSTONE_BLOCK);
            });
        });
        TestRig.succeedWhenScriptPassed(h, 9812, be);
    }

    /** Andere Mod: eigener Block, eigene Lua-Bibliothek, eigenes Programm. */
    static void modApi(GameTestHelper h) {
        ComputerBlockEntity be = TestRig.computer(h, PC, 9813);
        TestRig.power(h, PC);
        h.setBlock(PC.east(), Blocks.NOTE_BLOCK);
        run(h, 9813, be, """
                local m = peripheral.find("testmod_maschine")
                check("Block", function()
                  assert(m, "nicht gefunden") assert(peripheral.find("maschine"))
                  assert(m.plus(2, 3) == 5 and m.plus(2) == 12)
                  local s = m.status()
                  assert(s.an == true and s.liste[2] == "b" and s.pc == os.getComputerID())
                  local x, y = m.zwei({x = 4})
                  assert(x == 4 and y == "zweiter")
                  assert(m.getBlock().name == "minecraft:note_block")
                end)
                check("Fehler bleiben im Programm", function()
                  local ok, e = pcall(m.kaputt) assert(not ok and tostring(e):find("klemmt"))
                  assert(not pcall(m.absturz) and not pcall(m.plus, "x") and not pcall(m.plus, print))
                end)
                check("Ereignis", function()
                  m.melde()
                  local _, name, wert = os.pullEvent("maschine")
                  assert(peripheral.getType(name) == "testmod_maschine" and wert == 7)
                end)
                check("Bibliothek", function() assert(testmod.hallo() == "Hallo Welt" and testmod.hallo("Du") == "Hallo Du") end)
                check("Programm", function() assert(fs.exists("rom/programs/testmod_programm.lua")) end)
                """);
    }

    /** Welt wird geladen: Computer war an und startet von selbst – der Monitorverbund muss dann schon stehen. */
    static void startMitMonitor(GameTestHelper h) {
        ComputerBlockEntity be = TestRig.computer(h, PC, 9814);
        TestRig.power(h, PC);
        for (int x = 0; x < 3; x++) for (int y = 1; y < 3; y++) h.setBlock(PC.offset(x, y, 0), ModBlocks.ADVANCED_EXPANDABLE_MONITOR.get());
        TestRig.script(h, 9814, """
                check("Monitor", function()
                  local m = peripheral.wrap("top")
                  m.write("Hallo")
                  assert(m.getSize() > 0)
                end)
                """);
        BlockPos p = h.absolutePos(PC);
        var server = h.getLevel().getServer();
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(),
                "data merge block " + p.getX() + " " + p.getY() + " " + p.getZ() + " {On:1b,Energy:{energy:50000}}");
        h.runAfterDelay(4, () -> {
            h.assertTrue(!be.getComputer().isOn(), "Computer startet, bevor die Nachbarn bereit sind");
            h.assertTrue(be.saveWithoutMetadata(h.getLevel().registryAccess()).getBoolean("On"), "beim Warten als aus gespeichert");
        });
        TestRig.succeedWhenScriptPassed(h, 9814, be);
    }
}
