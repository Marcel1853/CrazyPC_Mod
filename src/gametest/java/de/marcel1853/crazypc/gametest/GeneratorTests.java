package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.GeneratorBlock;
import de.marcel1853.crazypc.block.GeneratorBlockEntity;
import de.marcel1853.crazypc.block.PowerCellBlockEntity;
import de.marcel1853.crazypc.core.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Spieltests für den Kohlegenerator. */
final class GeneratorTests {
    private GeneratorTests() {
    }

    private static final BlockPos POS = new BlockPos(2, 1, 2);

    private static GeneratorBlockEntity place(GameTestHelper h, int coal) {
        h.setBlock(POS, ModBlocks.GENERATOR.get());
        GeneratorBlockEntity be = de.marcel1853.crazypc.gametest.PortTests.be(h, POS, GeneratorBlockEntity.class);
        if (coal > 0) be.setItem(0, new ItemStack(Items.COAL, coal));
        return be;
    }

    /** Kohle rein → brennt, leuchtet, erzeugt Strom; Brenndauer wie im Ofen (1600 Ticks). */
    static void kohle(GameTestHelper h) {
        GeneratorBlockEntity be = place(h, 2);
        h.runAfterDelay(20, () -> {
            h.assertTrue(be.isBurning(), "brennt nicht");
            h.assertTrue(h.getBlockState(POS).getValue(GeneratorBlock.ON), "leuchtet nicht");
            h.assertTrue(be.getItem(0).getCount() == 1, "Kohle: " + be.getItem(0).getCount());
            int e = be.energy.getAmountAsInt();
            h.assertTrue(e >= 18 * GeneratorBlockEntity.RATE && e <= 21 * GeneratorBlockEntity.RATE, "Strom: " + e);
            h.succeed();
        });
    }

    /** Gibt Strom an eine Powercell daneben ab. */
    static void abgabe(GameTestHelper h) {
        place(h, 1);
        h.setBlock(POS.east(), ModBlocks.POWER_CELL.get());
        h.succeedWhen(() -> h.assertTrue(de.marcel1853.crazypc.gametest.PortTests.be(h, POS.east(), PowerCellBlockEntity.class).energy.getAmountAsInt() > 0,
                "Powercell leer"));
    }

    /** Voller Puffer → keine Kohle verbrennen. */
    static void voll(GameTestHelper h) {
        GeneratorBlockEntity be = place(h, 3);
        be.energy.set(GeneratorBlockEntity.CAPACITY);
        h.runAfterDelay(20, () -> {
            h.assertTrue(be.getItem(0).getCount() == 3, "Kohle verbrannt: " + be.getItem(0).getCount());
            h.assertFalse(h.getBlockState(POS).getValue(GeneratorBlock.ON), "läuft trotz vollem Puffer");
            h.succeed();
        });
    }
}
