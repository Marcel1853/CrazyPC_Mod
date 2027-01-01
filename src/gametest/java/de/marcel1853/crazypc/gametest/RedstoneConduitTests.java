package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.conduit.ConduitBlockEntity;
import de.marcel1853.crazypc.conduit.ConduitGeometry;
import de.marcel1853.crazypc.conduit.ConduitMenu;
import de.marcel1853.crazypc.conduit.ConduitTypes;
import de.marcel1853.crazypc.conduit.ConnectorSettings;
import de.marcel1853.crazypc.core.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.RedStoneWireBlock;
import de.marcel1853.crazypc.client.os.LuaLibrary;
import de.marcel1853.crazypc.core.init.ModItems;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.entity.CrafterBlockEntity;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.Vec3;

import java.util.stream.Collectors;

/** Spieltests der Redstone-Leitung: Weiterleiten, Abschalten ohne Hängenbleiben, Richtung, Zusammenspiel im Bündel. */
final class RedstoneConduitTests {
    private RedstoneConduitTests() {
    }

    private static final int R = ConduitTypes.REDSTONE;
    private static final BlockPos A = new BlockPos(1, 1, 2), L1 = new BlockPos(2, 1, 2), L2 = new BlockPos(3, 1, 2), B = new BlockPos(4, 1, 2);

    private static boolean lit(GameTestHelper h, BlockPos p) {
        return h.getBlockState(p).getValue(RedstoneLampBlock.LIT);
    }

    /** Signal kommt an, geht wieder aus, hält sich an die Richtung und endet, wenn die Leitung unterbrochen wird. */
    static void leitung(GameTestHelper h) {
        h.setBlock(B, Blocks.REDSTONE_LAMP);
        ConduitBlockEntity left = ConduitTests.line(h, L1, R), right = ConduitTests.line(h, L2, R, ConduitTypes.POWER);
        h.assertFalse(right.canAdd(ConduitTypes.WATER), "Wasser und Redstone teilen sich einen Platz");
        h.setBlock(A, Blocks.REDSTONE_BLOCK);
        h.runAfterDelay(5, () -> {
            h.assertTrue(lit(h, B) && right.signalPower() == 15, "Lampe bleibt aus, Signal " + right.signalPower());
            h.setBlock(A, Blocks.AIR);
        });
        h.runAfterDelay(15, () -> {
            h.assertTrue(!lit(h, B) && right.signalPower() == 0, "Lampe bleibt an, Signal " + right.signalPower());
            left.setBlocked(R, Direction.WEST, ConduitGeometry.NO_EXTRACT);
            h.setBlock(A, Blocks.REDSTONE_BLOCK);
        });
        h.runAfterDelay(20, () -> {
            h.assertFalse(lit(h, B), "nimmt Signal trotz „nur ausgeben“ auf");
            left.setBlocked(R, Direction.WEST, 0);
        });
        h.runAfterDelay(25, () -> {
            h.assertTrue(lit(h, B), "Lampe nach dem Umstellen aus");
            right.setBlocked(R, Direction.EAST, ConduitGeometry.NO_INSERT);
        });
        h.runAfterDelay(35, () -> {
            h.assertFalse(lit(h, B), "gibt Signal trotz „nur aufnehmen“ aus");
            right.setBlocked(R, Direction.EAST, 0);
        });
        h.runAfterDelay(40, () -> {
            h.assertTrue(lit(h, B), "Lampe vor dem Trennen aus");
            h.setBlock(L1, Blocks.AIR);
        });
        h.runAfterDelay(50, () -> {
            h.assertFalse(lit(h, B), "Lampe leuchtet nach dem Trennen weiter");
            h.succeed();
        });
    }

    /** Staub an beiden Enden und zurück zur Leitung: Das Signal darf sich nicht selbst am Leben halten. */
    static void staub(GameTestHelper h) {
        for (int x = 1; x <= 4; x++) for (int z = 1; z <= 3; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        ConduitBlockEntity left = ConduitTests.line(h, L1, R);
        ConduitTests.line(h, L2, R);
        for (int x = 1; x <= 4; x++) h.setBlock(new BlockPos(x, 1, 3), Blocks.REDSTONE_WIRE);
        h.setBlock(A, Blocks.REDSTONE_WIRE);
        h.setBlock(B, Blocks.REDSTONE_WIRE);
        BlockPos source = new BlockPos(1, 1, 1);
        h.setBlock(source, Blocks.REDSTONE_BLOCK);
        h.runAfterDelay(5, () -> {
            int end = h.getBlockState(B).getValue(RedStoneWireBlock.POWER);
            h.assertTrue(left.signalPower() == 14 && end == 14, "Leitung " + left.signalPower() + ", Staub am Ende " + end);
            h.setBlock(source, Blocks.AIR);
        });
        h.runAfterDelay(12, () -> {
            int end = h.getBlockState(B).getValue(RedStoneWireBlock.POWER);
            h.assertTrue(left.signalPower() == 0 && end == 0, "Signal hängt fest: Leitung " + left.signalPower() + ", Staub " + end);
            h.succeed();
        });
    }

    /** Von Hand an Stein angeschlossen: Der Stein wird stark geladen und hält die Leitung danach nicht fest. */
    static void stein(GameTestHelper h) {
        BlockPos lamp = new BlockPos(4, 1, 3);
        h.setBlock(B, Blocks.STONE);
        h.setBlock(lamp, Blocks.REDSTONE_LAMP);
        ConduitTests.line(h, L1, R);
        ConduitBlockEntity right = ConduitTests.line(h, L2, R);
        h.assertFalse(right.accepted(R, Direction.EAST), "schließt sich von selbst an Stein an");
        right.attachRedstone(Direction.EAST);
        h.assertTrue(right.accepted(R, Direction.EAST), "lässt sich nicht an Stein anschließen");
        h.setBlock(A, Blocks.REDSTONE_BLOCK);
        h.runAfterDelay(5, () -> {
            h.assertTrue(lit(h, lamp), "Stein gibt das Signal nicht weiter");
            h.setBlock(A, Blocks.AIR);
        });
        h.runAfterDelay(15, () -> {
            h.assertFalse(lit(h, lamp), "Signal hängt im Stein fest");
            h.setBlock(A, Blocks.REDSTONE_BLOCK);
        });
        h.runAfterDelay(20, () -> {
            h.assertTrue(lit(h, lamp), "zweites Signal fehlt");
            right.remove(R);
        });
        h.runAfterDelay(30, () -> {
            h.assertFalse(lit(h, lamp), "Signal bleibt nach dem Ausbau");
            // Leitung steht schon unter Signal und wird erst dann angeschlossen
            ConduitTests.line(h, L2, R);
        });
        h.runAfterDelay(35, () -> {
            h.assertFalse(lit(h, lamp), "Lampe an, bevor der Stein angeschlossen ist");
            de.marcel1853.crazypc.gametest.PortTests.be(h, L2, ConduitBlockEntity.class).attachRedstone(Direction.EAST);
        });
        h.runAfterDelay(40, () -> {
            h.assertTrue(lit(h, lamp), "Nachträglich angeschlossener Stein bekommt kein Signal");
            ConduitBlockEntity c = de.marcel1853.crazypc.gametest.PortTests.be(h, L2, ConduitBlockEntity.class);
            c.setBlocked(R, Direction.EAST, ConduitGeometry.NO_INSERT);
        });
        h.runAfterDelay(50, () -> {
            h.assertFalse(lit(h, lamp), "Ausgeben abgeschaltet, Lampe bleibt an");
            h.succeed();
        });
    }

    /** Ein Computer schaltet über die Leitung eine Lampe und einen Stromanschluss im selben Bündel; dazu das Fenster. */
    static void computer(GameTestHelper h) {
        ComputerBlockEntity pc = TestRig.computer(h, A, 9114);
        TestRig.power(h, A);
        ConduitTests.line(h, L1, R);
        ConduitBlockEntity right = ConduitTests.line(h, L2, R, ConduitTypes.POWER);
        h.setBlock(B, Blocks.REDSTONE_LAMP);
        BlockPos source = new BlockPos(3, 2, 2), target = new BlockPos(3, 1, 3);
        h.setBlock(source, ModBlocks.CREATIVE_ENERGY.get());
        ComputerBlockEntity other = TestRig.computer(h, target, 9115);
        other.energy.set(0);
        right.editSettings(ConduitTypes.POWER, Direction.SOUTH).redstone = ConnectorSettings.Redstone.WITH_SIGNAL;
        right.settingsChanged();
        h.runAfterDelay(8, () -> {
            h.assertTrue(other.energy.getAmountAsInt() == 0, "Strom ohne Signal");
            pc.getComputer().turnOn();   // erst jetzt hat er Strom
        });
        h.runAfterDelay(30, () -> {
            for (int side = 0; side < 6; side++) pc.getComputer().setOutput(side, 7);
            pc.notifyRedstone();
        });
        h.runAfterDelay(36, () -> {
            h.assertTrue(lit(h, B) && right.signalPower() == 7, "Computer schaltet nicht, Signal " + right.signalPower());
            h.assertTrue(other.energy.getAmountAsInt() > 0, "Signal im Bündel gibt den Strom nicht frei");
            Player player = h.makeMockPlayer(GameType.SURVIVAL);
            player.setPos(Vec3.atCenterOf(h.absolutePos(L2)));
            ConduitMenu menu = new ConduitMenu(1, player.getInventory(), right, Direction.EAST, right.slotOf(R));
            h.assertTrue(menu.directional(0) && menu.type(0) == R && menu.signal() == 7, "Fenster zeigt " + menu.type(0) + "/" + menu.signal());
            h.assertFalse(menu.clickMenuButton(player, ConduitMenu.button(0, ConduitMenu.REDSTONE)), "Redstone-Leitung schaltet sich selbst");
            h.assertTrue(menu.clickMenuButton(player, ConduitMenu.button(0, ConduitMenu.INSERT)) && menu.blocked(0) == ConduitGeometry.NO_INSERT,
                    "Schalter im Fenster wirkt nicht");
            h.succeed();
        });
    }

    private static void mini(ConduitBlockEntity c, Direction d) {
        c.editSettings(R, d).items.set(ConnectorSettings.COMPUTER, new ItemStack(ModItems.PIPE_COMPUTER.get()));
        c.settingsChanged();
    }

    /** Mini-PCs: Der Computer löst von zwei Craftern Seite an Seite genau einen aus und liest einen Hebel, das Signal der Leitung bleibt aus. */
    static void miniPc(GameTestHelper h) {
        int net = 5;
        ComputerBlockEntity pc = TestRig.computer(h, A, 9118);
        TestRig.power(h, A);
        BlockPos c1 = L1.north(), c2 = L2.north(), lever = L2.south();
        for (BlockPos p : new BlockPos[]{c1, c2}) {
            h.setBlock(p, Blocks.CRAFTER);
            de.marcel1853.crazypc.gametest.PortTests.be(h, p, CrafterBlockEntity.class).setItem(0, new ItemStack(Items.OAK_LOG, 3));
        }
        h.setBlock(B, Blocks.REDSTONE_LAMP);
        h.setBlock(lever.below(), Blocks.STONE);
        h.setBlock(lever, Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR));
        ConduitBlockEntity left = ConduitTests.line(h, L1, R, net), right = ConduitTests.line(h, L2, R, net);
        mini(left, Direction.NORTH);
        mini(right, Direction.NORTH);
        mini(right, Direction.SOUTH);
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(Vec3.atCenterOf(h.absolutePos(L2)));
        ConduitMenu menu = new ConduitMenu(1, player.getInventory(), right, Direction.NORTH, right.slotOf(R));
        h.assertTrue(menu.hasComputer() && menu.controller() == 2 && !menu.hasUpgrade(), "Fenster zeigt den Mini-PC nicht");
        String want = LuaLibrary.tables().get("@redstone_conduit").stream().map(e -> "[\"" + e.name() + "\"] = true").collect(Collectors.joining(", "));
        TestRig.script(h, 9118, "local list = {" + want + "}\n" + """
                local r = peripheral.find("redstone_conduit")
                check("Befehle", function() for n in pairs(list) do assert(r[n], "gibt es nicht: " .. n) end for n in pairs(r) do assert(list[n], "fehlt: " .. n) end end)
                check("Anschlüsse", function()
                  assert(#r.getPlaces() == 3 and #{peripheral.find("redstone_conduit")} == 1, "Anschlüsse: " .. #r.getPlaces())
                  local x = {} for _, e in ipairs(r.getPlaces()) do x[e.name] = e.block end
                  assert(x.crafter_1 == "minecraft:crafter" and x.crafter_2 and x.lever_1, "Namen")
                  r.setName("crafter_1", "Bretter") assert(not pcall(r.setName, "crafter_2", "Bretter"), "doppelter Name")
                end)
                check("Impuls", function()
                  r.pulse("Bretter") assert(r.getOutput("Bretter") and not r.getOutput("crafter_2"), "nicht gezielt")
                  sleep(0.6) assert(not r.getOutput("Bretter"), "Impuls endet nicht")
                end)
                check("Stärke", function() r.setAnalogOutput({"Bretter"}, 7) assert(r.getAnalogOutput("Bretter") == 7) r.setOutput("Bretter", false) assert(not r.getOutput("Bretter")) end)
                check("Eingang", function()
                  assert(not r.getInput("lever_1"), "Hebel schon an")
                  local f = fs.open("/bereit.txt", "w") f.write("ja") f.close()
                  local _, wer = os.pullEvent("redstone") assert(wer == peripheral.getName(r), "Ereignis von " .. tostring(wer))
                  assert(r.getInput("lever_1") and r.getAnalogInput("lever_1") == 15, "Hebel nicht gelesen")
                end)
                check("Fehler", function() assert(not pcall(r.pulse, "gibt es nicht")) end)
                """);
        CrazyGameTests.bootLater(h, pc);
        h.onEachTick(() -> {
            if (TestRig.readFile(h, 9118, "bereit.txt") != null && !h.getBlockState(lever).getValue(LeverBlock.POWERED)) h.pullLever(lever);
        });
        h.succeedWhen(() -> {
            String res = TestRig.readFile(h, 9118, "ergebnis.txt");
            h.assertTrue(res != null && res.contains("FERTIG") && !res.contains("FEHLER"), "Ergebnis: " + res + " / " + TestRig.screen(pc.getComputer().terminal));
            int a = de.marcel1853.crazypc.gametest.PortTests.be(h, c1, CrafterBlockEntity.class).getItem(0).getCount(), b = de.marcel1853.crazypc.gametest.PortTests.be(h, c2, CrafterBlockEntity.class).getItem(0).getCount();
            h.assertTrue(Math.max(a, b) == 3 && Math.min(a, b) == 1, "Crafter: " + a + " und " + b + " statt einer unberührt und einer zweimal");
            h.assertTrue(!lit(h, B) && right.signalPower() == 0, "Signal gelangt in die Leitung");
        });
    }
}
