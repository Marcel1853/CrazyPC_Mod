package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.AmbientGeneratorBlock;
import de.marcel1853.crazypc.block.AmbientGeneratorBlockEntity;
import de.marcel1853.crazypc.block.GeneratorBlock;
import de.marcel1853.crazypc.block.GeneratorBlockEntity;
import de.marcel1853.crazypc.block.PowerCellBlockEntity;
import de.marcel1853.crazypc.core.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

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

    /** Voller Puffer, ein Gerät zieht ständig ein wenig: bleibt an, ohne zu flackern, und geht danach aus. */
    static void ruhig(GameTestHelper h) {
        GeneratorBlockEntity be = place(h, 3);
        be.energy.set(GeneratorBlockEntity.CAPACITY);
        int[] tick = new int[1], changes = new int[1];
        boolean[] last = new boolean[1];
        h.onEachTick(() -> {
            if (tick[0]++ < 100) be.energy.set(be.energy.getAmountAsInt() - 20);
            boolean on = h.getBlockState(POS).getValue(GeneratorBlock.ON);
            if (on != last[0]) changes[0]++;
            last[0] = on;
        });
        h.runAfterDelay(90, () -> h.assertTrue(last[0] && changes[0] == 1, "flackert: " + changes[0] + " Wechsel"));
        h.runAfterDelay(120 + GeneratorBlockEntity.HOLD, () -> {
            h.assertTrue(!last[0] && changes[0] == 2, "geht nicht aus: " + changes[0] + " Wechsel");
            h.assertTrue(be.getItem(0).getCount() == 2, "Kohle: " + be.getItem(0).getCount());
            h.succeed();
        });
    }

    /** Zu wenig Strom: Maschine und Funkgerät bekommen nur einen Teil und dürfen trotzdem nicht flackern. */
    static void knapp(GameTestHelper h) {
        BlockPos radio = POS.east(3);
        h.setBlock(POS, de.marcel1853.crazypc.core.init.ModResources.MACHINES.get(de.marcel1853.crazypc.machine.MachineKind.CRUSHER).get());
        var mill = (de.marcel1853.crazypc.machine.MachineBlockEntity) h.getBlockEntity(POS);
        mill.setItem(0, new ItemStack(Items.RAW_IRON, 8));
        h.setBlock(radio, ModBlocks.RADIO_MODEM.get());
        var station = (de.marcel1853.crazypc.enet.RadioBlockEntity) h.getBlockEntity(radio);
        int[] tick = new int[1], changes = new int[2];
        boolean[] last = new boolean[2];
        h.onEachTick(() -> {
            mill.energy.set(mill.energy.getAmountAsInt() + mill.kind().usage / 4);
            if (tick[0]++ % 2 == 0) station.energy.set(station.energy.getAmountAsInt() + station.drain());   // die Hälfte des Verbrauchs
            boolean[] on = {h.getBlockState(POS).getValue(de.marcel1853.crazypc.machine.MachineBlock.ON), station.isActive()};
            for (int i = 0; i < 2; i++) {
                if (on[i] != last[i]) changes[i]++;
                last[i] = on[i];
            }
        });
        h.runAfterDelay(300, () -> {
            h.assertTrue(last[0] && changes[0] == 1 && mill.progress() > 50, "Mahlwerk: " + changes[0] + " Wechsel, Fortschritt " + mill.progress());
            h.assertTrue(changes[1] >= 1 && changes[1] <= 3, "Funkgerät: " + changes[1] + " Wechsel");
            h.succeed();
        });
    }

    /** Wärmegenerator: Magma und Lava bringen Strom, Wasser kühlt, die Grenze hält, Strom fließt weiter. */
    static void waerme(GameTestHelper h) {
        h.assertTrue(AmbientGeneratorBlockEntity.heatRate(20) == 0 && AmbientGeneratorBlockEntity.heatRate(1_240) == 200
                && AmbientGeneratorBlockEntity.heatRate(9_000) == 200 && AmbientGeneratorBlockEntity.heatRate(640) == 100, "Kennlinie");
        BlockPos pos = new BlockPos(4, 2, 2);
        for (int x = 3; x <= 5; x++) for (int z = 1; z <= 3; z++) h.setBlock(new BlockPos(x, 1, z), Blocks.MAGMA_BLOCK);
        h.setBlock(pos.west(), Blocks.LAVA_CAULDRON);
        h.setBlock(pos, ModBlocks.HEAT_GENERATOR.get());
        AmbientGeneratorBlockEntity be = PortTests.be(h, pos, AmbientGeneratorBlockEntity.class);
        int[] warm = new int[1];
        h.runAfterDelay(45, () -> {
            warm[0] = be.value();
            h.assertTrue(be.rate() > 0 && be.rate() == AmbientGeneratorBlockEntity.heatRate(warm[0]), "Leistung " + be.rate() + " bei " + warm[0]);
            h.assertTrue(h.getBlockState(pos).getValue(AmbientGeneratorBlock.ON) && be.energy.getAmountAsInt() > 0, "läuft nicht");
            h.setBlock(pos.above(), Blocks.PACKED_ICE);   // normales Eis könnte neben der Lava schmelzen
            h.setBlock(pos.east(), ModBlocks.POWER_CELL.get());
        });
        h.runAfterDelay(90, () -> {
            h.assertTrue(be.value() == warm[0] - 20, "Eis kühlt nicht: " + warm[0] + " → " + be.value());
            h.assertTrue(PortTests.be(h, new BlockPos(5, 2, 2), PowerCellBlockEntity.class).energy.getAmountAsInt() > 0, "Powercell leer");
            h.succeed();
        });
    }

    /** Leere-Generator: über festem Boden nichts, im End über dem Abgrund volle Leistung. */
    static void leere(GameTestHelper h) {
        h.assertTrue(AmbientGeneratorBlockEntity.voidRate(100) == 200 && AmbientGeneratorBlockEntity.voidRate(25) == 50, "Kennlinie");
        h.setBlock(POS, ModBlocks.VOID_GENERATOR.get());
        var end = h.getLevel().getServer().getLevel(net.minecraft.world.level.Level.END);
        h.assertTrue(end != null, "kein End");
        BlockPos p = new BlockPos(20_008, 60, 20_008);
        end.getChunk(p);
        for (BlockPos b : BlockPos.betweenClosed(p.offset(-1, -p.getY() + end.getMinBuildHeight(), -1), p.offset(1, 0, 1))) end.setBlock(b, Blocks.AIR.defaultBlockState(), 2);
        end.setBlock(p, ModBlocks.VOID_GENERATOR.get().defaultBlockState(), 3);
        var be = (AmbientGeneratorBlockEntity) end.getBlockEntity(p);
        h.runAfterDelay(45, () -> {
            AmbientGeneratorBlockEntity here = PortTests.be(h, POS, AmbientGeneratorBlockEntity.class);
            h.assertTrue(here.rate() == 0 && !h.getBlockState(POS).getValue(AmbientGeneratorBlock.ON), "Strom ohne Abgrund: " + here.rate());
            AmbientGeneratorBlockEntity.serverTick(end, p, end.getBlockState(p), be);
            h.assertTrue(be.rate() == 200, "im End: " + be.rate() + " bei " + be.value() + " %");
            h.succeed();
        });
    }
}
