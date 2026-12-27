package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.block.KeyboardBlock;
import de.marcel1853.crazypc.block.MonitorBlock;
import de.marcel1853.crazypc.block.MonitorBlockEntity;
import de.marcel1853.crazypc.block.MonitorTouch;
import de.marcel1853.crazypc.block.RemoteConsoles;
import de.marcel1853.crazypc.computer.PartKind;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.core.init.ModItems;
import de.marcel1853.crazypc.keyboard.KeyboardLink;
import de.marcel1853.crazypc.keyboard.WirelessKeyboardItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Spieltests: Tastatur am Netzwerkkabel, Funktastatur und Maus im Tippmodus. */
final class KeyboardTests {
    private KeyboardTests() {
    }

    private static final BlockPos PC = new BlockPos(1, 1, 1), KEYS = new BlockPos(5, 1, 1);
    private static final int NET = DyeColor.BLUE.getId();

    /** Vier Blöcke entfernt findet die Tastatur den Computer nur über das Kabel; ohne Kabel reißt die Verbindung ab. */
    static void kabel(GameTestHelper h) {
        ComputerBlockEntity be = TestRig.computer(h, PC, 9941);
        TestRig.power(h, PC);
        h.setBlock(KEYS, ModBlocks.KEYBOARD.get());
        h.assertTrue(KeyboardBlock.findComputer(h.getLevel(), h.absolutePos(KEYS)) == null, "ohne Kabel verbunden");
        for (int x = 2; x <= 4; x++) ConduitTests.line(h, new BlockPos(x, 1, 1), NET);
        BlockPos pc = h.absolutePos(PC);
        ServerPlayer p = OfficeTests.player(h, new Vec3(5.5, 1, 3.5));
        OfficeTests.leave(h, p);
        h.startSequence().thenIdle(3).thenExecute(() -> {
            h.useBlock(KEYS, p);
            h.assertTrue(be.getComputer().isOn() && be.unit().isViewer(p) && KeyboardLink.connected(p, pc), "kein Tippmodus über das Kabel");
            p.setPos(p.getX() + 14, p.getY(), p.getZ());
            h.assertTrue(p.distanceToSqr(Vec3.atCenterOf(pc)) > 12 * 12 && RemoteConsoles.inReach(p, pc, 12), "kurz woanders hinstellen beendet den Tippmodus");
            h.setBlock(new BlockPos(3, 1, 1), Blocks.AIR);
        }).thenIdle(25).thenExecute(() -> h.assertTrue(!RemoteConsoles.inReach(p, pc, 12), "Kabel getrennt, aber noch verbunden")).thenSucceed();
    }

    /** Binden mit Schleichen + Rechtsklick, tippen bis 32 Blöcke, darüber nicht; ohne die Tastatur in der Tasche ist Schluss. */
    static void funk(GameTestHelper h) {
        ComputerBlockEntity be = TestRig.computer(h, PC, 9942);
        TestRig.power(h, PC);
        BlockPos pc = h.absolutePos(PC);
        ServerPlayer p = OfficeTests.player(h, new Vec3(4.5, 1, 4.5));
        OfficeTests.leave(h, p);
        ItemStack k = new ItemStack(ModItems.WIRELESS_KEYBOARD.get());
        p.setItemInHand(InteractionHand.MAIN_HAND, k);
        h.startSequence().thenIdle(3).thenExecute(() -> {
            h.assertTrue(!WirelessKeyboardItem.open(p, k), "ohne Bindung geöffnet");
            p.setShiftKeyDown(true);
            p.gameMode.useItemOn(p, h.getLevel(), k, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pc), Direction.NORTH, pc, false));
            h.assertTrue(k.has(ModComponents.KEYBOARD.get()) && p.containerMenu == p.inventoryMenu, "nicht gebunden");
            p.setPos(pc.getX() + 30, pc.getY(), pc.getZ());
            h.assertTrue(WirelessKeyboardItem.open(p, k) && be.getComputer().isOn() && be.unit().isViewer(p), "in 30 Blöcken kein Tippmodus");
            h.assertTrue(RemoteConsoles.inReach(p, pc, 12), "Tasten kämen nicht an");
            p.setPos(pc.getX() + 40, pc.getY(), pc.getZ());
            h.assertTrue(!WirelessKeyboardItem.open(p, k), "in 40 Blöcken geöffnet");
        }).thenIdle(25).thenExecute(() -> {
            h.assertTrue(!RemoteConsoles.inReach(p, pc, 12), "zu weit weg, aber noch verbunden");
            p.setPos(pc.getX() + 20, pc.getY(), pc.getZ());
            h.assertTrue(WirelessKeyboardItem.open(p, k), "nicht wieder verbunden");
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        }).thenIdle(25).thenExecute(() -> h.assertTrue(!RemoteConsoles.inReach(p, pc, 12), "ohne Tastatur noch verbunden")).thenSucceed();
    }

    /** Aus 20 Blöcken: Klick mit rechter Taste, Bewegung und Loslassen kommen an, ohne Tippmodus dagegen nichts. */
    static void maus(GameTestHelper h) {
        BlockPos mon = PC.above();
        ComputerBlockEntity be = TestRig.computer(h, PC, 9943);
        be.getParts().setItem(6, TestRig.part(PartKind.GPU_2));
        TestRig.power(h, PC);
        h.setBlock(mon, ModBlocks.ADVANCED_MONITOR.get().defaultBlockState().setValue(MonitorBlock.FACING, Direction.SOUTH));
        TestRig.script(h, 9943, """
                for i = 1, 40 do if peripheral.getType("top") == "monitor" then break end sleep(0.1) end
                gpu.bind("top")
                gpu.clear(colors.black)
                os.setComputerLabel("bereit")
                local function warte(name)
                  local uhr = os.startTimer(5)
                  while true do
                    local e = {os.pullEvent()}
                    if e[1]:sub(1, 8) == "monitor_" and e[1] ~= "monitor_resize" then assert(e[1] == name, e[1] .. " statt " .. name) return e end
                    if e[1] == "timer" and e[2] == uhr then error(name .. " fehlt") end
                  end
                end
                check("bewegen", function() local e = warte("monitor_move") assert(e[2] == "top" and e[5] and e[7], textutils.serialize(e)) end)
                check("rechte Taste", function() assert(warte("monitor_touch")[8] == 2) end)
                check("loslassen", function() assert(warte("monitor_up")[8] == 2) end)
                """);
        h.runAfterDelay(5, () -> be.getComputer().turnOn());
        boolean[] done = new boolean[1];
        ServerPlayer p = OfficeTests.player(h, new Vec3(1.5, 1, 4.5));
        OfficeTests.leave(h, p);
        h.onEachTick(() -> {
            if (done[0] || !"bereit".equals(be.getComputer().host.getLabel())) return;
            done[0] = true;
            BlockPos at = h.absolutePos(mon);
            p.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 20);
            Vec3 mid = new Vec3(at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 1);
            h.assertTrue(!KeyboardLink.mouse(p, h.getBlockEntity(mon, MonitorBlockEntity.class)), "Maus ohne Tippmodus");
            MonitorTouch.input(h.getLevel(), p, at, mid, MonitorTouch.TOUCH, 1);
            ItemStack k = new ItemStack(ModItems.WIRELESS_KEYBOARD.get());
            p.setItemInHand(InteractionHand.MAIN_HAND, k);
            h.assertTrue(WirelessKeyboardItem.pair(p, k, be.unit()) && WirelessKeyboardItem.open(p, k), "nicht verbunden");
            MonitorTouch.input(h.getLevel(), p, at, mid, MonitorTouch.MOVE, 0);
            MonitorTouch.input(h.getLevel(), p, at, mid, MonitorTouch.TOUCH, 2);
            MonitorTouch.input(h.getLevel(), p, at, mid, MonitorTouch.UP, 0);
        });
        TestRig.succeedWhenScriptPassed(h, 9943, be);
    }
}
