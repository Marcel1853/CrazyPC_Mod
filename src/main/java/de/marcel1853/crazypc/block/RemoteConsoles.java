package de.marcel1853.crazypc.block;

import de.marcel1853.crazypc.computer.Computer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Fernbedienung über eine Server-Konsole: Wer an einer Konsole steht, darf jeden Computer bedienen, den sie über das
 * Netzwerk erreicht – auch wenn das Rack weit weg ist. Gilt nur, solange man in der Nähe der Konsole bleibt.
 */
public final class RemoteConsoles {
    private RemoteConsoles() {
    }

    public static final int CONSOLE_RANGE = 8;
    private static final Map<UUID, BlockPos> GRANTS = new ConcurrentHashMap<>();

    public static void grant(ServerPlayer player, BlockPos console) {
        GRANTS.put(player.getUUID(), console.immutable());
    }

    public static boolean nearConsole(ServerPlayer player, BlockPos console) {
        return player.level().getBlockEntity(console) instanceof ServerConsoleBlockEntity
                && player.distanceToSqr(Vec3.atCenterOf(console)) <= CONSOLE_RANGE * CONSOLE_RANGE;
    }

    /** Darf der Spieler den Computer an unitPos bedienen? Direkt in Reichweite oder über eine Konsole in der Nähe. */
    public static boolean inReach(ServerPlayer player, BlockPos unitPos, double range) {
        if (player.distanceToSqr(Vec3.atCenterOf(unitPos)) <= range * range) return true;
        BlockPos console = GRANTS.get(player.getUUID());
        if (console == null || !nearConsole(player, console)) return false;
        Level level = player.level();
        for (Computer c : ServerList.computers(level, console)) if (c.host.getBlockPos().equals(unitPos)) return true;
        return false;
    }
}
