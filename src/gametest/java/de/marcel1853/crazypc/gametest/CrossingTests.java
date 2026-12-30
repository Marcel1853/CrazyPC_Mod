package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.rail.RailCrossing;
import de.marcel1853.crazypc.rail.RailCrossingArmBlock;
import de.marcel1853.crazypc.station.StationBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Spieltests: Bahnübergang mit Sensorschiene und mit Programm. */
final class CrossingTests {
    private CrossingTests() {
    }

    private static void check(GameTestHelper h, boolean ok, String text) {
        if (!ok) throw h.assertionException(Component.literal(text));
    }

    /** Wie viele der sechs Blöcke neben der Schranke sind gesperrt? */
    private static int bars(GameTestHelper h, BlockPos at) {
        int n = 0;
        for (int i = 1; i <= 6; i++) if (h.getBlockState(at.east(i)).is(ModBlocks.RAIL_CROSSING_ARM.get())) n++;
        return n;
    }

    /** Ohne Computer: Lore auf der Sensorschiene schließt, erst mit Warnung; Fremdes bleibt stehen, nichts bleibt zurück. */
    static void redstone(GameTestHelper h) {
        BlockPos at = new BlockPos(1, 1, 4), rail = at.south();
        BlockState crossing = ModBlocks.RAIL_CROSSING.get().defaultBlockState().setValue(StationBlock.FACING, Direction.NORTH);
        RailTests.rail(h, rail.getX(), rail.getZ(), Blocks.DETECTOR_RAIL.defaultBlockState());
        h.setBlock(at, crossing);
        h.setBlock(at.east(2), Blocks.STONE);
        AbstractMinecart[] c = {null};
        h.startSequence()
                .thenExecuteAfter(100, () -> {
                    check(h, bars(h, at) == 0 && !h.getBlockState(at).getValue(StationBlock.ON), "schließt von allein");
                    c[0] = RailTests.cart(h, rail.getX() + 0.5, rail.getZ() + 0.5, 0, 0);
                })
                .thenWaitUntil(() -> check(h, h.getBlockState(at).getValue(StationBlock.ON), "hört nicht auf Redstone"))
                .thenExecuteAfter(40, () -> check(h, bars(h, at) == 0, "sperrt schon während der Warnung"))
                .thenWaitUntil(() -> check(h, bars(h, at) == 2, "Sperre fehlt: " + bars(h, at)))
                .thenExecute(() -> {
                    BlockPos p = h.absolutePos(at.east());
                    BlockState s = h.getBlockState(at.east());
                    check(h, s.getCollisionShape(h.getLevel(), p).max(Direction.Axis.Y) == 1.5 && s.getShape(h.getLevel(), p).isEmpty(), "hält nicht auf oder ist anklickbar");
                    check(h, h.getBlockState(at.east(2)).is(Blocks.STONE), "Stein überschrieben");
                    c[0].discard();
                })
                .thenWaitUntil(() -> check(h, bars(h, at) == 0, "öffnet nicht"))
                .thenExecuteAfter(60, () -> {
                    // wie in der Ausstellung: Hebel auf einem Stein neben der Schranke
                    h.setBlock(rail, Blocks.SMOOTH_STONE);
                    h.setBlock(rail.above(), Blocks.LEVER.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR));
                    h.pullLever(rail.above());
                })
                .thenWaitUntil(() -> check(h, bars(h, at) == 2, "schließt kein zweites Mal"))
                .thenExecute(() -> h.setBlock(at, Blocks.AIR))
                .thenExecuteAfter(1, () -> check(h, bars(h, at) == 0, "Sperre bleibt nach dem Abbauen stehen"))
                // verwaistes Stück räumt sich selbst weg
                .thenExecute(() -> {
                    h.setBlock(at.east(), ModBlocks.RAIL_CROSSING_ARM.get().defaultBlockState().setValue(RailCrossingArmBlock.FACING, Direction.EAST));
                    BlockPos p = h.absolutePos(at.east());
                    h.getLevel().getBlockState(p).randomTick(h.getLevel(), p, h.getLevel().getRandom());
                    check(h, bars(h, at) == 0, "verwaistes Stück bleibt");
                })
                .thenSucceed();
    }

    /** Befehle, Ereignis und Länge im geschlossenen Zustand; ein Redstone-Signal gewinnt. */
    static void programm(GameTestHelper h) {
        BlockPos pc = new BlockPos(4, 1, 4), at = pc.above();
        h.setBlock(at, ModBlocks.RAIL_CROSSING.get().defaultBlockState().setValue(StationBlock.FACING, Direction.NORTH));
        ComputerBlockEntity be = TestRig.computer(h, pc, 9800);
        TestRig.power(h, pc);
        TestRig.script(h, 9800, """
                local s = peripheral.find("rail_crossing")
                check("Schließen", function()
                  assert(not s.isClosed() and s.getLength() == 3, "Anfang")
                  s.close() assert(s.isClosed() and not s.isDown(), "sofort unten")
                  local _, zu, dev = os.pullEvent("rail_crossing") assert(zu == true and dev and s.isDown(), "Ereignis unten")
                end)
                check("Länge", function()
                  assert(s.setLength(1) == 1 and s.setLength(99) == 6 and s.setLength(2) == 2, "Grenzen") sleep(0.5) assert(s.isDown(), "geht hoch")
                  s.setBell(false)
                end)
                check("Öffnen", function()
                  assert(s.open() == true and not s.isClosed(), "offen")
                  local _, zu = os.pullEvent("rail_crossing") assert(zu == false, "Ereignis auf")
                end)
                check("Redstone gewinnt", function()
                  redstone.setOutput("top", true) sleep(0.2) assert(s.isClosed() and s.open() == false, "Redstone")
                  redstone.setOutput("top", false) sleep(0.2) assert(not s.isClosed(), "bleibt zu")
                end)
                """);
        CrazyGameTests.bootLater(h, be);
        TestRig.succeedWhenScriptPassed(h, 9800, be);
    }

    /** Zählprogramm aus dem Wiki: zwei Wagen kommen, die Schranke öffnet erst, wenn auch der zweite durch ist. */
    static void zaehlen(GameTestHelper h) {
        BlockPos pc = new BlockPos(4, 1, 4), at = pc.above();
        RailTests.rail(h, 3, 4, ModBlocks.RAIL_SENSOR.get().defaultBlockState());
        RailTests.rail(h, 5, 4, ModBlocks.RAIL_SENSOR.get().defaultBlockState());
        h.setBlock(at, ModBlocks.RAIL_CROSSING.get().defaultBlockState());
        ComputerBlockEntity be = TestRig.computer(h, pc, 9802);
        TestRig.power(h, pc);
        TestRig.script(h, 9802, """
                local schranke = peripheral.find("rail_crossing")
                local a, b = peripheral.find("rail_sensor")
                a.resetCount()
                b.resetCount()
                schranke.setLength(5)
                while true do
                  os.pullEvent("rail_cart")
                  if a.getCount() ~= b.getCount() then
                    schranke.close()
                  else
                    schranke.open()
                  end
                end
                """);
        CrazyGameTests.bootLater(h, be);
        h.startSequence()
                .thenWaitUntil(() -> check(h, h.getBlockEntity(at, RailCrossing.class).length() == 5, "Programm läuft nicht"))
                .thenExecuteAfter(5, () -> pass(h, 3.5))
                .thenWaitUntil(() -> check(h, closed(h, at), "schließt nicht"))
                .thenExecuteAfter(10, () -> pass(h, 3.5))
                .thenExecuteAfter(20, () -> pass(h, 5.5))
                .thenExecuteAfter(20, () -> {
                    check(h, closed(h, at), "öffnet nach dem ersten Wagen");
                    pass(h, 5.5);
                })
                .thenWaitUntil(() -> check(h, !closed(h, at), "öffnet nicht"))
                .thenSucceed();
    }

    private static boolean closed(GameTestHelper h, BlockPos at) {
        return h.getBlockState(at).getValue(StationBlock.ON);
    }

    /** Eine Lore steht kurz auf dem Melder. */
    private static void pass(GameTestHelper h, double x) {
        AbstractMinecart c = RailTests.cart(h, x, 4.5, 0, 0);
        h.runAfterDelay(5, c::discard);
    }
}
