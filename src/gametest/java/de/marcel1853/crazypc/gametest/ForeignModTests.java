package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.port.Capabilities;
import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.conduit.ConduitBlockEntity;
import de.marcel1853.crazypc.conduit.ConduitGeometry;
import de.marcel1853.crazypc.conduit.ConduitTypes;
import de.marcel1853.crazypc.port.ItemResource;
import de.marcel1853.crazypc.port.ResourceHandler;
import de.marcel1853.crazypc.port.ResourceHandlerUtil;
import de.marcel1853.crazypc.port.Transaction;
import de.marcel1853.crazypc.world.BlockPeripheral;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Spieltests mit echten anderen Mods. Sie prüfen nur etwas, wenn Mods in run-gametest/mods liegen. */
final class ForeignModTests {
    private ForeignModTests() {
    }

    private static final BlockPos PC = new BlockPos(3, 1, 3);

    /** Jeden Geräteblock jeder anderen Mod hinstellen, von allen Seiten auslesen, Items hinein- und wieder herausbewegen. */
    static void alleBloecke(GameTestHelper h) {
        BlockPos pos = new BlockPos(3, 1, 3);
        List<String> bad = new ArrayList<>(), report = new ArrayList<>();
        Map<String, int[]> count = new TreeMap<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
            if (!(block instanceof EntityBlock) || id.getNamespace().equals("minecraft") || id.getNamespace().equals("crazypc")) continue;
            int[] n = count.computeIfAbsent(id.getNamespace(), k -> new int[4]);
            try {
                h.setBlock(pos, block);
            } catch (Throwable t) {
                report.add(id + " lässt sich nicht hinstellen (Fehler der anderen Mod): " + t);
                continue;
            }
            try {
                if (!h.getBlockState(pos).is(block)) continue;
                n[0]++;
                String line = read(h, h.absolutePos(pos), n);
                if (!line.isEmpty()) report.add(id + line);
            } catch (Throwable t) {
                bad.add(id + ": " + t);
            }
            try {
                h.setBlock(pos, Blocks.AIR);
            } catch (Throwable t) {
                report.add(id + " lässt sich nicht gleich wieder abbauen (Fehler der anderen Mod): " + t);
            }
        }
        count.forEach((mod, n) -> report.add(mod + ": " + n[0] + " Blöcke, " + n[1] + " Lager, " + n[2] + " Tanks, " + n[3] + " mit Strom"));
        report.addAll(bad);
        try {
            if (!count.isEmpty()) Files.write(Path.of("fremde-mods.txt"), report);
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        h.assertTrue(bad.isEmpty(), bad.size() + " Blöcke machen Ärger: " + bad);
        h.succeed();
    }

    private static String read(GameTestHelper h, BlockPos at, int[] n) {
        StringBuilder out = new StringBuilder();
        for (Direction d : Direction.values()) {
            BlockPeripheral p = BlockPeripheral.at(h.getLevel(), at, d, false);
            if (p == null) continue;
            List<String> types = p.extraTypes();
            if (out.isEmpty()) {
                out.append(' ').append(types);
                if (types.contains(BlockPeripheral.INVENTORY)) n[1]++;
                if (types.contains(BlockPeripheral.FLUID)) n[2]++;
                if (types.contains(BlockPeripheral.ENERGY)) n[3]++;
            }
            if (types.contains(BlockPeripheral.INVENTORY)) out.append(' ').append(d.getName().charAt(0)).append(roundTrip(p.items()));
        }
        return out.toString();
    }

    /** 5 Kohle hinein und wieder heraus: Es darf nichts verschwinden und nichts dazukommen. */
    private static String roundTrip(ResourceHandler<ItemResource> items) {
        ItemResource coal = ItemResource.of(Items.COAL);
        long before = amount(items, Items.COAL);
        int in;
        try (Transaction tx = Transaction.openRoot()) {
            in = ResourceHandlerUtil.insertStacking(items, coal, 5, tx);
            tx.commit();
        }
        long mid = amount(items, Items.COAL);
        if (in < 0 || in > 5) throw new IllegalStateException("nimmt " + in + " von 5");
        if (mid - before > in) throw new IllegalStateException("aus " + in + " werden " + (mid - before));
        int back = 0;
        try (Transaction tx = Transaction.openRoot()) {
            for (int i = 0; i < items.size() && back < in; i++) back += items.extract(i, coal, in - back, tx);
            tx.commit();
        }
        if (back > in) throw new IllegalStateException("gibt " + back + " statt " + in + " zurück");
        if (mid - amount(items, Items.COAL) > back) throw new IllegalStateException("beim Herausnehmen verschwindet etwas");
        return "+" + in + "-" + back;
    }

    private static long amount(ResourceHandler<ItemResource> items, Item item) {
        long sum = 0;
        for (int i = 0; i < items.size(); i++) if (items.getResource(i).getItem() == item) sum += items.getAmountAsLong(i);
        return sum;
    }

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id));
    }

    /** Lager anderer Mods am Computer: auslesen, umräumen und mit der Item-Pipe befüllen. */
    static void lager(GameTestHelper h) {
        List<Block> stores = new ArrayList<>();
        for (String id : new String[]{"ironchest:iron_chest", "sophisticatedstorage:barrel", "functionalstorage:oak_1", "enderstorage:ender_chest"}) {
            if (block(id) != Blocks.AIR) stores.add(block(id));
        }
        if (stores.isEmpty()) {
            h.succeed();
            return;
        }
        ComputerBlockEntity be = TestRig.computer(h, PC, 9119);
        TestRig.power(h, PC);
        Direction[] sides = {Direction.WEST, Direction.EAST, Direction.SOUTH, Direction.UP};
        for (int i = 0; i < stores.size(); i++) h.setBlock(PC.relative(sides[i]), stores.get(i));
        h.setBlock(PC.north(), Blocks.CHEST);
        PortTests.be(h, PC.north(), ChestBlockEntity.class).setItem(0, new ItemStack(Items.COBBLESTONE, 40));
        // Zweiter Teil: Pipe von einer Kiste in das Lager der anderen Mod
        BlockPos line = new BlockPos(3, 4, 3);
        h.setBlock(line.west(), Blocks.CHEST);
        h.setBlock(line.east(), stores.getFirst());
        PortTests.be(h, line.west(), ChestBlockEntity.class).setItem(0, new ItemStack(Items.COBBLESTONE, 32));
        ConduitBlockEntity pipe = ConduitTests.line(h, line, ConduitTypes.ITEMS);
        pipe.setBlocked(ConduitTypes.ITEMS, Direction.WEST, ConduitGeometry.NO_INSERT);
        pipe.setBlocked(ConduitTypes.ITEMS, Direction.EAST, ConduitGeometry.NO_EXTRACT);
        TestRig.script(h, 9119, "local anzahl = " + stores.size() + "\n" + """
                local kiste, andere = nil, {}
                for _, n in ipairs(peripheral.getNames()) do
                  if peripheral.getType(n) == "minecraft:chest" then kiste = n
                  elseif peripheral.hasType(n, "inventory") then andere[#andere + 1] = n end
                end
                check("Gefunden", function() assert(kiste and #andere == anzahl, "Lager: " .. #andere) end)
                for _, n in ipairs(andere) do
                  check(peripheral.getType(n), function()
                    local p = peripheral.wrap(n)
                    assert(p.size() > 0, "keine Plätze")
                    assert(p.pullItems(kiste, 1, 7) == 7, "nimmt nichts an")
                    local slot, sum = nil, 0
                    for i, e in pairs(p.list()) do if e.name == "minecraft:cobblestone" then slot = i sum = sum + e.count end end
                    assert(sum == 7, "darin: " .. sum) assert(#p.getItemDetail(slot).displayName > 0)
                    assert(p.pushItems(kiste, slot, 7) == 7, "gibt nichts her")
                    assert(peripheral.wrap(kiste).getItemDetail(1).count == 40, "Summe")
                  end)
                end
                """);
        CrazyGameTests.bootLater(h, be);
        h.succeedWhen(() -> {
            String res = TestRig.readFile(h, 9119, "ergebnis.txt");
            h.assertTrue(res != null && res.contains("FERTIG") && !res.contains("FEHLER"), "Ergebnis: " + res);
            long there = amount(BlockPeripheral.at(h.getLevel(), h.absolutePos(line.east()), Direction.WEST, false).items(), Items.COBBLESTONE);
            int left = PortTests.be(h, line.west(), ChestBlockEntity.class).countItem(Items.COBBLESTONE);
            h.assertTrue(there == 32 && left == 0, "Item-Pipe: " + there + " angekommen, " + left + " übrig");
        });
    }

    private static Block powah(String name) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("powah", name));
    }

    /** Echte Kraftwerke der Mod Powah auslesen und schalten. Läuft nur, wenn Powah in run-gametest/mods liegt. */
    static void powah(GameTestHelper h) {
        if (powah("furnator_starter") == Blocks.AIR) {
            h.succeed();
            return;
        }
        ComputerBlockEntity be = TestRig.computer(h, PC, 9918);
        TestRig.power(h, PC);
        h.setBlock(PC.west(), powah("furnator_starter"));
        h.setBlock(PC.east(), powah("magmator_starter"));
        h.setBlock(PC.south(), powah("thermo_generator_starter"));
        h.setBlock(PC.above(), powah("solar_panel_starter"));
        var fuel = Capabilities.find(h.getLevel(), Capabilities.Item.BLOCK, h.absolutePos(PC.west()), Direction.UP);
        int put = 0;
        if (fuel != null) try (var tx = de.marcel1853.crazypc.port.Transaction.openRoot()) {
            put = ResourceHandlerUtil.insertStacking(fuel, ItemResource.of(Items.COAL), 8, tx);
            tx.commit();
        }
        TestRig.script(h, 9918, "local kohle = " + put + "\n" + """
                check("Gefunden", function()
                  for _, t in ipairs({"powah_furnator", "powah_magmator", "powah_thermo_generator", "powah_solar_generator", "power_plant"}) do assert(peripheral.find(t), t) end
                end)
                local all = {}
                for _, n in ipairs(peripheral.getNames()) do
                  local d = peripheral.wrap(n)
                  if d.getStatus and peripheral.hasType(n, "power_plant") then
                    local t = {} for k, v in pairs(d.getStatus()) do t[#t + 1] = k .. "=" .. tostring(v) end table.sort(t) all[#all + 1] = table.concat({peripheral.getType(n)}, "+") .. ": " .. table.concat(t, " ")
                  end
                end
                out[#out + 1] = table.concat(all, "\\n")
                check("Ofen läuft", function()
                  local f = peripheral.find("powah_furnator") assert(kohle == 8, "Kohle " .. kohle) sleep(1)
                  local s = f.getStatus() assert(s.energy > 0 and s.capacity > 0, "Strom " .. tostring(s.energy)) assert(f.isRunning(), "läuft nicht") assert(s.maxGeneration > 0 and f.getGeneration() == s.maxGeneration and f.getFuel() > 0, "Leistung")
                  local m = peripheral.find("powah_magmator") assert(m.getGeneration() == 0 and m.getFuel() == 0 and not m.isRunning(), "Magmator " .. m.getGeneration() .. " " .. m.getFuel() .. " " .. tostring(m.isRunning()))
                  assert(type(peripheral.find("powah_solar_generator").getGeneration()) == "number", "Solar")
                end)
                check("Ausschalten", function()
                  local f = peripheral.find("powah_furnator") f.setActive(false) sleep(0.5) local a = f.getStatus().energy sleep(1) assert(f.getStatus().energy == a, "läuft weiter")
                  f.setActive(true) sleep(1) assert(f.getStatus().energy > a, "bleibt aus")
                end)
                """);
        CrazyGameTests.bootLater(h, be);
        TestRig.succeedWhenScriptPassed(h, 9918, be);
    }

}
