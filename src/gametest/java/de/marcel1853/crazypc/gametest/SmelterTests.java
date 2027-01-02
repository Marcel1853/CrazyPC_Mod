package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.conduit.ConduitBlockEntity;
import de.marcel1853.crazypc.conduit.ConduitGeometry;
import de.marcel1853.crazypc.conduit.ConduitTypes;
import de.marcel1853.crazypc.conduit.ConnectorSettings;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.core.init.ModItems;
import de.marcel1853.crazypc.core.init.ModResources;
import de.marcel1853.crazypc.client.os.LuaLibrary;
import de.marcel1853.crazypc.machine.MachineUpgrade;
import de.marcel1853.crazypc.smelter.SmelterBlock;
import de.marcel1853.crazypc.smelter.SmelterBlockEntity;
import de.marcel1853.crazypc.smelter.SmelterMenu;
import de.marcel1853.crazypc.smelter.SmelterPort;
import de.marcel1853.crazypc.smelter.SmelterShape;
import de.marcel1853.crazypc.smelter.SmelterStatus;
import de.marcel1853.crazypc.smelter.SmelterTier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.stream.Collectors;

/** Spieltests für den Schmelzofen: Aufbau, Kohle, Strom, Leitungsbündel mit Computer, Fenster. */
final class SmelterTests {
    private SmelterTests() {
    }

    private static final BlockPos P = new BlockPos(2, 1, 2);

    private static BlockState block(String part, int tier) {
        return ModResources.SMELTER.get("smelter_" + part + "_" + tier).get().defaultBlockState();
    }

    /** Stelle 1 des Würfels ist unten vorn rechts; core = 1 oder 2, port = 0 (keiner) bis 8. */
    static SmelterBlockEntity build(GameTestHelper h, BlockPos first, Direction facing, int tier, int core, int port) {
        for (int i = 1; i <= SmelterShape.CELLS; i++) {
            BlockState s = block(i == core ? "core" : i == port ? "port" : "wall", tier);
            h.setBlock(SmelterShape.at(first, facing, i), i == core ? s.setValue(SmelterBlock.FACING, facing) : s);
        }
        return de.marcel1853.crazypc.gametest.PortTests.be(h, SmelterShape.at(first, facing, core), SmelterBlockEntity.class);
    }

    private static int cells(GameTestHelper h, BlockPos first, Direction facing) {
        int n = 0;
        for (int i = 1; i <= SmelterShape.CELLS; i++) {
            BlockState s = h.getBlockState(SmelterShape.at(first, facing, i));
            if (s.getBlock() instanceof SmelterBlock && s.getValue(SmelterBlock.CELL) == i && s.getValue(SmelterBlock.FACING) == facing) n++;
        }
        return n;
    }

    private static void upgrade(SmelterBlockEntity be, MachineUpgrade u, int count) {
        be.setItem(be.tier().upgradeSlot(u), new ItemStack(ModItems.MACHINE_UPGRADES.get(u).get(), count));
    }

    private static String content(SmelterBlockEntity be) {
        StringBuilder s = new StringBuilder(be.status() + " " + be.temperature() + " °C, Strom " + be.energy.getAmountAsInt() + ": ");
        for (int i = 0; i < be.getContainerSize(); i++) if (!be.getItem(i).isEmpty()) s.append(i).append('=').append(be.getItem(i)).append(' ');
        return s.toString();
    }

    private static int made(SmelterBlockEntity be, Item item) {
        int n = 0;
        for (int i = 1; i < be.tier().rows * 2; i += 2) if (be.getItem(i).is(item)) n += be.getItem(i).getCount();
        return n;
    }

    /** Alle Richtungen, Kern links und rechts, Seite an Seite; fehlt ein Block, sind sofort alle wieder einzeln. */
    static void bau(GameTestHelper h) {
        BlockPos b = P.east(3), other = new BlockPos(5, 1, 6);
        build(h, P, Direction.NORTH, 1, 1, 0);
        build(h, P.east(2), Direction.NORTH, 1, 2, 7);           // direkt daneben, gleiche Stufe
        build(h, other, Direction.EAST, 2, 2, 8);
        SmelterBlockEntity bare = build(h, new BlockPos(2, 4, 2), Direction.SOUTH, 2, 1, 0);   // elektrisch ohne Anschluss
        h.runAfterDelay(12, () -> {
            h.assertTrue(cells(h, P, Direction.NORTH) == 8 && cells(h, P.east(2), Direction.NORTH) == 8, "nebeneinander: " + cells(h, P, Direction.NORTH) + "/" + cells(h, P.east(2), Direction.NORTH));
            h.assertTrue(cells(h, other, Direction.EAST) == 8, "nach Osten: " + cells(h, other, Direction.EAST));
            h.assertTrue(!bare.formed() && bare.status() == SmelterStatus.INCOMPLETE, "Stufe 2 läuft ohne Anschluss");
            BlockPos port = SmelterShape.at(P.east(2), Direction.NORTH, 7);
            h.assertTrue(de.marcel1853.crazypc.gametest.PortTests.be(h, port, SmelterPort.class).core() != null, "Anschluss kennt den Kern nicht");
            BlockState s = h.getBlockState(SmelterShape.at(P, Direction.NORTH, 3));
            h.assertTrue(s.mirror(Mirror.FRONT_BACK).getValue(SmelterBlock.CELL) == 4, "gespiegelt falsch");
            h.setBlock(SmelterShape.at(P.east(2), Direction.NORTH, 4), Blocks.AIR);
            int left = 0;
            for (int i = 1; i <= 8; i++) {
                BlockState n = h.getBlockState(SmelterShape.at(P.east(2), Direction.NORTH, i));
                if (n.getBlock() instanceof SmelterBlock && n.getValue(SmelterBlock.CELL) != 0) left++;
            }
            h.assertTrue(left == 0 && de.marcel1853.crazypc.gametest.PortTests.be(h, port, SmelterPort.class).core() == null, "nicht zerfallen: " + left);
            h.assertTrue(cells(h, P, Direction.NORTH) == 8, "Nachbarofen zerfällt mit");
            h.setBlock(SmelterShape.at(P.east(2), Direction.NORTH, 4), block("wall", 2));           // falsche Stufe
        });
        h.runAfterDelay(26, () -> {
            h.assertTrue(cells(h, P.east(2), Direction.NORTH) == 0, "nimmt eine Wand der falschen Stufe");
            h.setBlock(SmelterShape.at(P.east(2), Direction.NORTH, 4), block("wall", 1));
        });
        h.runAfterDelay(40, () -> {
            h.assertTrue(cells(h, P.east(2), Direction.NORTH) == 8 && de.marcel1853.crazypc.gametest.PortTests.be(h, SmelterShape.at(P.east(2), Direction.NORTH, 7), SmelterPort.class).core() != null, "baut sich nicht wieder zusammen");
            h.succeed();
        });
    }

    /** Ein Stück Kohle reicht für acht Stücke in zwei Reihen; vier Brennstoff-Upgrades machen daraus 20. Lava gibt den Eimer zurück. */
    static void kohle(GameTestHelper h) {
        SmelterBlockEntity a = build(h, P, Direction.NORTH, 1, 1, 0), b = build(h, P.east(3), Direction.NORTH, 1, 2, 0), c = build(h, P.south(4), Direction.NORTH, 1, 2, 0);
        int fuel = a.tier().fuelSlot();
        for (SmelterBlockEntity be : new SmelterBlockEntity[]{a, b}) {
            upgrade(be, MachineUpgrade.SPEED, 4);
            be.setItem(0, new ItemStack(Items.RAW_IRON, 30));
            be.setItem(fuel, new ItemStack(Items.COAL));
        }
        upgrade(b, MachineUpgrade.FUEL, 4);
        c.setItem(fuel, new ItemStack(Items.LAVA_BUCKET));
        h.assertTrue(!a.canPlaceItem(0, new ItemStack(ModResources.MATERIALS.get("titanium_dust").get())) && a.canPlaceItem(fuel, new ItemStack(Items.OAK_LOG))
                && !a.canPlaceItemThroughFace(fuel, new ItemStack(Items.OAK_LOG), Direction.UP) && a.canPlaceItemThroughFace(0, new ItemStack(Items.OAK_LOG), Direction.UP), "Annahme falsch");
        h.runAfterDelay(30, () -> {
            h.assertTrue(a.status() == SmelterStatus.WORKING && h.getBlockState(P.above()).getValue(SmelterBlock.ON), "brennt nicht: " + content(a));
            h.assertTrue(c.status() == SmelterStatus.IDLE && c.getItem(fuel).is(Items.LAVA_BUCKET), "verbrennt ohne Arbeit Brennstoff");
            c.setItem(0, new ItemStack(Items.RAW_COPPER));
        });
        h.runAfterDelay(360, () -> {
            h.assertTrue(made(a, Items.IRON_INGOT) == 8 && a.status() == SmelterStatus.NO_FUEL && a.getItem(1).getCount() == 4, "ein Stück Kohle: " + content(a));
            h.assertTrue(!h.getBlockState(P.above()).getValue(SmelterBlock.ON), "leuchtet ohne Feuer");
            h.assertTrue(made(c, Items.COPPER_INGOT) == 1 && c.getItem(fuel).is(Items.BUCKET) && c.canTakeItemThroughFace(fuel, c.getItem(fuel), Direction.DOWN), "Eimer fehlt: " + content(c));
        });
        h.runAfterDelay(740, () -> {
            h.assertTrue(made(b, Items.IRON_INGOT) == 20, "Brennstoff-Upgrade: " + content(b));
            h.succeed();
        });
    }

    /** „Verteilen“ legt nichts vor einen fremden Ausgang und holt dort Steckengebliebenes wieder ab; bei vollem Ausgang geht es nebenan weiter. */
    static void verteilen(GameTestHelper h) {
        SmelterBlockEntity a = build(h, P, Direction.NORTH, 2, 1, 7), b = build(h, P.east(3), Direction.NORTH, 2, 1, 7);
        a.setItem(1, new ItemStack(Items.IRON_INGOT, 5));
        a.setItem(5, new ItemStack(Items.IRON_INGOT, 64));
        a.setItem(4, new ItemStack(Items.RAW_GOLD, 3));
        a.setItem(6, new ItemStack(Items.RAW_GOLD, 20));
        a.setItem(0, new ItemStack(Items.RAW_IRON, 9));
        b.setItem(0, new ItemStack(Items.RAW_GOLD, 7));
        for (int i = 1; i < 8; i += 2) b.setItem(i, new ItemStack(Items.IRON_INGOT));
        h.runAfterDelay(15, () -> {
            h.assertTrue(a.getItem(0).getCount() == 9 && a.getItem(0).is(Items.RAW_IRON) && a.getItem(4).isEmpty(), "Eisen verschoben: " + content(a));
            h.assertTrue(a.getItem(2).is(Items.RAW_GOLD) && a.getItem(2).getCount() + a.getItem(6).getCount() == 23 && Math.abs(a.getItem(2).getCount() - a.getItem(6).getCount()) == 1, "Gold: " + content(a));
            h.assertTrue(b.getItem(0).getCount() == 7 && b.getItem(2).isEmpty(), "ohne freien Ausgang: " + content(b));
            h.succeed();
        });
    }

    /** Erst heizen, dann schmelzen, auch Titan; ohne Strom steht er, Dämmung heizt dreimal so schnell. */
    static void strom(GameTestHelper h) {
        SmelterBlockEntity a = build(h, P, Direction.NORTH, 2, 1, 7), b = build(h, P.east(3), Direction.NORTH, 3, 1, 7), c = build(h, P.south(4), Direction.NORTH, 2, 1, 7);
        a.energy.set(SmelterTier.CAPACITY);
        b.energy.set(SmelterTier.CAPACITY);
        a.setHot();
        upgrade(b, MachineUpgrade.INSULATION, 4);
        a.setItem(0, new ItemStack(Items.RAW_IRON, 3));
        a.setItem(2, new ItemStack(ModResources.MATERIALS.get("titanium_dust").get()));
        b.setItem(0, new ItemStack(Items.RAW_GOLD, 6));
        c.setItem(0, new ItemStack(Items.RAW_GOLD, 6));
        int[] start = {0};
        h.runAfterDelay(60, () -> {
            h.assertTrue(b.status() == SmelterStatus.HEATING && made(b, Items.GOLD_INGOT) == 0 && b.temperature() > 200 && b.using() == 150, "heizt nicht: " + content(b));
            h.assertTrue(c.status() == SmelterStatus.NO_POWER && c.temperature() == 20, "ohne Strom: " + content(c));
            b.energy.set(SmelterTier.CAPACITY);
        });
        h.runAfterDelay(130, () -> h.assertTrue(made(a, Items.IRON_INGOT) == 3 && made(a, ModResources.MATERIALS.get("titanium_ingot").get()) == 0, "Eisen: " + content(a)));
        h.runAfterDelay(200, () -> {
            start[0] = SmelterTier.CAPACITY - b.energy.getAmountAsInt();
            b.energy.set(SmelterTier.CAPACITY);
        });
        h.runAfterDelay(230, () -> h.assertTrue(made(a, ModResources.MATERIALS.get("titanium_ingot").get()) == 1 && a.temperature() > 1200 && a.status() == SmelterStatus.IDLE, "Titan: " + content(a)));
        h.runAfterDelay(360, () -> {
            // 267 Ticks heizen mit 150 FE, danach 60 Ticks lang sechs Reihen mit je 30 FE
            h.assertTrue(made(b, Items.GOLD_INGOT) == 6, "sechs Reihen: " + content(b));
            int used = start[0] + SmelterTier.CAPACITY - b.energy.getAmountAsInt();
            h.assertTrue(used > 200 * 150 && used < 220 * 150 + 62 * 180, "Verbrauch " + used + ": " + content(b));
            h.succeed();
        });
    }

    /** Ein Bündel am Anschluss: Strom, Kiste hinein, Redstone hält an, der Computer liest mit und der Mini-PC holt fertige Barren. */
    static void leitungen(GameTestHelper h) {
        int net = 5;
        BlockPos first = new BlockPos(3, 1, 1), port = SmelterShape.at(first, Direction.NORTH, 5), a = port.south(), b = a.south(), chest = b.west(), pc = b.east();
        SmelterBlockEntity be = build(h, first, Direction.NORTH, 2, 1, 5);
        be.setHot();
        upgrade(be, MachineUpgrade.SPEED, 4);
        h.setBlock(chest, Blocks.CHEST);
        ChestBlockEntity box = de.marcel1853.crazypc.gametest.PortTests.be(h, chest, ChestBlockEntity.class);
        box.setItem(0, new ItemStack(Items.RAW_IRON, 8));
        ComputerBlockEntity computer = TestRig.computer(h, pc, 9861);
        TestRig.power(h, pc);
        h.setBlock(b.below(), ModBlocks.CREATIVE_ENERGY.get());
        ConduitBlockEntity near = ConduitTests.line(h, a, ConduitTypes.ITEMS, ConduitTypes.POWER, ConduitTypes.REDSTONE, net);
        ConduitBlockEntity far = ConduitTests.line(h, b, ConduitTypes.ITEMS, ConduitTypes.POWER, ConduitTypes.REDSTONE, net);
        far.setBlocked(ConduitTypes.ITEMS, Direction.WEST, 0);
        near.editSettings(ConduitTypes.ITEMS, Direction.NORTH).items.set(ConnectorSettings.COMPUTER, new ItemStack(ModItems.PIPE_COMPUTER.get()));
        far.editSettings(ConduitTypes.ITEMS, Direction.WEST).items.set(ConnectorSettings.COMPUTER, new ItemStack(ModItems.PIPE_COMPUTER.get()));
        near.setBlocked(ConduitTypes.ITEMS, Direction.NORTH, 0);
        near.settingsChanged();
        far.settingsChanged();
        String want = LuaLibrary.tables().get("@smelter").stream().map(e -> "[\"" + e.name() + "\"] = true").collect(Collectors.joining(", "));
        TestRig.script(h, 9861, "local list = {" + want + "}\n" + """
                local o, pipe
                for i = 1, 40 do o, pipe = peripheral.find("smelter"), peripheral.find("item_pipe") if o and pipe and #pipe.getPlaces() == 2 then break end sleep(0.1) end
                check("Befehle", function() for n in pairs(list) do assert(o[n], "gibt es nicht: " .. n) end for n in pairs(o) do assert(list[n], "fehlt: " .. n) end end)
                check("Werte", function()
                  assert(o.getTier() == 2 and o.getMaxTemperature() == 1300 and o.getTemperature() > 1000, "Stufe oder Hitze " .. o.getTemperature())
                  assert(#o.getRows() == 4 and o.getUpgrades().speed == 4 and o.getEnergy() > 0, "Reihen")
                end)
                local kiste, ofen
                check("Plätze", function() for _, p in ipairs(pipe.getPlaces()) do if p.block:find("chest") then kiste = p.name else ofen = p.name end end assert(kiste and ofen, "Mini-PC sieht den Ofen nicht") end)
                check("Redstone", function()
                  assert(o.getRedstoneMode() == "stop" and o.getStatus() == "redstone", o.getStatus())
                  o.setRedstoneMode("start") sleep(0.2) assert(o.getStatus() == "idle", o.getStatus())
                  assert(not pcall(o.setRedstoneMode, "quatsch"))
                end)
                check("Hinein und heraus", function()
                  assert(pipe.move(kiste, ofen, "minecraft:raw_iron") == 8, "nichts bewegt") sleep(0.2)
                  assert(o.isRunning() and o.getRows()[4].input.count == 2 and o.getEnergyUsage() > 0, "läuft nicht: " .. o.getStatus())
                  repeat local e = {os.pullEvent("smelter")} until e[2] == "idle" and e[3] == peripheral.getName(o)
                  assert(o.getRows()[1].output.name == "minecraft:iron_ingot", "kein Eisen")
                  assert(pipe.move(ofen, kiste, "minecraft:iron_ingot") == 8, "Barren bleiben drin")
                end)
                check("Schalter", function() o.setEnabled(false) sleep(0.2) assert(o.getStatus() == "off" and not o.isEnabled()) end)
                """);
        h.setBlock(b.south(), Blocks.REDSTONE_BLOCK);
        h.runAfterDelay(25, () -> CrazyGameTests.bootLater(h, computer));
        TestRig.succeedWhenScriptPassed(h, 9861, computer);
    }

    /** Umschalt-Klick in Reihen, Brennstoff und Upgrades; Knöpfe; beim Herausnehmen gibt es Erfahrung. */
    static void fenster(GameTestHelper h) {
        SmelterBlockEntity be = build(h, P, Direction.NORTH, 1, 1, 0);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setPos(net.minecraft.world.phys.Vec3.atCenterOf(h.absolutePos(P.north(2))));
        h.runAfterDelay(12, () -> {
            SmelterMenu menu = (SmelterMenu) be.createMenu(1, p.getInventory(), p);
            p.containerMenu = menu;
            int inv = be.getContainerSize(), fuel = be.tier().fuelSlot();
            p.getInventory().setItem(9, new ItemStack(Items.RAW_GOLD, 2));
            p.getInventory().setItem(10, new ItemStack(Items.COAL, 5));
            p.getInventory().setItem(11, new ItemStack(ModItems.MACHINE_UPGRADES.get(MachineUpgrade.SPEED).get(), 6));
            for (int i = 0; i < 3; i++) menu.quickMoveStack(p, inv + i);
            h.assertTrue(be.getItem(0).is(Items.RAW_GOLD) && be.getItem(fuel).is(Items.COAL) && be.getItem(fuel).getCount() == 5
                    && be.getItem(be.tier().upgradeSlot(MachineUpgrade.SPEED)).getCount() == 4 && p.getInventory().getItem(11).getCount() == 2, "Umschalt-Klick: " + content(be));
            h.assertTrue(menu.split() && menu.enabled() && menu.stillValid(p), "Anfangswerte");
            menu.clickMenuButton(p, SmelterMenu.POWER);
            h.assertTrue(!menu.enabled(), "Knopf schaltet nicht aus");
        });
        h.runAfterDelay(20, () -> {
            h.assertTrue(be.status() == SmelterStatus.OFF, "läuft trotz Aus: " + content(be));
            p.containerMenu.clickMenuButton(p, SmelterMenu.POWER);
        });
        h.runAfterDelay(100, () -> {
            h.assertTrue(made(be, Items.GOLD_INGOT) == 2 && be.getItem(1).getCount() == 1, "nicht verteilt geschmolzen: " + content(be));
            p.containerMenu.quickMoveStack(p, 1);
            p.containerMenu.quickMoveStack(p, 3);
            h.assertTrue(p.getInventory().countItem(Items.GOLD_INGOT) == 2 && made(be, Items.GOLD_INGOT) == 0, "Barren nicht herausgeholt");
            h.assertTrue(!h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, p.getBoundingBox().inflate(3)).isEmpty(), "keine Erfahrung");
            h.setBlock(SmelterShape.at(P, Direction.NORTH, 8), Blocks.AIR);
            h.assertTrue(!p.containerMenu.stillValid(p), "Fenster bleibt ohne Ofen offen");
            h.succeed();
        });
    }
}
