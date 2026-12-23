package de.marcel1853.crazypc.gametest;

import com.sun.management.OperatingSystemMXBean;
import de.marcel1853.crazypc.CrazyPC;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/** Misst nacheinander die Tickdauer mehrerer Aufbauten und schreibt eine Tabelle ins Log. */
final class LoadMeter {
    private static final int BOOT = 20, WARMUP = 100, MEASURE = 200, PACE_MS = 20;

    /** Ein Aufbau: bauen, nach {@link #BOOT} Ticks einschalten, am Ende eine Info-Zeile liefern und abräumen. */
    interface Case {
        String name();

        void build(BlockPos base);

        void boot();

        String info();

        void clear();
    }

    private LoadMeter() {
    }

    static boolean wanted() {
        return System.getenv("CRAZYPC_TESTS") != null;
    }

    static void run(GameTestHelper h, String title, List<Case> cases) {
        BlockPos base = h.absolutePos(new BlockPos(0, 1, 0)).above(20);
        for (int x = -1; x <= 5; x++) for (int z = -1; z <= 5; z++) {
            ChunkPos c = ChunkPos.containing(base.offset(x * 16, 0, z * 16));
            h.getLevel().setChunkForced(c.x(), c.z(), true);
        }
        List<Long> times = new ArrayList<>();
        long[] start = {0};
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
        StringBuilder report = new StringBuilder("\nLEISTUNG " + title + ", Tick in ms (50 = volle Zeit bei 20 TPS)\n");
        int[] at = {-1, 0};   // Aufbau, Tick
        long[] cpu = {0, 0};
        h.onEachTick(() -> {
            if (at[0] >= cases.size()) return;
            if (at[0] >= 0) {
                Case c = cases.get(at[0]);
                int t = ++at[1];
                if (t == BOOT) c.boot();
                if (t == WARMUP) {
                    times.clear();
                    cpu[0] = os.getProcessCpuTime();
                    cpu[1] = System.nanoTime();
                }
                if (t < WARMUP + MEASURE) return;
                double cores = (double) (os.getProcessCpuTime() - cpu[0]) / (System.nanoTime() - cpu[1]);
                report.append(line(c.name(), times, cores)).append("  ").append(c.info()).append('\n');
                c.clear();
            }
            at[1] = 0;
            if (++at[0] < cases.size()) {
                cases.get(at[0]).build(base);
                return;
            }
            NeoForge.EVENT_BUS.unregister(pre);
            NeoForge.EVENT_BUS.unregister(post);
            CrazyPC.LOGGER.info(report.toString());
            h.succeed();
        });
    }

    static String line(String name, List<Long> times, double cores) {
        double[] ms = times.stream().mapToDouble(t -> t / 1e6).sorted().toArray();
        return String.format(Locale.ROOT, "%-30s Mittel %6.2f  Median %6.2f  95%% %6.2f  max %6.2f  Kerne %.1f", name,
                Arrays.stream(ms).average().orElse(0), ms[ms.length / 2], ms[ms.length * 95 / 100], ms[ms.length - 1], cores);
    }
}
