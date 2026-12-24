package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.core.init.ModBlocks;
import de.marcel1853.crazypc.rail.RailStopBlock;
import de.marcel1853.crazypc.security.PlayerRef;
import de.marcel1853.crazypc.showcase.Showcase;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Die Ausstellung, weit weg von den anderen Tests: jede Zeile des Bauplans klappt, jedes Programm läuft, die Lore dreht Runden. */
final class ShowcaseTests {
    private ShowcaseTests() {
    }

    static void bauen(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        BlockPos at = new BlockPos(6000, l.getMaxY() - 40, 6000);
        List<String> said = new ArrayList<>();
        Showcase s = new Showcase(l, at, new PlayerRef(UUID.randomUUID(), "Tester"), false, (k, a) -> said.add(k));
        Showcase.start(s);
        List<ChunkPos> held = new ArrayList<>();
        BlockPos sensor = at.offset(33, 0, -41);
        h.startSequence().thenWaitUntil(() -> check(h, s.done, "noch nicht fertig"))
                .thenExecute(() -> {
                    check(h, said.equals(List.of("done")) && s.failed.isEmpty(), said + " " + s.failed.size() + ": " + (s.failed.isEmpty() ? "" : s.failed.getFirst()));
                })
                // Nach dem Bauen entlädt das Gebiet, wenn niemand da ist. Danach müssen die Computer von selbst weiterlaufen.
                .thenWaitUntil(() -> check(h, !l.isLoaded(sensor), "noch geladen"))
                .thenExecute(() -> {
                    ChunkPos.rangeClosed(ChunkPos.containing(at.offset(-40, 0, -116)), ChunkPos.containing(at.offset(40, 0, 7))).forEach(c -> {
                        if (l.setChunkForced(c.x(), c.z(), true)) held.add(c);
                    });
                })
                .thenExecuteAfter(500, () -> {
                    int on = 0;
                    StringBuilder bad = new StringBuilder();
                    for (BlockPos p : BlockPos.betweenClosed(at.offset(-40, 0, -116), at.offset(40, 2, 7)))
                        if (l.getBlockEntity(p) instanceof ComputerBlockEntity be && be.getComputer().isOn()) {
                            on++;
                            String text = TestRig.screen(be.getComputer().terminal);
                            if (text.contains(".lua:") || text.contains("nicht gefunden") || text.contains("not found")) bad.append(p.subtract(at)).append(text).append(" || ");
                            System.out.println("PC " + p.subtract(at).toShortString() + " " + text);
                        }
                    var count = l.getBlockEntity(sensor).saveWithoutMetadata(l.registryAccess()).getIntOr("Count", 0);
                    held.forEach(c -> l.setChunkForced(c.x(), c.z(), false));
                    check(h, bad.isEmpty(), bad.toString());
                    check(h, on == 18, "Computer an: " + on);
                    check(h, l.getBlockState(at.offset(26, 0, -37)).getBlock() instanceof RailStopBlock && count >= 1, "Runden: " + count);
                }).thenSucceed();
    }

    private static void check(GameTestHelper h, boolean ok, String text) {
        if (!ok) throw h.assertionException(Component.literal(text));
    }
}
