package de.marcel1853.crazypc.plan;

import static de.marcel1853.crazypc.Lang.tr;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.Lang;
import de.marcel1853.crazypc.print.Printer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Util;
import org.jspecify.annotations.Nullable;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

/**
 * Baupläne auf dem Weg vom PC eines Spielers zum Drucker. Die Datei kommt in Stücken, je Spieler höchstens eine zur Zeit;
 * gelesen und geprüft wird sie im Hintergrund, damit große Bauwerke den Server nicht anhalten.
 */
public final class PlanUploads {
    private PlanUploads() {
    }

    public static final int CHUNK = 30_000, MAX_BYTES = 4 << 20;
    private static final long TIMEOUT_MS = 30_000;

    private static final class Upload {
        final ByteArrayOutputStream data = new ByteArrayOutputStream();
        int next;
        long last;
        boolean reading;
    }

    private static final Map<UUID, Upload> OPEN = new HashMap<>();

    /** Ein Stück der Datei. Stück 0 fängt neu an, ein falsches Stück bricht ab. */
    public static void receive(UUID player, int index, byte[] part) {
        long now = Util.getMillis();
        OPEN.values().removeIf(u -> !u.reading && now - u.last > TIMEOUT_MS);   // abgebrochene
        Upload u = OPEN.get(player);
        if (u != null && u.reading) return;
        if (index == 0) OPEN.put(player, u = new Upload());
        if (u == null) return;
        if (index != u.next || u.data.size() + part.length > MAX_BYTES) {
            OPEN.remove(player);
            return;
        }
        u.next++;
        u.last = now;
        u.data.writeBytes(part);
    }

    /** Druckt die übertragene Datei. {@code done} läuft auf dem Server-Thread: Blatt eingereiht (true) oder Grund, warum nicht. */
    public static void print(MinecraftServer server, UUID player, Supplier<@Nullable Printer> printer, String name, BiConsumer<Boolean, String> done) {
        Upload u = OPEN.get(player);
        if (u == null || u.reading || u.data.size() == 0) {
            done.accept(false, tr("Die Übertragung ist abgebrochen, bitte noch einmal drucken"));
            return;
        }
        u.reading = true;
        byte[] file = u.data.toByteArray();
        Supplier<String> lang = Lang.current();
        CompletableFuture.supplyAsync(() -> {
            try {
                BuildPlan plan = PlanReader.read(file);
                return new Read(plan, PlanStore.save(server, plan), null);
            } catch (PlanException e) {
                return new Read(null, null, e.getMessage());
            } catch (IOException | RuntimeException e) {
                CrazyPC.LOGGER.warn("Bauplan kann nicht gespeichert werden", e);
                return new Read(null, null, "Der Bauplan kann nicht gespeichert werden");
            }
        }, Util.backgroundExecutor()).thenAcceptAsync(r -> Lang.with(lang, () -> {
            OPEN.remove(player, u);
            Printer p = printer.get();   // kann inzwischen abgebaut sein
            if (r.error != null) done.accept(false, tr(r.error));
            else if (p == null || p.isRemoved()) done.accept(false, tr("Kein Drucker gefunden"));
            else if (!p.add(BuildPlanItem.create(PlanInfo.of(r.id, name, r.plan)), 1)) done.accept(false, tr("Der Drucker hat zu viele Aufträge"));
            else done.accept(true, p.state() == Printer.NO_PAPER && !p.plan() ? "no_white" : Printer.STATES[p.state()]);
        }), server);
    }

    private record Read(@Nullable BuildPlan plan, @Nullable String id, @Nullable String error) {
    }

    public static void forgetAll() {
        OPEN.clear();
    }
}
