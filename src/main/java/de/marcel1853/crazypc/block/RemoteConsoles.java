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

    /** Bekommt ein Zuschauer weiter das Bild? Reißt die Verbindung eines Tablets, geht sein Fenster zu. */
    public static boolean stillWatching(ServerPlayer player, BlockPos unitPos) {
        if (!de.marcel1853.crazypc.tablet.TabletItem.powered(player, unitPos)) return false;
        if (inReach(player, unitPos, 64)) return true;
        de.marcel1853.crazypc.tablet.TabletItem.lost(player, unitPos);
        de.marcel1853.crazypc.keyboard.KeyboardLink.lost(player, unitPos);
        return false;
    }

    /** Darf der Spieler den Computer an unitPos bedienen? Direkt in Reichweite, mit einem Tablet oder über eine Konsole in der Nähe. */
    public static boolean inReach(ServerPlayer player, BlockPos unitPos, double range) {
        if (player.distanceToSqr(Vec3.atCenterOf(unitPos)) <= range * range || de.marcel1853.crazypc.tablet.TabletItem.connected(player, unitPos)
                || de.marcel1853.crazypc.keyboard.KeyboardLink.connected(player, unitPos)) return true;
        BlockPos console = GRANTS.get(player.getUUID());
        if (console == null || !nearConsole(player, console)) return false;
        Level level = player.level();
        for (Computer c : ServerList.computers(level, console)) if (c.host.getBlockPos().equals(unitPos)) return true;
        return false;
    }

    /** Welt geschlossen, siehe {@link de.marcel1853.crazypc.core.WorldMemory}. */
    public static void forgetAll() {
        GRANTS.clear();
    }
}
