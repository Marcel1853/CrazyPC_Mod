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
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.BlockEntity;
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
        PowerCellBlockEntity c = h.getBlockEntity(cell, PowerCellBlockEntity.class);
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
        ConduitMenu menu = new ConduitMenu(1, be, Direction.EAST, be.slotOf(RED));
        int power = be.slotOf(ConduitTypes.POWER), red = be.slotOf(RED);
        h.assertTrue(menu.type(power) == ConduitTypes.POWER && menu.type(red) == RED, "Reiter fehlen");
        h.assertTrue(menu.clickMenuButton(p, power * 4 + ConduitMenu.INSERT), "Knopf Einfügen geht nicht");
        h.assertTrue(menu.blocked(power) == ConduitGeometry.NO_INSERT && menu.blocked(red) == 0, "falsche Leitung umgestellt");
        h.assertFalse(menu.clickMenuButton(p, red * 4 + ConduitMenu.INSERT), "Netzwerk hat keine Richtung");
        menu.clickMenuButton(p, red * 4 + ConduitMenu.CONNECT);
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

    private static ConduitBlockEntity line(GameTestHelper h, BlockPos pos, int... types) {
        NetTests.conduit(h, pos, types);
        return h.getBlockEntity(pos, ConduitBlockEntity.class);
    }
}
