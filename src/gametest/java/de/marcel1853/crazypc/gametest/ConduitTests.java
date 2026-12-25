package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.block.PowerCellBlockEntity;
import de.marcel1853.crazypc.conduit.ConduitBlock;
import de.marcel1853.crazypc.conduit.ConduitBlockEntity;
import de.marcel1853.crazypc.conduit.ConduitGeometry;
import de.marcel1853.crazypc.conduit.ConduitMenu;
import de.marcel1853.crazypc.conduit.ConduitTypes;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.core.init.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Spieltests: Einstellungen an den Anschlüssen der Leitungen, Fenster, Schraubenschlüssel und alte Speicherstände. */
final class ConduitTests {
    private ConduitTests() {
    }

    private static final int RED = 14;

    /** Powercell nur Einfügen: wird geladen, gibt nichts ab. Nur Entnehmen: speist den Computer, wird nicht geladen. */
    static void richtung(GameTestHelper h) {
        BlockPos cell = new BlockPos(1, 1, 1), line = new BlockPos(2, 1, 1), pc = new BlockPos(3, 1, 1);
        h.setBlock(cell, ModBlocks.POWER_CELL.get());
        PowerCellBlockEntity c = de.marcel1853.crazypc.gametest.PortTests.be(h, cell, PowerCellBlockEntity.class);
        c.energy.set(100_000);
        ConduitBlockEntity be = line(h, line, ConduitTypes.POWER);
        be.setBlocked(ConduitTypes.POWER, Direction.WEST, ConduitGeometry.NO_EXTRACT);
        ComputerBlockEntity computer = TestRig.computer(h, pc, 9811);
        int start = computer.energy.getAmountAsInt();
        h.runAfterDelay(10, () -> {
            h.assertTrue(c.energy.getAmountAsInt() == 100_000, "Powercell gibt trotz Sperre ab: " + c.energy.getAmountAsInt());
            h.assertTrue(computer.energy.getAmountAsInt() <= start, "Computer bekommt Strom aus gesperrter Powercell");
            be.setBlocked(ConduitTypes.POWER, Direction.WEST, ConduitGeometry.NO_INSERT);
        });
        h.runAfterDelay(20, () -> {
            int now = c.energy.getAmountAsInt();
            h.assertTrue(now < 100_000 && computer.energy.getAmountAsInt() > 0, "Powercell speist nicht: " + now);
            h.setBlock(new BlockPos(2, 2, 1), ModBlocks.CREATIVE_ENERGY.get());
        });
        h.runAfterDelay(26, () -> {
            int before = c.energy.getAmountAsInt();
            h.runAfterDelay(6, () -> {
                h.assertTrue(c.energy.getAmountAsInt() <= before, "Powercell wird trotz Sperre geladen");
                h.succeed();
            });
        });
    }

    /** Fenster: Knöpfe schalten nur die gewählte Leitung um; Schraubenschlüssel nimmt nur die angezielte Leitung heraus. */
    static void fenster(GameTestHelper h) {
        BlockPos line = new BlockPos(2, 1, 2);
        TestRig.computer(h, new BlockPos(3, 1, 2), 9821);
        ConduitBlockEntity be = line(h, line, RED, ConduitTypes.POWER);
        Player p = h.makeMockPlayer(GameType.CREATIVE);
        Vec3 at = Vec3.atCenterOf(h.absolutePos(line));
        p.setPos(at.x, at.y, at.z - 2);
        ConduitMenu menu = new ConduitMenu(1, p.getInventory(), be, Direction.EAST, be.slotOf(RED));
        int power = be.slotOf(ConduitTypes.POWER), red = be.slotOf(RED);
        h.assertTrue(menu.type(power) == ConduitTypes.POWER && menu.type(red) == RED, "Reiter fehlen");
        h.assertTrue(menu.clickMenuButton(p, ConduitMenu.button(power, ConduitMenu.INSERT)), "Knopf Einfügen geht nicht");
        h.assertTrue(menu.blocked(power) == ConduitGeometry.NO_INSERT && menu.blocked(red) == 0, "falsche Leitung umgestellt");
        h.assertFalse(menu.clickMenuButton(p, ConduitMenu.button(red, ConduitMenu.INSERT)), "Netzwerk hat keine Richtung");
        menu.clickMenuButton(p, ConduitMenu.button(red, ConduitMenu.CONNECT));
        h.assertTrue(!be.isOpen(RED, Direction.EAST) && be.isOpen(ConduitTypes.POWER, Direction.EAST), "Netzwerk nicht getrennt");
        // Schraubenschlüssel: von Norden auf das Stromkabel zielen
        Vec3 corner = Vec3.atLowerCornerOf(h.absolutePos(line));
        float[] point = ConduitGeometry.point(power);
        Vec3 target = corner.add(8.0 / 16, point[1] / 16.0, point[2] / 16.0);
        p.setPos(target.x, target.y - p.getEyeHeight(), target.z - 2);
        p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target);
        p.setShiftKeyDown(true);
        ItemStack wrench = new ItemStack(ModItems.WRENCH.get());
        p.setItemInHand(InteractionHand.MAIN_HAND, wrench);
        wrench.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(target, Direction.NORTH, h.absolutePos(line), false)));
        h.assertTrue(!be.has(ConduitTypes.POWER) && be.has(RED), "falsche Leitung ausgebaut");
        be.add(ConduitTypes.POWER);
        h.assertTrue(ConduitGeometry.blocked(be.blocked(), power, Direction.EAST) == 0, "neue Leitung erbt alte Sperre");
        // Schleichen mit einer Leitung in der Hand setzt sie daneben und nimmt nie etwas heraus
        ItemStack cable = new ItemStack(ModItems.CONDUITS.get(ConduitTypes.POWER).get());
        p.setItemInHand(InteractionHand.MAIN_HAND, cable);
        cable.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(target, Direction.UP, h.absolutePos(line), false)));
        h.assertTrue(be.has(ConduitTypes.POWER) && de.marcel1853.crazypc.gametest.PortTests.be(h, line.above(), ConduitBlockEntity.class).has(ConduitTypes.POWER), "Leitung verschwindet beim Schleichen");
        h.succeed();
    }

    /** Alter Speicherstand mit abgeklemmter Seite („Disabled“): alle Leitungen sind dort getrennt; Neues bleibt erhalten. */
    static void altstand(GameTestHelper h) {
        ConduitBlockEntity be = line(h, new BlockPos(2, 1, 2), RED, ConduitTypes.POWER);
        var level = h.getLevel();
        CompoundTag old = be.saveWithFullMetadata(level.registryAccess());
        old.remove("Blocked");
        old.putInt("Disabled", 1 << Direction.WEST.ordinal());
        ConduitBlockEntity loaded = (ConduitBlockEntity) BlockEntity.loadStatic(be.getBlockPos(), be.getBlockState(), old, level.registryAccess());
        for (int t : new int[]{RED, ConduitTypes.POWER}) {
            h.assertTrue(!loaded.isOpen(t, Direction.WEST) && loaded.isOpen(t, Direction.EAST), "alte Seite nicht übernommen");
        }
        loaded.setBlocked(ConduitTypes.POWER, Direction.UP, ConduitGeometry.NO_EXTRACT);
        ConduitBlockEntity again = (ConduitBlockEntity) BlockEntity.loadStatic(be.getBlockPos(), be.getBlockState(),
                loaded.saveWithFullMetadata(level.registryAccess()), level.registryAccess());
        h.assertTrue(again.blocked() == loaded.blocked(), "Einstellungen gehen beim Speichern verloren");
        h.succeed();
    }

    /** Jede Leitung hat ihren eigenen Umriss, auch am Abzweig; am Kasten vorbei zählt die nächste Leitung. */
    static void umriss(GameTestHelper h) {
        BlockPos mid = new BlockPos(2, 1, 2);
        line(h, mid, ConduitTypes.WATER, ConduitTypes.POWER, RED);
        line(h, new BlockPos(3, 1, 2), ConduitTypes.WATER, ConduitTypes.POWER);
        line(h, new BlockPos(2, 1, 3), RED);
        ConduitGeometry.Arms arms = ConduitBlock.arms(h.getLevel(), h.absolutePos(mid));
        var whole = ConduitGeometry.shape(arms).bounds();
        for (int t : arms.types()) {
            var own = ConduitGeometry.shape(arms, t);
            h.assertTrue(!own.isEmpty() && own.bounds().getSize() < whole.getSize(), "Umriss von " + t + " umfasst mehr als die Leitung");
            float[] p = ConduitGeometry.point(ConduitGeometry.fixedSlot(t));
            // senkrecht von oben knapp neben der Leitung, noch auf dem Kasten
            double x = p[0] / 16 + Math.signum(p[0] - 8) * 0.095, z = p[2] / 16 + Math.signum(p[2] - 8) * 0.095;
            int hit = ConduitGeometry.hitType(arms, new Vec3(x, 2, z), new Vec3(x, -1, z));
            h.assertTrue(hit == t, "neben " + t + " getroffen: " + hit);
        }
        h.assertFalse(net.minecraft.locale.Language.getInstance().has("block.crazypc.conduit"), "Jade zeigt sonst das Bündel statt der Leitung");
        h.succeed();
    }

    /** Linksklick baut nur die angezielte Leitung ab und lässt sie fallen; die letzte nimmt den Block mit. */
    static void abbauen(GameTestHelper h) {
        BlockPos pos = new BlockPos(2, 1, 2), abs = h.absolutePos(pos);
        ConduitBlockEntity be = line(h, pos, RED, ConduitTypes.POWER);
        Player p = h.makeMockPlayer(GameType.SURVIVAL);
        var state = be.getBlockState();
        for (int t : new int[]{ConduitTypes.POWER, RED}) {
            float[] at = ConduitGeometry.point(ConduitGeometry.fixedSlot(t));
            Vec3 target = Vec3.atLowerCornerOf(abs).add(0.5, at[1] / 16.0, at[2] / 16.0);
            double side = Math.signum(at[2] - 8);   // von der Seite, auf der die Leitung liegt
            p.setPos(target.x, target.y - p.getEyeHeight(), target.z + side * 2);
            p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target);
            boolean last = be.count() == 1;
            state.getBlock().playerWillDestroy(h.getLevel(), abs, state, p);
            boolean gone = state.onDestroyedByPlayer(h.getLevel(), abs, p, true, state.getFluidState());
            h.assertTrue(gone == last && (last || !be.has(t)), "falsch abgebaut bei Leitung " + t);
            h.assertItemEntityCountIs(ModItems.CONDUITS.get(t).get(), pos, 2, 1);
        }
        h.assertBlockPresent(Blocks.AIR, pos);
        h.succeed();
    }

    /** Item-Pipe: Kiste → Ofen (oben) und Kiste, nichts geht verloren; Voreinstellung holt nichts; Puffer tauschen nicht. */
    static void items(GameTestHelper h) {
        BlockPos src = new BlockPos(1, 2, 2), a = new BlockPos(2, 2, 2), b = new BlockPos(3, 2, 2), dst = new BlockPos(4, 2, 2), oven = new BlockPos(3, 1, 2);
        h.setBlock(src, Blocks.CHEST);
        h.setBlock(oven, Blocks.FURNACE);
        ChestBlockEntity from = de.marcel1853.crazypc.gametest.PortTests.be(h, src, ChestBlockEntity.class);
        from.setItem(0, new ItemStack(Items.RAW_IRON, 40));
        from.setItem(1, new ItemStack(Items.DIRT, 5));
        ConduitBlockEntity first = line(h, a, ConduitTypes.ITEMS);
        ConduitBlockEntity last = line(h, b, ConduitTypes.ITEMS, ConduitTypes.POWER);
        h.setBlock(dst, Blocks.CHEST);   // kommt nachträglich dazu
        ChestBlockEntity to = de.marcel1853.crazypc.gametest.PortTests.be(h, dst, ChestBlockEntity.class);
        FurnaceBlockEntity furnace = de.marcel1853.crazypc.gametest.PortTests.be(h, oven, FurnaceBlockEntity.class);
        h.assertTrue(first.handlerSides() == 1 << Direction.WEST.ordinal(), "Kiste nicht erkannt: " + first.handlerSides());
        h.assertTrue(last.handlerSides() == (1 << Direction.EAST.ordinal() | 1 << Direction.DOWN.ordinal()), "Ziele nicht erkannt: " + last.handlerSides());
        h.assertFalse(last.add(RED), "Rot und Item-Pipe teilen sich einen Platz");
        h.runAfterDelay(25, () -> {
            h.assertTrue(from.countItem(Items.RAW_IRON) == 40, "ohne Einstellung schon etwas geholt");
            first.setBlocked(ConduitTypes.ITEMS, Direction.WEST, 0);   // beides: Puffer
            last.setBlocked(ConduitTypes.ITEMS, Direction.EAST, 0);
            last.setBlocked(ConduitTypes.ITEMS, Direction.DOWN, ConduitGeometry.OFF);
        });
        h.runAfterDelay(50, () -> {
            h.assertTrue(from.countItem(Items.RAW_IRON) == 40 && to.isEmpty(), "Puffer tauschen Items");
            first.setBlocked(ConduitTypes.ITEMS, Direction.WEST, ConduitGeometry.NO_INSERT);
            last.setBlocked(ConduitTypes.ITEMS, Direction.EAST, ConduitGeometry.NO_EXTRACT);
            last.setBlocked(ConduitTypes.ITEMS, Direction.DOWN, ConduitGeometry.NO_EXTRACT);
        });
        h.runAfterDelay(170, () -> {
            int iron = to.countItem(Items.RAW_IRON), smelt = furnace.getItem(0).getCount();
            h.assertTrue(from.isEmpty(), "Kiste nicht leer");
            h.assertTrue(iron > 0 && smelt > 0 && iron + smelt == 40, "Eisen: Kiste " + iron + ", Ofen " + smelt);
            h.assertTrue(to.countItem(Items.DIRT) == 5 && furnace.getItem(0).is(Items.RAW_IRON), "Erde gehört nicht in den Ofen");
            h.setBlock(dst, Blocks.STONE);
            h.assertTrue(last.handlerSides() == 1 << Direction.DOWN.ordinal(), "Kiste weg, Anschluss noch da");
            h.succeed();
        });
    }

    static ConduitBlockEntity line(GameTestHelper h, BlockPos pos, int... types) {
        NetTests.conduit(h, pos, types);
        return de.marcel1853.crazypc.gametest.PortTests.be(h, pos, ConduitBlockEntity.class);
    }
}
