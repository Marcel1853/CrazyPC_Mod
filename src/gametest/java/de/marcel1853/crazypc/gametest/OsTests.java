package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.network.FsNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;

import java.util.List;

/** Daten, die CrazyOS vom Server abfragt. */
final class OsTests {
    private OsTests() {
    }

    /** Die Geräteliste zeigt angeschlossene Geräte und merkt, wenn eines entfernt wird. */
    static void geraete(GameTestHelper h) {
        BlockPos pc = new BlockPos(3, 1, 3);
        ComputerBlockEntity be = TestRig.computer(h, pc, 9796);
        TestRig.power(h, pc);
        h.setBlock(pc.east(), ModBlocks.SPEAKER.get());
        boolean[] seen = new boolean[1];
        h.onEachTick(() -> {
            if (!be.getComputer().isOn()) be.getComputer().turnOn();
        });
        h.succeedWhen(() -> {
            List<String> l = FsNetwork.devices(be.getComputer());
            boolean speaker = l.stream().anyMatch(s -> s.endsWith("|speaker"));
            if (!seen[0]) {
                h.assertTrue(speaker, "Lautsprecher fehlt: " + l);
                seen[0] = true;
                h.setBlock(pc.east(), net.minecraft.world.level.block.Blocks.AIR);
            }
            h.assertTrue(!speaker, "Lautsprecher noch da: " + l);
        });
    }
}
