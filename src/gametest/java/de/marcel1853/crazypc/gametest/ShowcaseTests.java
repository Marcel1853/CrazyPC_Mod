package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.block.MonitorBlockEntity;
import de.marcel1853.crazypc.block.MonitorTouch;
import de.marcel1853.crazypc.rail.RailSwitch;
import de.marcel1853.crazypc.rail.RailStopBlock;
import de.marcel1853.crazypc.security.PlayerRef;
import de.marcel1853.crazypc.showcase.Showcase;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.phys.Vec3;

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
        Player player = h.makeMockPlayer(GameType.CREATIVE);
        boolean[] branch = new boolean[1];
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
                        }
                    var count = l.getBlockEntity(sensor).saveWithoutMetadata(l.registryAccess()).getIntOr("Count", 0);
                    check(h, bad.isEmpty(), bad.toString());
                    check(h, on == 18, "Computer an: " + on);
                    check(h, l.getBlockState(at.offset(26, 0, -37)).getBlock() instanceof RailStopBlock && count >= 1, "Runden: " + count);
                    // Der Bildschirm der Bahn hängt doppelt am Computer (oben drauf und über die Leitung): Antippen muss trotzdem gehen
                    tap(l, player, at.offset(25, 1, -42), 1, 4, 7);        // Automatik aus
                    MonitorTouch.input(l, player, at, Vec3.ZERO, MonitorTouch.UP, 0);
                    tap(l, player, at.offset(-18, 1, -42), 1.5, 24, 6);    // Fässer: 8 nach rechts
                    MonitorTouch.input(l, player, at, Vec3.ZERO, MonitorTouch.UP, 0);
                })
                .thenExecuteAfter(30, () -> {
                    branch[0] = branch(l, at);
                    tap(l, player, at.offset(25, 1, -42), 1, 6, 10);       // Weiche
                    MonitorTouch.input(l, player, at, Vec3.ZERO, MonitorTouch.UP, 0);
                })
                .thenExecuteAfter(30, () -> {
                    boolean now = branch(l, at);
                    int right = l.getBlockEntity(at.offset(-12, 0, -41)) instanceof BarrelBlockEntity b ? b.countItem(Items.DIAMOND) : -1;
                    held.forEach(c -> l.setChunkForced(c.x(), c.z(), false));
                    check(h, now != branch[0], "Antippen der Leitstelle stellt die Weiche nicht");
                    check(h, right == 8, "Diamanten im rechten Fass: " + right);
                }).thenSucceed();
    }

    private static boolean branch(ServerLevel l, BlockPos at) {
        return l.getBlockEntity(at.offset(29, 0, -41)) instanceof RailSwitch w && w.branch();
    }

    /** Tippt ein Zeichenfeld (ab 1) auf einem 3 × 2 großen Monitor an, der nach Süden zeigt; low = Block unten links. */
    private static void tap(ServerLevel l, Player p, BlockPos low, double scale, int x, int y) {
        Vec3 hit = new Vec3(low.getX() + MonitorBlockEntity.BORDER + (x - 0.5) * MonitorBlockEntity.CELL_W * scale,
                low.getY() + 2 - MonitorBlockEntity.BORDER - (y - 0.5) * MonitorBlockEntity.CELL_H * scale, low.getZ() + 1);
        if (l.getBlockEntity(BlockPos.containing(hit.x, hit.y, low.getZ())) instanceof MonitorBlockEntity m) MonitorTouch.touch(m, hit, p);
    }

    private static void check(GameTestHelper h, boolean ok, String text) {
        if (!ok) throw h.assertionException(Component.literal(text));
    }
}
