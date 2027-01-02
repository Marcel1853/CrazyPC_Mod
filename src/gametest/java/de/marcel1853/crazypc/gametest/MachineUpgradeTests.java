package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.core.init.ModItems;
import de.marcel1853.crazypc.core.init.ModResources;
import de.marcel1853.crazypc.machine.MachineBlock;
import de.marcel1853.crazypc.machine.MachineBlockEntity;
import de.marcel1853.crazypc.machine.MachineKind;
import de.marcel1853.crazypc.machine.MachineMenu;
import de.marcel1853.crazypc.machine.MachineUpgrade;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Spieltests für die Upgrades der Maschinen. */
final class MachineUpgradeTests {
    private MachineUpgradeTests() {
    }

    private static final BlockPos P = new BlockPos(2, 1, 2);

    private static MachineBlockEntity place(GameTestHelper h, BlockPos pos, MachineKind kind) {
        h.setBlock(pos, ModResources.MACHINES.get(kind).get());
        MachineBlockEntity be = de.marcel1853.crazypc.gametest.PortTests.be(h, pos, MachineBlockEntity.class);
        be.energy.set(20_000);
        return be;
    }

    private static void upgrade(MachineBlockEntity be, MachineUpgrade u, int count) {
        be.setItem(be.kind().upgradeSlot(u), new ItemStack(ModItems.MACHINE_UPGRADES.get(u).get(), count));
    }

    private static String content(MachineBlockEntity be) {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < be.getContainerSize(); i++) s.append(i).append('=').append(be.getItem(i)).append(' ');
        return s + "Strom " + be.energy.getAmountAsInt();
    }

    private static boolean has(MachineBlockEntity be, int slot, Item item, int count) {
        return be.getItem(slot).is(item) && be.getItem(slot).getCount() == count;
    }

    /** Fünf Reihen mahlen gleichzeitig, auch verschiedene Erze; ohne Upgrade gibt es nur die erste. */
    static void reihen(GameTestHelper h) {
        Item iron = ModResources.MATERIALS.get("iron_dust").get(), copper = ModResources.MATERIALS.get("copper_dust").get();
        MachineBlockEntity be = place(h, P, MachineKind.CRUSHER);
        ItemStack raw = new ItemStack(Items.RAW_IRON);
        h.assertTrue(!be.canPlaceItem(2, raw) && be.getSlotsForFace(Direction.UP).length == 2, "Reihe 2 ohne Upgrade offen");
        upgrade(be, MachineUpgrade.FACTORY, 4);
        h.assertTrue(be.canPlaceItem(8, raw) && !be.canPlaceItem(9, raw) && be.getSlotsForFace(Direction.UP).length == 10
                && !be.canPlaceItem(be.kind().upgradeSlot(MachineUpgrade.SPEED), new ItemStack(ModItems.MACHINE_UPGRADES.get(MachineUpgrade.SPEED).get())), "Plätze falsch");
        be.setItem(0, new ItemStack(Items.RAW_IRON, 4));
        be.setItem(2, new ItemStack(Items.RAW_COPPER));
        h.runAfterDelay(100, () -> be.energy.set(20_000));
        h.runAfterDelay(175, () -> {
            int dust = 0;
            for (int i = 1; i < 10; i += 2) if (be.getItem(i).is(iron)) dust += be.getItem(i).getCount();
            h.assertTrue(dust == 8 && has(be, 3, copper, 2), "nicht gleichzeitig gemahlen: " + content(be));
            // vier Reihen Eisen, eine Kupfer: 160 Ticks mit je 20 FE und 40 % Aufschlag, nach 100 Ticks neu gefüllt
            h.assertTrue(be.energy.getAmountAsInt() == 20_000 - 60 * 5 * 28, "Verbrauch: " + content(be));
            h.assertTrue(h.getBlockState(P).getValue(MachineBlock.FACTORY) && !h.getBlockState(P).getValue(MachineBlock.SPEED), "Lämpchen falsch");
            h.succeed();
        });
    }

    /** Vier Tempo-Upgrades: dreimal so schnell und dreimal so viel Strom je Tick; Stromsparen senkt ihn. */
    static void tempo(GameTestHelper h) {
        MachineBlockEntity be = place(h, P, MachineKind.PRESS), eco = place(h, P.east(3), MachineKind.ASSEMBLER);
        upgrade(be, MachineUpgrade.SPEED, 4);
        be.setItem(0, new ItemStack(Items.IRON_INGOT));
        h.assertTrue(MachineKind.PRESS.usage(0, 0, 0) == 20 && MachineKind.PRESS.usage(4, 0, 0) == 60 && MachineKind.PRESS.usage(0, 2, 0) == 30
                && MachineKind.CRUSHER.usage(0, 4, 0) == 28 && MachineKind.ASSEMBLER.usage(0, 0, 4) == 16, "Verbrauch falsch berechnet");
        h.assertTrue(!MachineKind.ASSEMBLER.upgrades.contains(MachineUpgrade.FACTORY) && eco.getContainerSize() == 9, "Montageautomat nimmt Fabrik-Upgrades");
        upgrade(eco, MachineUpgrade.ECO, 4);
        eco.setItem(0, new ItemStack(ModResources.MATERIALS.get("solder").get()));
        eco.setItem(1, new ItemStack(ModResources.MATERIALS.get("circuit_board_1").get()));
        eco.setItem(2, new ItemStack(ModResources.MATERIALS.get("microchip").get(), 2));
        h.runAfterDelay(40, () -> {
            h.assertTrue(has(be, 1, ModResources.MATERIALS.get("iron_plate").get(), 1) && be.energy.getAmountAsInt() == 20_000 - 27 * 60, "Tempo falsch: " + content(be));
            int ticks = eco.progress();
            h.assertTrue(ticks > 30 && eco.energy.getAmountAsInt() == 20_000 - ticks * 16, "Stromsparen wirkt nicht: " + ticks + ", " + content(eco));
            h.succeed();
        });
    }

    /** Gleichmäßig verteilen, in ganzen Portionen (Quarzstaub braucht 4 Sand); abgeschaltet bleibt alles liegen. */
    static void verteilen(GameTestHelper h) {
        MachineBlockEntity a = place(h, P, MachineKind.CRUSHER), b = place(h, P.east(3), MachineKind.CRUSHER), c = place(h, P.south(3), MachineKind.PRESS);
        for (MachineBlockEntity be : new MachineBlockEntity[]{a, b, c}) be.energy.set(0);
        upgrade(a, MachineUpgrade.FACTORY, 4);
        a.setItem(0, new ItemStack(Items.RAW_GOLD, 64));
        upgrade(b, MachineUpgrade.FACTORY, 2);
        b.setItem(0, new ItemStack(Items.SAND, 10));
        upgrade(c, MachineUpgrade.FACTORY, 2);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        MachineMenu menu = (MachineMenu) c.createMenu(1, p.getInventory(), p);
        h.assertTrue(menu.split() && menu.clickMenuButton(p, MachineMenu.SPLIT) && !menu.split(), "Knopf schaltet nicht");
        c.setItem(0, new ItemStack(Items.IRON_INGOT, 30));
        h.runAfterDelay(3, () -> {
            int[] gold = {13, 13, 13, 13, 12}, sand = {6, 4, 0};
            for (int i = 0; i < 5; i++) h.assertTrue(has(a, i * 2, Items.RAW_GOLD, gold[i]), "Gold ungleich: " + content(a));
            for (int i = 0; i < 3; i++) h.assertTrue(b.getItem(i * 2).getCount() == sand[i], "Sand nicht in Portionen: " + content(b));
            h.assertTrue(has(c, 0, Items.IRON_INGOT, 30) && c.getItem(2).isEmpty(), "verteilt trotz Aus: " + content(c));
            a.setItem(4, new ItemStack(Items.RAW_IRON, 5));
        });
        h.runAfterDelay(6, () -> {
            h.assertTrue(has(a, 4, Items.RAW_IRON, 5) && a.getItem(0).is(Items.RAW_GOLD) && a.getItem(8).is(Items.RAW_GOLD), "fremdes Erz verschoben: " + content(a));
            h.succeed();
        });
    }

    /** Jedes durchgebrannte Teil gibt im Mahlwerk etwas Material zurück, ein Prozessor einen Mikrochip. */
    static void verwerten(GameTestHelper h) {
        MachineBlockEntity be = place(h, P, MachineKind.CRUSHER);
        for (String s : new String[]{"part", "ram", "hdd", "ssd", "nvme", "gpu", "sound_card", "fan", "heatsink", "water_block"}) {
            Item broken = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("crazypc", "broken_" + s));
            h.assertTrue(broken != Items.AIR && be.canPlaceItem(0, new ItemStack(broken)), "Mahlwerk nimmt nicht an: " + s);
        }
        be.setItem(0, new ItemStack(ModItems.BROKEN_PART.get()));
        h.runAfterDelay(205, () -> {
            h.assertTrue(has(be, 1, ModResources.MATERIALS.get("microchip").get(), 1), "kein Mikrochip: " + content(be));
            h.succeed();
        });
    }

    /** Umschalt-Klick, Höchstzahl je Sorte, und beim Herausnehmen geht der Inhalt der Reihe an den Spieler. */
    static void fenster(GameTestHelper h) {
        MachineBlockEntity be = place(h, P, MachineKind.PRESS);
        be.energy.set(0);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        MachineMenu menu = (MachineMenu) be.createMenu(1, p.getInventory(), p);
        p.setPos(net.minecraft.world.phys.Vec3.atCenterOf(h.absolutePos(P.above())));   // zu weit weg schließt sich das Fenster
        p.containerMenu = menu;
        int first = be.getContainerSize(), up = be.kind().upgradeSlot(MachineUpgrade.FACTORY);
        p.getInventory().setItem(9, new ItemStack(ModItems.MACHINE_UPGRADES.get(MachineUpgrade.FACTORY).get(), 5));
        p.getInventory().setItem(10, new ItemStack(Items.COPPER_INGOT, 9));
        menu.quickMoveStack(p, first);
        h.assertTrue(be.getItem(up).getCount() == 2 && p.getInventory().getItem(9).getCount() == 3 && menu.lanes() == 3, "Höchstzahl falsch: " + content(be));
        menu.quickMoveStack(p, first + 1);
        h.assertTrue(has(be, 0, Items.COPPER_INGOT, 9) && be.getItem(2).isEmpty(), "Umschalt-Klick falsch: " + content(be));
        h.runAfterDelay(3, () -> {
            h.assertTrue(has(be, 0, Items.COPPER_INGOT, 3) && has(be, 2, Items.COPPER_INGOT, 3) && has(be, 4, Items.COPPER_INGOT, 3), "nicht verteilt: " + content(be));
            be.setItem(5, new ItemStack(Items.STONE, 7));
            menu.quickMoveStack(p, up);
        });
        h.runAfterDelay(6, () -> {
            h.assertTrue(has(be, 0, Items.COPPER_INGOT, 3) && be.getItem(2).isEmpty() && be.getItem(4).isEmpty() && be.getItem(5).isEmpty(), "Reihen nicht geleert: " + content(be));
            h.assertTrue(p.getInventory().countItem(Items.COPPER_INGOT) == 6 && p.getInventory().countItem(Items.STONE) == 7, "Inhalt verloren: " + p.getInventory().countItem(Items.COPPER_INGOT));
            h.succeed();
        });
    }
}
