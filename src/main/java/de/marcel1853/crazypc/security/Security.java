package de.marcel1853.crazypc.security;

import de.marcel1853.crazypc.block.ComputerUnit;
import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.conduit.ConduitBlock;
import de.marcel1853.crazypc.conduit.ConduitTarget;
import de.marcel1853.crazypc.conduit.WiredNetworks;
import de.marcel1853.crazypc.conduit.WiredNetworks.ComputerContainer;
import de.marcel1853.crazypc.netdev.BridgeAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundContainerClosePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Wer darf was in einem Netz mit Sicherheitsblock? Der Schutz reicht so weit wie die Leitungen (auch durch Switch und
 * Router), aber nicht über Funkbrücken – sonst könnte jemand aus der Ferne ein fremdes Netz sperren.
 * Nur auf dem Server-Thread benutzen.
 */
public final class Security {
    private Security() {
    }

    private static long cacheVersion = -1;
    private static final Map<Level, Map<BlockPos, List<SecurityBlockEntity>>> CACHE = new WeakHashMap<>();

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, Security::onUse);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, Security::onBreak);
    }

    /** Spielleiter kommen immer hinein, sonst ließe sich ein verwaister Block nie öffnen. */
    public static boolean bypass(ServerPlayer player) {
        return player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
    }

    /** Darf Einstellungen des Servers ändern: Spielleiter, und wer die Welt selbst geöffnet hat. */
    public static boolean serverOwner(ServerPlayer player) {
        return bypass(player) || player.level().getServer().isSingleplayerOwner(player.nameAndId());
    }

    public static boolean allowed(ServerPlayer player, BlockPos pos) {
        return bypass(player) || allowed(player.level(), pos, player.getUUID());
    }

    /** Erlauben alle geltenden Sicherheitsblöcke im Netz von {@code pos} diesen Spieler? Ohne Sicherheitsblock: ja. */
    public static boolean allowed(Level level, BlockPos pos, UUID player) {
        for (SecurityBlockEntity s : locks(level, pos)) if (!s.permits(player)) return false;
        return true;
    }

    /** Wie {@link #allowed}, sagt dem Spieler aber auch, dass er nicht darf. */
    public static boolean check(ServerPlayer player, BlockPos pos) {
        if (allowed(player, pos)) return true;
        deny(player);
        return false;
    }

    public static void deny(ServerPlayer player) {
        player.sendOverlayMessage(Component.translatable("message.crazypc.security_denied"));
    }

    /** Die geltenden Sicherheitsblöcke im Netz eines Geräts. */
    public static List<SecurityBlockEntity> locks(Level level, BlockPos pos) {
        if (cacheVersion != WiredNetworks.version()) {
            CACHE.clear();
            cacheVersion = WiredNetworks.version();
        }
        Map<BlockPos, List<SecurityBlockEntity>> byPos = CACHE.computeIfAbsent(level, l -> new HashMap<>());
        List<SecurityBlockEntity> known = byPos.get(pos);
        if (known != null) return known;
        List<SecurityBlockEntity> found = search(level, pos);
        if (found.isEmpty()) {   // Monitor oder Tastatur ohne eigene Leitung: gehört zum Computer daneben
            for (Direction d : Direction.values()) {
                BlockPos n = pos.relative(d);
                if (found.isEmpty() && level.isLoaded(n) && level.getBlockEntity(n) instanceof ComputerContainer) found = search(level, n);
            }
        }
        byPos.put(pos.immutable(), found);
        return found;
    }

    private static List<SecurityBlockEntity> search(Level level, BlockPos pos) {
        List<SecurityBlockEntity> all = new ArrayList<>();
        for (BlockPos p : network(level, pos)) if (level.getBlockEntity(p) instanceof SecurityBlockEntity s && !s.owner().isNone()) all.add(s);
        all.sort(Comparator.comparingLong(SecurityBlockEntity::since));
        // Der älteste gilt; spätere zählen nur, wenn er ihren Besitzer kennt – so kann niemand ein geschütztes Netz übernehmen
        List<SecurityBlockEntity> out = new ArrayList<>();
        for (SecurityBlockEntity s : all) if (out.isEmpty() || out.get(0).permits(s.owner().id())) out.add(s);
        return out;
    }

    /** Alle Geräte im Netz (mit dem Gerät selbst), ohne die Netze hinter Funkbrücken. */
    static List<BlockPos> network(Level level, BlockPos pos) {
        List<BlockPos> from = level.getBlockEntity(pos) instanceof ComputerContainer cc ? cc.connectors(pos) : List.of(pos);
        List<BlockPos> out = new ArrayList<>(from);
        WiredNetworks.explore(level, from, false).forEach((p, perms) -> {
            if ((perms & WiredNetworks.DEVICES) != 0 && !out.contains(p)) out.add(p);
        });
        return out;
    }

    /** Wer nicht mehr darf, fliegt sofort aus offenen Fenstern der Computer im Netz. */
    static void kick(ServerLevel level, BlockPos pos) {
        for (BlockPos p : network(level, pos)) {
            if (!(level.getBlockEntity(p) instanceof ComputerContainer cc)) continue;
            for (Computer c : cc.networkComputers()) {
                if (!(c.host instanceof ComputerUnit unit)) continue;
                for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
                    if (!unit.isViewer(player) || allowed(player, p)) continue;
                    unit.removeViewer(player);
                    player.connection.send(new ClientboundContainerClosePacket(0));   // schließt jedes offene Fenster
                    deny(player);
                }
            }
        }
    }

    // ------------------------------------------------------------------ Benutzen und Abbauen

    /** Geräte des Netzes; Leitungen bleiben frei (wer sie kappt, trennt das Gerät vom Netz). */
    private static boolean guarded(BlockState state) {
        return state.getBlock() instanceof ConduitTarget && !(state.getBlock() instanceof ConduitBlock);
    }

    private static void onUse(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !guarded(event.getLevel().getBlockState(event.getPos()))) return;
        // Vor einem Türschloss steht gerade jemand ohne Rechte – ob er hineindarf, entscheidet das Schloss selbst
        if (event.getLevel().getBlockState(event.getPos()).getBlock() instanceof de.marcel1853.crazypc.door.DoorLockBlock) return;
        if (!check(player, event.getPos())) event.setCanceled(true);
    }

    private static void onBreak(BreakBlockEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player) || !guarded(event.getState())) return;
        boolean own = !(player.level().getBlockEntity(event.getPos()) instanceof SecurityBlockEntity s) || s.mayManage(player);
        if (own && BridgeAccess.mayBreak(player, event.getPos()) && allowed(player, event.getPos())) return;
        deny(player);
        event.setCanceled(true);
        event.setNotifyClient(true);
    }
}
