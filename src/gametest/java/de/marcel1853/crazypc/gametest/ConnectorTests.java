package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.block.PowerCellBlockEntity;
import de.marcel1853.crazypc.block.TankBlockEntity;
import de.marcel1853.crazypc.conduit.ConduitBlockEntity;
import de.marcel1853.crazypc.conduit.ConduitGeometry;
import de.marcel1853.crazypc.conduit.ConduitMenu;
import de.marcel1853.crazypc.conduit.ConduitTypes;
import de.marcel1853.crazypc.conduit.ConnectorSettings;
import de.marcel1853.crazypc.conduit.WiredNetworks;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.core.init.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.Vec3;

/** Spieltests: Tank zu Tank pumpen, Redstone an jeder Leitung, Filter, Verteilung und Upgrade. */
final class ConnectorTests {
    private ConnectorTests() {
    }

    private static final int RED = 14;
    private static final BlockPos A = new BlockPos(1, 1, 2), L1 = new BlockPos(2, 1, 2), L2 = new BlockPos(3, 1, 2), B = new BlockPos(4, 1, 2);

    /** Wasser läuft erst, wenn ein Tank „nur Entnehmen“ hat, und nichts geht verloren; Kühlflüssigkeit bleibt Kühlflüssigkeit. */
    static void tanks(GameTestHelper h) {
        h.setBlock(A, ModBlocks.TANK.get());
        h.setBlock(B, ModBlocks.TANK.get());
        TankBlockEntity a = de.marcel1853.crazypc.gametest.PortTests.be(h, A, TankBlockEntity.class), b = de.marcel1853.crazypc.gametest.PortTests.be(h, B, TankBlockEntity.class);
        ConduitBlockEntity left = ConduitTests.line(h, L1, ConduitTypes.WATER), right = ConduitTests.line(h, L2, ConduitTypes.WATER);
        a.fill(3000);
        h.runAfterDelay(25, () -> {
            h.assertTrue(a.total() == 3000 && b.total() == 0, "Wasser läuft ohne Einstellung");
            left.setBlocked(ConduitTypes.WATER, Direction.WEST, ConduitGeometry.NO_INSERT);
        });
        h.runAfterDelay(100, () -> {
            h.assertTrue(a.total() == 0 && b.total() == 3000, "Tank links " + a.total() + ", rechts " + b.total());
            left.setBlocked(ConduitTypes.WATER, Direction.WEST, ConduitGeometry.NO_EXTRACT);
            right.setBlocked(ConduitTypes.WATER, Direction.EAST, ConduitGeometry.NO_INSERT);
        });
        h.runAfterDelay(180, () -> {
            h.assertTrue(a.total() == 3000 && b.total() == 0, "zurück geht nicht: " + a.total() + "/" + b.total());
            a.drain(3000);
            b.fill(2000, true);
        });
        h.runAfterDelay(240, () -> {
            h.assertTrue(a.total() == 2000 && a.coolant() && b.total() == 0, "Kühlflüssigkeit: " + a.total() + "/" + b.total());
            h.succeed();
        });
    }

    /** Redstone am Leitungsblock schaltet Strom und Netzwerk ein und aus, jede Leitung für sich. */
    static void redstone(GameTestHelper h) {
        h.setBlock(A, ModBlocks.POWER_CELL.get());
        de.marcel1853.crazypc.gametest.PortTests.be(h, A, PowerCellBlockEntity.class).energy.set(400_000);
        ConduitBlockEntity left = ConduitTests.line(h, L1, ConduitTypes.POWER);
        ConduitBlockEntity right = ConduitTests.line(h, L2, ConduitTypes.POWER, RED);
        left.setBlocked(ConduitTypes.POWER, Direction.WEST, ConduitGeometry.NO_INSERT);
        ComputerBlockEntity pc = TestRig.computer(h, B, 9831);
        BlockPos other = new BlockPos(3, 1, 3), lever = new BlockPos(3, 2, 2);
        TestRig.computer(h, other, 9832);
        pc.energy.set(0);
        for (int t : new int[]{ConduitTypes.POWER, RED}) right.editSettings(t, Direction.EAST).redstone = ConnectorSettings.Redstone.WITH_SIGNAL;
        right.settingsChanged();
        h.runAfterDelay(8, () -> {
            h.assertTrue(pc.energy.getAmountAsInt() == 0, "Strom ohne Signal");
            h.assertFalse(sees(h, other, B), "Netzwerk ohne Signal verbunden");
            h.setBlock(lever, Blocks.REDSTONE_BLOCK);
        });
        h.runAfterDelay(16, () -> {
            h.assertTrue(pc.energy.getAmountAsInt() > 0, "kein Strom trotz Signal");
            h.assertTrue(sees(h, other, B), "Netzwerk trotz Signal getrennt");
            h.setBlock(lever, Blocks.AIR);
        });
        h.runAfterDelay(20, () -> {
            h.assertFalse(sees(h, other, B), "Netzwerk bleibt nach dem Signal verbunden");
            h.succeed();
        });
    }

    private static boolean sees(GameTestHelper h, BlockPos from, BlockPos to) {
        return WiredNetworks.reachable(h.getLevel(), h.absolutePos(from), false).contains(h.absolutePos(to));
    }

    /** Farbadapter: Rot geht im Nachbarblock als Schwarz weiter; Gelb bleibt getrennt; Abbau gibt genau einen Adapter zurück. */
    static void adapter(GameTestHelper h) {
        int black = 15, yellow = 4;
        TestRig.computer(h, A, 9841);
        TestRig.computer(h, B, 9842);
        BlockPos other = new BlockPos(3, 1, 1);
        TestRig.computer(h, other, 9843);
        ConduitBlockEntity left = ConduitTests.line(h, L1, RED), right = ConduitTests.line(h, L2, black, yellow);
        right.setBlocked(black, Direction.NORTH, ConduitGeometry.OFF);   // an diesem Computer nur Gelb
        right.setBlocked(yellow, Direction.EAST, ConduitGeometry.OFF);
        h.assertFalse(sees(h, A, B), "Rot und Schwarz ohne Adapter verbunden");
        Player p = h.makeMockPlayer(GameType.SURVIVAL);
        ItemStack stack = new ItemStack(ModItems.CABLE_ADAPTER.get(), 3);
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
        use(h, p, L1, false);
        h.assertTrue(stack.getCount() == 2 && sees(h, A, B) && sees(h, B, A), "Adapter verbindet nicht in beide Richtungen");
        h.assertFalse(sees(h, A, other), "Gelb gehört nicht dazu");
        use(h, p, L1, false);
        h.assertTrue(stack.getCount() == 2, "zweiter Adapter an derselben Kante");
        var reg = h.getLevel().registryAccess();
        ConduitBlockEntity again = (ConduitBlockEntity) BlockEntity.loadStatic(left.getBlockPos(), left.getBlockState(), left.saveWithFullMetadata(reg), reg);
        h.assertTrue(again.saveWithFullMetadata(reg).equals(left.saveWithFullMetadata(reg)) && left.saveWithFullMetadata(reg).contains("Adapters"), "Adapter geht beim Speichern verloren");
        use(h, p, L2, true);
        h.assertFalse(sees(h, A, B), "Adapter entfernt, aber noch verbunden");
        h.assertItemEntityCountIs(ModItems.CABLE_ADAPTER.get(), L1, 3, 1);
        use(h, p, L2, false);
        h.assertTrue(sees(h, A, B), "vom schwarzen Kabel aus geht es nicht");
        right.remove(black);
        h.assertFalse(sees(h, A, B), "Kabel weg, aber noch verbunden");
        h.assertItemEntityCountIs(ModItems.CABLE_ADAPTER.get(), L1, 3, 2);
        right.add(black);
        h.assertFalse(sees(h, A, B), "neues Kabel erbt den alten Adapter");
        use(h, p, L1, false);
        h.setBlock(L2, Blocks.AIR);
        h.assertItemEntityCountIs(ModItems.CABLE_ADAPTER.get(), L1, 3, 3);
        h.assertFalse(left.saveWithFullMetadata(reg).contains("Adapters"), "halber Adapter bleibt übrig");
        h.succeed();
    }

    /** Rechtsklick von oben auf das Netzwerkkabel des Blocks (Platz 3). */
    private static void use(GameTestHelper h, Player p, BlockPos pos, boolean sneak) {
        float[] at = ConduitGeometry.point(3);
        Vec3 target = Vec3.atLowerCornerOf(h.absolutePos(pos)).add(0.5, at[1] / 16.0, at[2] / 16.0);
        double side = Math.signum(at[2] - 8);
        p.setPos(target.x, target.y - p.getEyeHeight(), target.z + side * 2);
        p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target);
        p.setShiftKeyDown(sneak);
        p.getMainHandItem().useOn(new net.minecraft.world.item.context.UseOnContext(p, net.minecraft.world.InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(target, Direction.UP, h.absolutePos(pos), false)));
    }

    /** Filter im Fenster setzen (nichts wird verbraucht), Upgrade beschleunigt, „nächstes“ füllt nur das nahe Ziel. */
    static void filter(GameTestHelper h) {
        BlockPos near = new BlockPos(2, 1, 3);
        for (BlockPos p : new BlockPos[]{A, B, near}) h.setBlock(p, Blocks.CHEST);
        ChestBlockEntity from = de.marcel1853.crazypc.gametest.PortTests.be(h, A, ChestBlockEntity.class), far = de.marcel1853.crazypc.gametest.PortTests.be(h, B, ChestBlockEntity.class),
                close = de.marcel1853.crazypc.gametest.PortTests.be(h, near, ChestBlockEntity.class);
        ConduitBlockEntity left = ConduitTests.line(h, L1, ConduitTypes.ITEMS);
        ConduitTests.line(h, L2, ConduitTypes.ITEMS);
        Player p = h.makeMockPlayer(GameType.SURVIVAL);
        Vec3 at = Vec3.atCenterOf(h.absolutePos(L1));
        p.setPos(at.x, at.y, at.z - 2);
        int slot = left.slotOf(ConduitTypes.ITEMS);
        ConduitMenu menu = new ConduitMenu(1, p.getInventory(), left, Direction.WEST, slot);
        menu.setCarried(new ItemStack(Items.IRON_INGOT, 7));
        menu.clicked(0, 0, ClickType.PICKUP, p);
        h.assertTrue(menu.getCarried().getCount() == 7 && menu.getSlot(0).getItem().getCount() == 1, "Filter verbraucht das Item");
        menu.clicked(0, 0, ClickType.QUICK_CRAFT, p);
        menu.clicked(0, 0, ClickType.THROW, p);
        h.assertTrue(menu.getSlot(0).hasItem() && menu.getCarried().getCount() == 7, "Filteritem lässt sich herausholen");
        menu.setCarried(ItemStack.EMPTY);
        ItemStack ups = new ItemStack(ModItems.CONDUIT_UPGRADES.get(1).get(), 2);
        p.getInventory().setItem(9, ups);
        menu.clicked(ConnectorSettings.SIZE, 0, ClickType.QUICK_MOVE, p);
        h.assertTrue(ConnectorSettings.tier(menu.getSlot(ConnectorSettings.UPGRADE).getItem()) == 2
                && menu.getSlot(ConnectorSettings.UPGRADE).getItem().getCount() == 1 && p.getInventory().getItem(9).getCount() == 1, "Upgrade nicht eingesetzt");
        p.getInventory().setItem(10, new ItemStack(ModItems.PIPE_COMPUTER.get()));
        menu.clicked(ConnectorSettings.SIZE + 1, 0, ClickType.QUICK_MOVE, p);
        h.assertTrue(left.settings(slot, Direction.WEST).controller() && ConnectorSettings.tier(menu.getSlot(ConnectorSettings.UPGRADE).getItem()) == 2, "Mini-PC passt nicht neben das Upgrade");
        menu.clickMenuButton(p, ConduitMenu.button(slot, ConduitMenu.SPREAD));
        h.assertTrue(menu.spread() == ConnectorSettings.Spread.NEAREST, "Verteilung nicht umgestellt");
        var reg = h.getLevel().registryAccess();
        ConduitBlockEntity again = (ConduitBlockEntity) BlockEntity.loadStatic(left.getBlockPos(), left.getBlockState(), left.saveWithFullMetadata(reg), reg);
        ConnectorSettings kept = again.editSettings(ConduitTypes.ITEMS, Direction.WEST);
        h.assertTrue(kept.spread == ConnectorSettings.Spread.NEAREST && kept.items.get(0).is(Items.IRON_INGOT)
                && ConnectorSettings.tier(kept.items.get(ConnectorSettings.UPGRADE)) == 2, "Einstellungen gehen beim Speichern verloren");
        // Bis 0.0.2 steckte der Mini-PC im Upgrade-Platz
        kept.items.set(ConnectorSettings.UPGRADE, new ItemStack(ModItems.PIPE_COMPUTER.get()));
        kept.items.set(ConnectorSettings.COMPUTER, ItemStack.EMPTY);
        ConduitBlockEntity old = (ConduitBlockEntity) BlockEntity.loadStatic(left.getBlockPos(), left.getBlockState(), again.saveWithFullMetadata(reg), reg);
        h.assertTrue(old.settings(slot, Direction.WEST).controller() && old.settings(slot, Direction.WEST).items.get(ConnectorSettings.UPGRADE).isEmpty(), "alter Mini-PC geht verloren");
        from.setItem(0, new ItemStack(Items.DIRT, 20));
        from.setItem(1, new ItemStack(Items.IRON_INGOT, 64));
        from.setItem(2, new ItemStack(Items.IRON_INGOT, 64));
        left.setBlocked(ConduitTypes.ITEMS, Direction.WEST, ConduitGeometry.NO_INSERT);
        h.runAfterDelay(14, () -> {   // 16-fach: 128 Stück in einem Schritt statt 8
            h.assertTrue(close.countItem(Items.IRON_INGOT) == 128 && far.isEmpty(), "nah " + close.countItem(Items.IRON_INGOT) + ", fern " + far.countItem(Items.IRON_INGOT));
            h.assertTrue(from.countItem(Items.DIRT) == 20, "Filter lässt Erde durch");
            menu.clickMenuButton(p, ConduitMenu.button(slot, ConduitMenu.DENY));
            from.setItem(1, new ItemStack(Items.IRON_INGOT, 5));
        });
        h.runAfterDelay(30, () -> {
            h.assertTrue(from.countItem(Items.DIRT) == 0 && from.countItem(Items.IRON_INGOT) == 5, "umgekehrter Filter falsch");
            left.remove(ConduitTypes.ITEMS);
            h.assertItemEntityCountIs(ModItems.CONDUIT_UPGRADES.get(1).get(), L1, 2, 1);
            h.succeed();
        });
    }
}
