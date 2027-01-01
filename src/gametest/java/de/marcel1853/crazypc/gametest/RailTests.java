package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.client.os.LuaLibrary;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.rail.RailSwitchBlock;
import de.marcel1853.crazypc.station.StationBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.stream.Collectors;

/** Spieltests: Weiche, Gleismelder und Signal mit echten Loren. */
final class RailTests {
    private RailTests() {
    }

    static void rail(GameTestHelper h, int x, int z, BlockState state) {
        h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        h.setBlock(new BlockPos(x, 1, z), state);
    }

    private static BlockState rail(RailShape shape) {
        return Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, shape);
    }

    static AbstractMinecart cart(GameTestHelper h, double x, double z, double vx, double vz) {
        AbstractMinecart c = h.spawn(EntityType.MINECART, new Vec3(x, 1.0625, z));
        c.setDeltaMovement(vx, 0, vz);
        return c;
    }

    private static Vec3 at(GameTestHelper h, AbstractMinecart c) {
        return h.relativeVec(c.position());
    }

    private static void check(GameTestHelper h, boolean ok, String text) {
        if (!ok) throw new net.minecraft.gametest.framework.GameTestAssertException(text);
    }

    private static void stelle(GameTestHelper h, BlockPos sw, boolean branch) {
        ((de.marcel1853.crazypc.rail.RailSwitch) h.getLevel().getBlockEntity(h.absolutePos(sw))).want(branch);
    }

    /** Geradeaus, Abzweig, von hinten durch die falsch stehende Weiche und die Verriegelung. */
    static void weiche(GameTestHelper h) {
        BlockPos sw = new BlockPos(3, 1, 4);
        for (int z : new int[]{7, 6, 5, 3, 2, 1, 0}) rail(h, 3, z, rail(RailShape.NORTH_SOUTH));
        for (int x = 4; x < 8; x++) rail(h, x, 4, rail(RailShape.EAST_WEST));
        rail(h, 3, 4, ModBlocks.RAIL_SWITCH.get().defaultBlockState().setValue(RailSwitchBlock.FACING, Direction.NORTH));
        AbstractMinecart[] c = {null};
        h.startSequence()
                .thenExecute(() -> c[0] = cart(h, 3.5, 6.5, 0, -0.4))
                .thenWaitUntil(() -> check(h, at(h, c[0]).z < 3 && Math.abs(at(h, c[0]).x - 3.5) < 0.1, "geradeaus: " + at(h, c[0])))
                .thenExecute(() -> {
                    c[0].discard();
                    stelle(h, sw, true);
                    check(h, h.getBlockState(sw).getValue(RailSwitchBlock.BRANCH), "stellt nicht um");
                    c[0] = cart(h, 3.5, 6.5, 0, -0.4);
                })
                .thenWaitUntil(() -> check(h, at(h, c[0]).x > 5 && Math.abs(at(h, c[0]).z - 4.5) < 0.1, "Abzweig: " + at(h, c[0])))
                .thenExecute(() -> {
                    c[0].discard();
                    stelle(h, sw, false);
                    check(h, !h.getBlockState(sw).getValue(RailSwitchBlock.BRANCH), "stellt nicht zurück");
                    c[0] = cart(h, 6.5, 4.5, -0.4, 0);
                })
                .thenWaitUntil(() -> check(h, at(h, c[0]).z > 5.2 && Math.abs(at(h, c[0]).x - 3.5) < 0.1, "von hinten: " + at(h, c[0])))
                .thenExecute(() -> {
                    c[0].discard();
                    c[0] = cart(h, 3.5, 4.5, 0, 0);
                    stelle(h, sw, true);
                })
                .thenExecuteAfter(12, () -> {
                    check(h, !h.getBlockState(sw).getValue(RailSwitchBlock.BRANCH), "unter der Lore umgestellt");
                    c[0].discard();
                })
                .thenWaitUntil(() -> check(h, h.getBlockState(sw).getValue(RailSwitchBlock.BRANCH), "stellt sich danach nicht um"))
                .thenSucceed();
    }

    /** Signal ist nur Anzeige und misst den Abschnitt; die Halteschiene hält genau in der Mitte und schickt in beide Richtungen los. */
    static void signal(GameTestHelper h) {
        BlockPos pc = new BlockPos(4, 1, 4);
        for (int z = 0; z < 8; z++) rail(h, 3, z, z == 4 ? ModBlocks.RAIL_STOP.get().defaultBlockState() : rail(RailShape.NORTH_SOUTH));
        ComputerBlockEntity be = TestRig.computer(h, pc, 9931);
        TestRig.power(h, pc);
        h.setBlock(pc.south(), ModBlocks.RAIL_SIGNAL.get().defaultBlockState().setValue(StationBlock.FACING, Direction.SOUTH));
        TestRig.script(h, 9931, """
                local halt, si = peripheral.find("rail_stop"), peripheral.find("rail_signal")
                local function lore(datei) local f = fs.open(datei, "w") f.write("ja") f.close() end
                check("Rotes Signal hält nicht", function()
                  si.setGreen(false) assert(not halt.isStopping() and not halt.send(), "Anfang") lore("a.txt")
                  while not si.isOccupied() do sleep(0.1) end while si.isOccupied() do sleep(0.1) end
                end)
                check("Halten", function()
                  halt.stop() lore("b.txt")
                  local _, id, name, dev = os.pullEvent("rail_stopped")
                  assert(name == "Kohle" and dev and halt.isWaiting() and halt.getCart().id == id, "Ereignis")
                  sleep(1) assert(halt.isWaiting() and si.isOccupied(), "wartet nicht") assert(not pcall(halt.send, "east"), "quer") lore("c.txt") sleep(0.5)
                  assert(halt.send() and halt.isStopping(), "Abfahrt") while si.isOccupied() do sleep(0.1) end
                end)
                check("Zurück", function()
                  lore("d.txt") os.pullEvent("rail_stopped") assert(halt.send("south") and not halt.isWaiting(), "zurück")
                end)
                """);
        for (String f : List.of("a", "b", "c", "d")) try {
            java.nio.file.Files.deleteIfExists(TestRig.driveDir(h, 9931).resolve(f + ".txt"));
        } catch (java.io.IOException e) {
            throw new net.minecraft.gametest.framework.GameTestAssertException("Laufwerk: " + e);
        }
        AbstractMinecart[] c = {null};
        java.util.Set<String> done = new java.util.HashSet<>();
        h.onEachTick(() -> {
            for (String f : List.of("a", "b", "c", "d")) {
                if (done.contains(f) || TestRig.readFile(h, 9931, f + ".txt") == null) continue;
                done.add(f);
                if (f.equals("c")) {
                    check(h, at(h, c[0]).distanceToSqr(3.5, at(h, c[0]).y, 4.5) < 1.0e-4, "nicht in der Mitte: " + at(h, c[0]));
                    continue;
                }
                if (c[0] != null) c[0].discard();
                c[0] = cart(h, 3.5, 7.2, 0, f.equals("d") ? -0.15 : -0.4);
                c[0].setCustomName(Component.literal("Kohle"));
            }
            if (done.contains("c") && !done.contains("d") && at(h, c[0]).z < 0.8) c[0].discard();
            if (done.contains("a") && !done.contains("b") && at(h, c[0]).z < 0.8) c[0].discard();
        });
        CrazyGameTests.bootLater(h, be);
        TestRig.succeedWhenScriptPassed(h, 9931, be);
    }

    /** Alle Befehle stehen im Nachschlagewerk, dazu Ereignisse einer benannten Lore. */
    static void melder(GameTestHelper h) {
        BlockPos pc = new BlockPos(4, 1, 4);
        for (int z = 0; z < 8; z++) rail(h, 3, z, z == 4 ? ModBlocks.RAIL_SENSOR.get().defaultBlockState() : rail(RailShape.NORTH_SOUTH));
        rail(h, 5, 4, ModBlocks.RAIL_SWITCH.get().defaultBlockState());
        ComputerBlockEntity be = TestRig.computer(h, pc, 9927);
        TestRig.power(h, pc);
        h.setBlock(pc.north(), ModBlocks.RAIL_SIGNAL.get().defaultBlockState().setValue(StationBlock.FACING, Direction.SOUTH));
        h.setBlock(pc.above(), ModBlocks.RAIL_CROSSING.get().defaultBlockState());
        rail(h, 4, 5, ModBlocks.RAIL_STOP.get().defaultBlockState());
        String want = List.of("rail_switch", "rail_sensor", "rail_stop", "rail_signal", "rail_crossing").stream().map(t -> t + " = {" + LuaLibrary.tables().get("@" + t).stream()
                .map(e -> "[\"" + e.name() + "\"] = true").collect(Collectors.joining(", ")) + "}").collect(Collectors.joining(",\n"));
        TestRig.script(h, 9927, "local want = {" + want + "}\n" + """
                for t, list in pairs(want) do
                  check(t, function()
                    local d = assert(peripheral.find(t), "nicht gefunden")
                    for n in pairs(list) do assert(d[n], "gibt es nicht: " .. n) end
                    for n in pairs(d) do assert(list[n], "fehlt im Nachschlagewerk: " .. n) end
                  end)
                end
                local sw, se, si = peripheral.find("rail_switch"), peripheral.find("rail_sensor"), peripheral.find("rail_signal")
                check("Weiche", function()
                  assert(sw.isBranch() == false and sw.isOccupied() == false, "Anfang")
                  assert(sw.setBranch(true) == true and sw.isBranch(), "Abzweig") assert(sw.toggle() and not sw.isBranch(), "zurück")
                end)
                check("Signal", function()
                  assert(si.getLength() == 3, "Länge " .. tostring(si.getLength())) assert(not si.isGreen() and not si.isOccupied(), "Anfang")
                  si.setGreen(true) assert(si.isGreen(), "grün") si.setGreen(false) assert(not si.isGreen(), "rot")
                end)
                check("Lore", function()
                  local f = fs.open("bereit.txt", "w") f.write("ja") f.close()
                  local _, id, name, kind, dir, speed, dev = os.pullEvent("rail_cart")
                  assert(name == "Kohle" and kind == "minecart" and dir == "north" and speed > 0 and dev, table.concat({name, kind, dir, speed}, " "))
                  local _, id2 = os.pullEvent("rail_cart_left") assert(id == id2, "andere Lore")
                  assert(se.getCount() == 1 and not se.isOccupied() and #se.getCarts() == 0, "Zähler") se.resetCount() assert(se.getCount() == 0, "Rücksetzen")
                end)
                """);
        try {
            java.nio.file.Files.deleteIfExists(TestRig.driveDir(h, 9927).resolve("bereit.txt"));
        } catch (java.io.IOException e) {
            throw new net.minecraft.gametest.framework.GameTestAssertException("Laufwerk: " + e);
        }
        boolean[] sent = {false};
        h.onEachTick(() -> {
            if (sent[0] || TestRig.readFile(h, 9927, "bereit.txt") == null) return;
            sent[0] = true;
            cart(h, 3.5, 6.5, 0, -0.4).setCustomName(Component.literal("Kohle"));
        });
        CrazyGameTests.bootLater(h, be);
        TestRig.succeedWhenScriptPassed(h, 9927, be);
    }
}
