package de.marcel1853.crazypc.client.plan;

import de.marcel1853.crazypc.network.PlanPartPayload;
import de.marcel1853.crazypc.network.PlanRequestPayload;
import de.marcel1853.crazypc.plan.BuildPlan;
import de.marcel1853.crazypc.plan.PlanException;
import de.marcel1853.crazypc.plan.PlanReader;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Util;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

import java.io.ByteArrayOutputStream;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/** Baupläne beim Spieler: holt den Plan aus der Hand einmal vom Server und merkt sich die letzten. */
public final class ClientPlans {
    private ClientPlans() {
    }

    private static final int KEPT = 4, PATIENCE = 60;
    private static final Map<String, BuildPlan> READY = new LinkedHashMap<>(8, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, BuildPlan> e) {
            return size() > KEPT;
        }
    };
    /** Pläne, die es auf dem Server nicht gibt oder die sich nicht lesen lassen, und ab wann wir wieder nachfragen. */
    private static final Map<String, Long> LOST = new HashMap<>();
    private static final long LATER = 10_000;

    private static @Nullable String loading;
    private static ByteArrayOutputStream data = new ByteArrayOutputStream();
    private static int index, wait;
    private static boolean reading;

    static boolean lost(String id) {
        Long until = LOST.get(id);
        return until != null && System.currentTimeMillis() < until;
    }

    /** Der Plan oder null, solange er unterwegs ist. Jeden Tick aufrufen, solange er gebraucht wird. */
    static @Nullable BuildPlan get(String id) {
        BuildPlan plan = READY.get(id);
        if (plan != null || lost(id)) return plan;
        if (!id.equals(loading)) {
            loading = id;
            data = new ByteArrayOutputStream();
            index = wait = 0;
            reading = false;
        }
        if (!reading && --wait < 0) ask();   // keine Antwort: noch einmal fragen
        return null;
    }

    private static void ask() {
        wait = PATIENCE;
        ClientPacketDistributor.sendToServer(new PlanRequestPayload(loading, index));
    }

    public static void receive(PlanPartPayload p) {
        if (!p.id().equals(loading) || p.index() != index || reading) return;
        if (p.total() <= 0 || p.total() > PlanReader.MAX_FILE) {
            LOST.put(p.id(), System.currentTimeMillis() + LATER);
            loading = null;
            return;
        }
        data.writeBytes(p.data());
        index++;
        if (data.size() < p.total()) {
            ask();
            return;
        }
        reading = true;
        String id = p.id();
        byte[] file = data.toByteArray();
        CompletableFuture.supplyAsync(() -> {
            try {
                return PlanReader.read(file);
            } catch (PlanException e) {
                return null;
            }
        }, Util.backgroundExecutor()).whenCompleteAsync((plan, error) -> {
            if (plan != null) READY.put(id, plan);
            else LOST.put(id, System.currentTimeMillis() + LATER);
            if (id.equals(loading)) loading = null;
        }, Minecraft.getInstance());
    }

    public static void reset() {
        READY.clear();
        LOST.clear();
        loading = null;
    }
}
