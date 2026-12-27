package de.marcel1853.crazypc.block;

import de.marcel1853.crazypc.core.init.ModTriggers;
import de.marcel1853.crazypc.network.TerminalPayload;
import de.marcel1853.crazypc.security.Security;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Spieler, die gerade den Bildschirm einer Recheneinheit offen haben. */
final class UnitViewers {
    private final ComputerUnit unit;
    private final Set<UUID> ids = new HashSet<>();

    UnitViewers(ComputerUnit unit) {
        this.unit = unit;
    }

    void add(Player player) {
        ids.add(player.getUUID());
    }

    void remove(Player player) {
        ids.remove(player.getUUID());
    }

    boolean contains(Player player) {
        return ids.contains(player.getUUID());
    }

    boolean isEmpty() {
        return ids.isEmpty();
    }

    /** Schickt allen das Bild; wer weggegangen ist, fällt aus der Liste. */
    void send(ServerLevel level) {
        if (ids.isEmpty()) return;
        TerminalPayload payload = UnitStats.payload(unit, false, false), look = UnitStats.payload(unit, false, true);
        ids.removeIf(id -> {
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(id);
            if (p == null || p.level() != level || !RemoteConsoles.stillWatching(p, unit.getBlockPos())) return true;
            PacketDistributor.sendToPlayer(p, Security.allowed(p, unit.getBlockPos()) ? payload : look);
            return false;
        });
    }

    void award(ServerLevel level, String action) {
        for (UUID id : ids) ModTriggers.action(level.getServer().getPlayerList().getPlayer(id), action);
    }
}
