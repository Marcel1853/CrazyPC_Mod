package de.marcel1853.crazypc.plan;

import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.network.PlanPartPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Util;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/** Schickt Spielern einen Bauplan, den sie bei sich haben. Der Spieler holt Stück für Stück, höchstens eins gleichzeitig. */
public final class PlanDownloads {
    private PlanDownloads() {
    }

    public static final int PART = 200_000;
    private static final Set<UUID> BUSY = new HashSet<>();

    public static void request(ServerPlayer player, String id, int index) {
        if (index < 0 || !holds(player, id) || !BUSY.add(player.getUUID())) return;
        MinecraftServer server = player.level().getServer();
        CompletableFuture.supplyAsync(() -> PlanStore.part(server, id, index), Util.backgroundExecutor()).whenCompleteAsync((part, error) -> {
            BUSY.remove(player.getUUID());
            if (part != null && !player.hasDisconnected()) PacketDistributor.sendToPlayer(player, part);
        }, server);
    }

    private static boolean holds(ServerPlayer player, String id) {
        var inv = player.getInventory();   // nicht nur die Hand: Ein Wechsel kommt oft erst nach der Bitte an
        for (int i = 0; i < inv.getContainerSize(); i++) {
            PlanInfo info = inv.getItem(i).get(ModComponents.PLAN.get());
            if (info != null && info.id().equals(id)) return true;
        }
        return false;
    }

    public static void forgetAll() {
        BUSY.clear();
    }
}
