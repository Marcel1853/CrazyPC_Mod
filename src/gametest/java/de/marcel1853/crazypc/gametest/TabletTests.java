package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.block.PowerCellBlockEntity;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.core.init.ModItems;
import de.marcel1853.crazypc.security.PlayerRef;
import de.marcel1853.crazypc.security.SecurityBlockEntity;
import de.marcel1853.crazypc.tablet.TabletBattery;
import de.marcel1853.crazypc.tablet.TabletItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

/** Spieltests: Tablet koppeln, öffnen, Reichweite und Akku. */
final class TabletTests {
    private TabletTests() {
    }

    private static final BlockPos PC = new BlockPos(2, 1, 2);

    /** Tablet: nur gekoppelt, bei laufendem Computer, in Funkreichweite und mit Erlaubnis des Sicherheitsblocks. */
    static void tablet(GameTestHelper h) {
        ComputerBlockEntity be = OfficeTests.withRadio(h, PC, 9925);
        BlockPos at = h.absolutePos(PC);
        h.runAfterDelay(5, () -> {
            ServerPlayer p = OfficeTests.player(h, new Vec3(4.5, 1, 4.5));
            try {
                ItemStack t = new ItemStack(ModItems.TABLET.get());
                p.setItemInHand(InteractionHand.MAIN_HAND, t);
                h.assertTrue(!TabletItem.open(p, t), "ohne Kopplung geöffnet");
                p.setShiftKeyDown(true);   // wie im Spiel: Schleichen + Rechtsklick darf nicht das Gehäuse öffnen
                p.gameMode.useItemOn(p, h.getLevel(), t, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.NORTH, at, false));
                h.assertTrue(t.has(ModComponents.TABLET.get()) && p.containerMenu == p.inventoryMenu, "nicht gekoppelt");
                h.assertTrue(!TabletItem.open(p, t), "Computer ist aus");
            } finally {
                OfficeTests.leave(h, p);
            }
            be.getComputer().turnOn();
        });
        h.runAfterDelay(60, () -> {
            ServerPlayer near = OfficeTests.player(h, new Vec3(4.5, 1, 4.5)), far = OfficeTests.player(h, new Vec3(4.5, 1, 4.5)), none = OfficeTests.player(h, new Vec3(4.5, 1, 4.5));
            try {
                for (ServerPlayer p : List.of(near, far)) {
                    ItemStack t = new ItemStack(ModItems.TABLET.get());
                    p.setItemInHand(InteractionHand.MAIN_HAND, t);
                    TabletItem.pair(p, t, at, -1);
                }
                far.setPos(far.getX(), far.getY(), far.getZ() + 5000);
                h.assertTrue(TabletItem.connected(near, at), "in Reichweite, aber keine Verbindung");
                h.assertTrue(!TabletItem.connected(far, at), "Verbindung trotz 5000 Blöcken");
                h.assertTrue(!TabletItem.connected(none, at), "Verbindung ohne Tablet");
                NetTests.conduit(h, PC.east(), 14);
                h.setBlock(PC.east(2), ModBlocks.SECURITY_BLOCK.get());
                SecurityBlockEntity lock = de.marcel1853.crazypc.gametest.PortTests.be(h, PC.east(2), SecurityBlockEntity.class);
                lock.energy.set(SecurityBlockEntity.CAPACITY);
                lock.setOwner(new PlayerRef(UUID.randomUUID(), "Fremder"));
            } finally {
                for (ServerPlayer p : List.of(near, far, none)) OfficeTests.leave(h, p);
            }
        });
        h.runAfterDelay(70, () -> {
            ServerPlayer p = OfficeTests.player(h, new Vec3(4.5, 1, 4.5));
            try {
                ItemStack t = new ItemStack(ModItems.TABLET.get());
                h.assertTrue(!TabletItem.pair(p, t, at, -1), "Sicherheitsblock umgangen");
            } finally {
                OfficeTests.leave(h, p);
            }
            h.succeed();
        });
    }

    /** Akku des Tablets: lädt in der Powercell, wird beim Zuschauen leerer und schließt leer das Fenster. */
    static void akku(GameTestHelper h) {
        ComputerBlockEntity be = OfficeTests.withRadio(h, PC, 9927);
        BlockPos at = h.absolutePos(PC), cellAt = new BlockPos(6, 1, 6);
        h.setBlock(cellAt, ModBlocks.POWER_CELL.get());
        h.setBlock(cellAt.above(), ModBlocks.POWER_CELL.get());
        PowerCellBlockEntity cell = de.marcel1853.crazypc.gametest.PortTests.be(h, cellAt, PowerCellBlockEntity.class), top = de.marcel1853.crazypc.gametest.PortTests.be(h, cellAt.above(), PowerCellBlockEntity.class);
        cell.energy.set(200_000);
        ItemStack flat = new ItemStack(ModItems.TABLET.get());
        h.assertTrue(TabletBattery.get(flat) == TabletBattery.CAPACITY, "neues Tablet ist nicht voll");
        TabletBattery.set(flat, 0);
        cell.charger.setItem(0, flat);
        h.runAfterDelay(5, () -> be.getComputer().turnOn());
        ServerPlayer p = OfficeTests.player(h, new Vec3(4.5, 1, 4.5));
        h.runAfterDelay(60, () -> {
            try {
                int got = TabletBattery.get(cell.charger.getItem(0));
                h.assertTrue(got > 50 * TabletBattery.CHARGE && got < TabletBattery.CAPACITY, "geladen: " + got);
                int rest = cell.energy.getAmountAsInt() + top.energy.getAmountAsInt();
                h.assertTrue(rest == 200_000 - got, "Strom stimmt nicht: " + rest + " + " + got);
                h.assertTrue(top.chargingCell() == cell, "anderer Block der Batterie zeigt das Tablet nicht");

                ItemStack t = new ItemStack(ModItems.TABLET.get());
                p.setItemInHand(InteractionHand.MAIN_HAND, t);
                TabletItem.pair(p, t, at, -1);
                TabletBattery.set(t, 0);
                h.assertTrue(!TabletItem.open(p, t), "leer geöffnet");
                TabletBattery.set(t, 200);
                TabletBattery.opened(p, at);   // der Testspieler kann kein Bild empfangen, darum nicht über open
            } catch (RuntimeException e) {
                OfficeTests.leave(h, p);
                throw e;
            }
        });
        h.runAfterDelay(90, () -> {
            boolean on = TabletItem.powered(p, at);
            int left = TabletBattery.get(p.getMainHandItem());
            if (left <= 0 || left >= 200) OfficeTests.leave(h, p);
            h.assertTrue(on && left > 0 && left < 200, "Verbrauch nach 30 Ticks, übrig: " + left);
        });
        h.runAfterDelay(160, () -> {
            boolean open = TabletItem.powered(p, at) || TabletItem.open(p, p.getMainHandItem());
            int left = TabletBattery.get(p.getMainHandItem());
            OfficeTests.leave(h, p);
            h.assertTrue(left == 0 && !open, "Akku wird nicht leer: " + left);
            h.succeed();
        });
    }
}
