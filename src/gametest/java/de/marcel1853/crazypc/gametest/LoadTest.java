package de.marcel1853.crazypc.gametest;

import com.sun.management.OperatingSystemMXBean;
import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.block.ComputerBlockEntity;
import de.marcel1853.crazypc.block.MonitorBlock;
import de.marcel1853.crazypc.block.MonitorBlockEntity;
import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.computer.PartKind;
import de.marcel1853.crazypc.core.init.ModBlocks;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Leistungstest für den Server: viele Computer mit verschiedenen Programmen, gemessen wird die Dauer eines Ticks.
 * Läuft nur auf Wunsch: CRAZYPC_TESTS=crazypc:leistung ./gradlew --offline runGameTestServer
 */
final class LoadTest {
    private static final int COUNT = 100, WARMUP = 80, MEASURE = 160, PACE_MS = 25;

    private record Phase(String name, String program, int monW, int monH) {
    }

    private static final Phase[] PHASES = {
            new Phase("ohne Computer", null, 0, 0),
            new Phase("Shell wartet", "", 0, 0),
            new Phase("rechnet dauernd", "local x = 1 while true do x = math.sin(x) + 1 end", 0, 0),
            new Phase("druckt dauernd", "local i = 0 while true do i = i + 1 print('Zeile ' .. i) sleep(0.05) end", 0, 0),
            new Phase("Monitor 2x2 Text", """
                    sleep(0.5) local m = peripheral.wrap('top') local i = 0
                    while true do i = i + 1 m.setCursorPos(1, i % 10 + 1) m.write('Zeile ' .. i .. ' läuft') sleep(0.05) end""", 2, 2),
            new Phase("Monitor 4x3 Grafik", """
                    sleep(0.5) gpu.bind('top') local w, h = gpu.getResolution() local i = 0
                    while true do i = i + 7 gpu.clear(colors.black)
                      for k = 1, 8 do gpu.fillRect((i * k) % w + 1, (i + k * 30) % h + 1, 40, 30, 2 ^ k) end
                      gpu.drawCircle(w // 2, h // 2, i % 100, colors.red) sleep(0.05) end""", 4, 3),
            new Phase("ui-Programm auf Monitor", """
                    sleep(0.5) local ui = require('ui') local app = ui.new('top') local v = 0
                    local b = app:progress{x = 2, y = 2, w = 30, max = 100} local k = app:knob{x = 2, y = 4}
                    app:every(0.1, function() v = (v + 3) % 100 b:set{value = v} k:set{value = v} end) app:run()""", 4, 3),
    };

    private LoadTest() {
    }

    static void run(GameTestHelper h) {
        if (System.getenv("CRAZYPC_TESTS") == null) {
            h.succeed();
            return;
        }
        var level = h.getLevel();
        BlockPos base = h.absolutePos(new BlockPos(0, 1, 0)).above(20);
        for (int x = -1; x <= 5; x++) for (int z = -1; z <= 5; z++) {
            ChunkPos c = ChunkPos.containing(base.offset(x * 16, 0, z * 16));
            level.setChunkForced(c.x(), c.z(), true);
        }
        List<Long> times = new ArrayList<>();
        long[] start = {0, 0};
        Consumer<ServerTickEvent.Pre> pre = e -> start[0] = System.nanoTime();
        Consumer<ServerTickEvent.Post> post = e -> {
            long t = System.nanoTime() - start[0];
            times.add(t);
            try {
                Thread.sleep(Math.max(0, PACE_MS - t / 1_000_000));   // sonst rast der Testserver ohne Pause
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
        };
        NeoForge.EVENT_BUS.addListener(ServerTickEvent.Pre.class, pre);
        NeoForge.EVENT_BUS.addListener(ServerTickEvent.Post.class, post);
        var os = (OperatingSystemMXBean) ManagementFactory.getOperatingSystemMXBean();
        List<ComputerBlockEntity> pcs = new ArrayList<>();
        StringBuilder report = new StringBuilder("\nLEISTUNG, " + COUNT + " Computer, Tick in ms (50 = volle Zeit bei 20 TPS)\n");
        int[] phase = {-1}, ticks = {0};
        long[] cpu = {0, 0};
        h.onEachTick(() -> {
            if (ticks[0] == 20) pcs.forEach(p -> p.getComputer().turnOn());   // erst laden lassen
            if (ticks[0] == WARMUP) {
                times.clear();
                cpu[0] = os.getProcessCpuTime();
                cpu[1] = System.nanoTime();
            }
            if (phase[0] < 0 || ticks[0]++ == WARMUP + MEASURE) {
                if (phase[0] >= 0) {
                    long running = pcs.stream().filter(p -> p.getComputer().getState() == Computer.State.RUNNING).count();
                    report.append(line(PHASES[phase[0]].name, times, (double) (os.getProcessCpuTime() - cpu[0]) / (System.nanoTime() - cpu[1])))
                            .append(String.format(Locale.ROOT, "  laufen %d  Bild %d B%n", running, bytes(pcs)));
                    pcs.stream().filter(p -> p.getComputer().getState() != Computer.State.RUNNING).findFirst()
                            .ifPresent(p -> report.append("    steht: ").append(TestRig.screen(p.getComputer().terminal).strip()).append('\n'));
                }
                clear(h, base, pcs);
                if (++phase[0] == PHASES.length) {
                    NeoForge.EVENT_BUS.unregister(pre);
                    NeoForge.EVENT_BUS.unregister(post);
                    CrazyPC.LOGGER.info(report.toString());
                    h.succeed();
                    phase[0] = 0;
                    ticks[0] = Integer.MIN_VALUE;
                    return;
                }
                build(h, base, pcs, PHASES[phase[0]]);
                ticks[0] = 0;
            }
        });
    }

    private static void build(GameTestHelper h, BlockPos base, List<ComputerBlockEntity> pcs, Phase p) {
        if (p.program == null) return;
        var level = h.getLevel();
        for (int i = 0; i < COUNT; i++) {
            BlockPos at = base.offset(i % 10 * 6, 0, i / 10 * 5);
            level.setBlock(at.below(), ModBlocks.CREATIVE_ENERGY.get().defaultBlockState(), 3);
            level.setBlock(at, ModBlocks.COMPUTER.get().defaultBlockState(), 3);
            ComputerBlockEntity be = (ComputerBlockEntity) level.getBlockEntity(at);
            var parts = be.getParts();
            parts.setItem(ComputerBlockEntity.SLOT_CPU, TestRig.part(PartKind.CPU_3));
            parts.setItem(ComputerBlockEntity.SLOT_RAM1, TestRig.part(PartKind.RAM_2));
            var ssd = TestRig.part(PartKind.SSD);
            ssd.set(de.marcel1853.crazypc.core.init.ModComponents.DRIVE_ID.get(), 20000 + i);
            parts.setItem(ComputerBlockEntity.SLOT_STORAGE, ssd);
            parts.setItem(4, TestRig.part(PartKind.HEATSINK));
            parts.setItem(6, TestRig.part(PartKind.GPU_2));
            TestRig.writeFile(h, 20000 + i, "startup.lua", p.program);
            for (int x = 0; x < p.monW; x++) for (int y = 0; y < p.monH; y++) {
                level.setBlock(at.offset(x, 1 + y, 0), ModBlocks.ADVANCED_EXPANDABLE_MONITOR.get().defaultBlockState()
                        .setValue(MonitorBlock.FACING, Direction.SOUTH), 3);
            }
            pcs.add(be);
        }
    }

    private static void clear(GameTestHelper h, BlockPos base, List<ComputerBlockEntity> pcs) {
        for (ComputerBlockEntity p : pcs) {
            p.getComputer().shutdown();
            p.getParts().clearContent();   // sonst liegen die Teile als Items herum und zählen mit
            for (int y = 3; y >= -1; y--) for (int x = 0; x < 4; x++) {
                h.getLevel().setBlock(p.getBlockPos().offset(x, y, 0), Blocks.AIR.defaultBlockState(), 2);
            }
        }
        pcs.clear();
    }

    /** Größe eines Monitorbilds im Paket. */
    private static int bytes(List<ComputerBlockEntity> pcs) {
        if (pcs.isEmpty() || !(pcs.getFirst().getLevel().getBlockEntity(pcs.getFirst().getBlockPos().above()) instanceof MonitorBlockEntity m)) return 0;
        MonitorBlockEntity o = m.getOrigin();
        if (o == null || o.terminal == null) return 0;
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        o.terminal.write(buf);
        return buf.readableBytes();
    }

    private static String line(String name, List<Long> times, double cores) {
        double[] ms = times.stream().mapToDouble(t -> t / 1e6).sorted().toArray();
        return String.format(Locale.ROOT, "%-26s Mittel %6.2f  Median %6.2f  95%% %6.2f  max %6.2f  Kerne %.1f", name,
                Arrays.stream(ms).average().orElse(0), ms[ms.length / 2], ms[ms.length * 95 / 100], ms[ms.length - 1], cores);
    }
}
