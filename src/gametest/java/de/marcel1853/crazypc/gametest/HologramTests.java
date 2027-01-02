package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.client.os.LuaLibrary;
import de.marcel1853.crazypc.computer.PartKind;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.expansion.ExpansionUnit;
import de.marcel1853.crazypc.holo.HoloProjectorBlock;
import de.marcel1853.crazypc.holo.HoloShape;
import de.marcel1853.crazypc.holo.HoloView;
import de.marcel1853.crazypc.holo.HologramBlockEntity;
import de.marcel1853.crazypc.station.StationBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.stream.Collectors;

/** Spieltests: Hologramm-Tisch und Hologramm-Beamer. */
final class HologramTests {
    private static final BlockPos PC = new BlockPos(2, 1, 2);

    private HologramTests() {
    }

    private static void check(GameTestHelper h, boolean ok, String text) {
        if (!ok) throw new net.minecraft.gametest.framework.GameTestAssertException(text);
    }

    /** Alle Befehle, Grenzen und Fehlermeldungen; der Tisch wird nicht größer als ein Block. */
    static void befehle(GameTestHelper h) {
        ComputerBlockEntity be = TestRig.computer(h, PC, 9981);
        be.getParts().setItem(ComputerBlockEntity.SLOT_GPU, TestRig.part(PartKind.GPU_3));
        TestRig.power(h, PC);
        h.setBlock(PC.west(), ModBlocks.HOLO_TABLE.get());
        String names = LuaLibrary.tables().get("@hologram").stream().map(e -> "[\"" + e.name() + "\"] = true").collect(Collectors.joining(", "));
        TestRig.script(h, 9981, "local list = {" + names + "}\n" + """
                local h = assert(peripheral.find("hologram"), "nicht gefunden")
                check("Nachschlagewerk", function()
                  for n in pairs(list) do assert(h[n], "gibt es nicht: " .. n) end
                  for n in pairs(h) do assert(list[n], "fehlt im Nachschlagewerk: " .. n) end
                end)
                check("Zeichnen", function()
                  h.clear()
                  local a, b = h.box(0, 1, 0, 2, 2, 2, colors.red, true), h.ball(0, 5, 0, 2)
                  assert(a ~= b and h.getCount() == 2, "Nummern") assert(h.move(a, 1, 2, 3) and h.setColor(b, 0x123456), "ändern")
                  local t = h.text(0, 9, 0, 42) assert(h.setText(t, "neu"), "Text") assert(not pcall(h.setText, a, "x"), "Quader ist kein Text")
                  assert(h.remove(a) and not h.remove(a) and not h.move(a, 0, 0, 0), "entfernen")
                  assert(h.block(0, 2, 0, "stone") and not pcall(h.block, 0, 2, 0, "minecraft:gibtesnicht") and not pcall(h.block, 0, 2, 0, "!!"), "Block")
                  assert(not pcall(h.box, 0, 0, 0, 1, 1, 1, 1.5) and not pcall(h.box, 0, 0, 0, 1, 1, 1, -1) and not pcall(h.box, 0 / 0, 0, 0, 1, 1, 1), "falsche Werte")
                end)
                check("Grenzen", function()
                  h.clear() for i = 1, 32 do h.ball(0, 0, 0, 1) end assert(not pcall(h.ball, 0, 0, 0, 1), "zu viele Kugeln")
                  for i = 33, 256 do h.line(0, 0, 0, 1, 1, 1) end assert(not pcall(h.line, 0, 0, 0, 1, 1, 1), "zu viele Teile") h.clear() assert(h.getCount() == 0)
                end)
                check("Einstellen", function()
                  h.setSize(99) local n, max = h.getSize() assert(n == 1 and max == 1, "Tisch zu groß: " .. n) h.setHeight(3) assert(h.getHeight() == 0, "Tisch schwebt")
                  h.setSpin(-45) assert(h.getSpin() == -45) h.setOn(false) assert(not h.isOn()) h.setOn(true) assert(h.isOn())
                end)
                """);
        CrazyGameTests.bootLater(h, be);
        TestRig.succeedWhenScriptPassed(h, 9981, be);
    }

    /** Was beim Spieler ankommt: gesammelte Änderungen auf einmal, volles Bild passt ins Paket, ohne Computer ist es aus. */
    static void bild(GameTestHelper h) {
        ComputerBlockEntity be = TestRig.computer(h, PC, 9982);
        be.getParts().setItem(ComputerBlockEntity.SLOT_GPU, TestRig.part(PartKind.GPU_3));
        TestRig.power(h, PC);
        h.setBlock(PC.west(), ModBlocks.HOLO_PROJECTOR.get());
        HologramBlockEntity holo = de.marcel1853.crazypc.gametest.PortTests.be(h, PC.west(), HologramBlockEntity.class);
        TestRig.script(h, 9982, """
                local h = peripheral.find("hologram")
                h.setSize(5) h.clear() h.text(20, 8, 0, "Grüße ☺", colors.orange) sleep(0.5)
                h.hold() for i = 1, 255 do h.text(0, 8, 0, ("ä"):rep(80)) end
                sleep(1) h.show()
                check("Abstand", function() h.setHeight(99) local n, max = h.getHeight() assert(n == 12 and max == 12, n) h.setSize(99) n, max = h.getSize() assert(n == 16 and max == 16, n) h.setSize(5) end)
                """);
        CrazyGameTests.bootLater(h, be);
        boolean[] first = {false};
        h.onEachTick(() -> {
            int n = holo.sent().shapes().size();
            if (n == 1) first[0] = true;
            check(h, n <= 1 || n == 256, "halbes Bild gezeigt: " + n);
        });
        h.startSequence().thenWaitUntil(() -> check(h, holo.sent().shapes().size() == 256, "Bild fehlt")).thenExecute(() -> {
            HoloView v = HoloView.unpack(holo.sent().pack());
            HoloShape s = v.shapes().getFirst();
            check(h, first[0], "erstes Bild nie gezeigt");
            check(h, v.equals(holo.sent()) && v.on() && v.size() == 5, "kommt anders an");
            check(h, s.text().equals("Grüße ☺") && s.x() == 8 && s.color() == 0xF2B233, "Text, Rand oder Farbe: " + s);
            check(h, v.shapes().getLast().text().length() == HoloShape.MAX_TEXT, "Text zu lang");
            check(h, holo.getBlockState().getValue(StationBlock.ON) && holo.busPower() == 8, "Lampe oder Strom");
            h.setBlock(PC, net.minecraft.world.level.block.Blocks.AIR);
        }).thenWaitUntil(() -> check(h, !holo.sent().on() && holo.scene.size() == 0 && !h.getBlockState(PC.west()).getValue(StationBlock.ON), "läuft ohne Computer weiter")).thenSucceed();
    }

    /** Der Beamer richtet sich nach der angeklickten Fläche; die Linse und damit der Umriss zeigen von ihr weg. */
    static void montage(GameTestHelper h) {
        var p = h.makeMockPlayer(net.minecraft.world.level.GameType.CREATIVE);
        BlockPos stone = new BlockPos(3, 2, 3);
        h.setBlock(stone, net.minecraft.world.level.block.Blocks.STONE);
        for (Direction side : Direction.values()) {
            ItemStack item = new ItemStack(ModBlocks.HOLO_PROJECTOR.get());
            p.setItemInHand(InteractionHand.MAIN_HAND, item);
            BlockPos at = h.absolutePos(stone);
            item.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at).relative(side, 0.5), side, at, false)));
            BlockState s = h.getBlockState(stone.relative(side));
            check(h, s.is(ModBlocks.HOLO_PROJECTOR.get()), "nicht gesetzt: " + side);
            check(h, HoloProjectorBlock.mount(s) == (side == Direction.UP ? AttachFace.FLOOR : side == Direction.DOWN ? AttachFace.CEILING : AttachFace.WALL), "falsche Montage: " + side + " " + s);
            check(h, side.getAxis().isVertical() || s.getValue(StationBlock.FACING) == side, "Linse zeigt in die Wand: " + side);
            var box = s.getShape(h.getLevel(), at.relative(side)).bounds();
            boolean plus = side.getAxisDirection() == Direction.AxisDirection.POSITIVE;
            double foot = plus ? box.min(side.getAxis()) : 1 - box.max(side.getAxis()), top = plus ? box.max(side.getAxis()) : 1 - box.min(side.getAxis());
            check(h, Math.abs(foot) < 0.001 && Math.abs(top - 6.5 / 16) < 0.001, "Umriss falsch: " + side + " " + box);
        }
        h.succeed();
    }

    /** Ohne Grafikkarte bleibt alles dunkel; eine zweite im Erweiterungsblock verdoppelt, was geht. Zwei Geräte teilen sich die Karten. */
    static void grafikkarte(GameTestHelper h) {
        BlockPos plain = new BlockPos(5, 1, 5);
        ComputerBlockEntity with = TestRig.computer(h, PC, 9983), without = TestRig.computer(h, plain, 9984);
        with.getParts().setItem(ComputerBlockEntity.SLOT_GPU, TestRig.part(PartKind.GPU_1));
        h.setBlock(PC.south(), ModBlocks.EXPANSION_UNIT.get());
        ((ExpansionUnit) h.getLevel().getBlockEntity(h.absolutePos(PC.south()))).cards.setItem(ExpansionUnit.GPU, TestRig.part(PartKind.GPU_1));
        TestRig.power(h, PC);
        TestRig.power(h, plain);
        for (BlockPos p : new BlockPos[]{PC.west(), PC.north(), plain.east()}) h.setBlock(p, ModBlocks.HOLO_PROJECTOR.get());
        TestRig.script(h, 9983, """
                local a, b = peripheral.wrap("west") or peripheral.find("hologram"), nil
                for _, n in ipairs(peripheral.getNames()) do if peripheral.getType(n) == "hologram" then if not b then b = peripheral.wrap(n) else a = peripheral.wrap(n) end end end
                check("zwei Karten", function()
                  sleep(0.5) local used, max = a.getLoad() assert(used == 20 and max == 200, used .. " " .. max)
                  for i = 1, 120 do a.line(0, 0, 0, 1, 1, 1) end for i = 1, 80 do b.line(0, 0, 0, 1, 1, 1) end
                  local ok, e = pcall(b.line, 0, 0, 0, 1, 1, 1) assert(not ok and e:find("200"), tostring(e)) assert(a.getLoad() == 200)
                end)
                check("große kosten doppelt", function() assert(not pcall(a.setSize, 16)) b.clear() for i = 121, 200 do b.line(0, 0, 0, 1, 1, 1) end assert(not pcall(b.setSize, 9)) b.clear() a.clear() a.setSize(16) assert(a.getLoad() == 30, a.getLoad()) end)
                """);
        TestRig.script(h, 9984, """
                local h = peripheral.find("hologram")
                check("ohne Karte", function() local ok, e = pcall(h.box, 0, 0, 0, 1, 1, 1) assert(not ok and e:find("Grafikkarte"), tostring(e)) end)
                """);
        CrazyGameTests.bootLater(h, with);
        CrazyGameTests.bootLater(h, without);
        HologramBlockEntity lit = (HologramBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(PC.west())), dark = (HologramBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(plain.east()));
        h.onEachTick(() -> check(h, !dark.sent().on(), "leuchtet ohne Grafikkarte"));
        h.succeedWhen(() -> {
            for (int id : new int[]{9983, 9984}) {
                String res = TestRig.readFile(h, id, "ergebnis.txt");
                check(h, res != null && res.contains("FERTIG") && !res.contains("FEHLER"), id + ": " + res);
            }
            check(h, lit.sent().on(), "leuchtet nicht trotz Karte");
        });
    }
}
