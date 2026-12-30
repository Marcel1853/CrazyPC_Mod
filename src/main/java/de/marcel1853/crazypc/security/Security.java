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
import java.util.List;
import java.util.UUID;

/**
 * Wer darf was in einem Netz mit Sicherheitsblock? Der Schutz reicht so weit wie die Leitungen (auch durch Switch und
 * Router), aber nicht über Funkbrücken – sonst könnte jemand aus der Ferne ein fremdes Netz sperren.
 * Nur auf dem Server-Thread benutzen.
 */
public final class Security {
    private Security() {
    }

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
        return allowed(level, pos, player, SecurityLevel.USE);
    }

    /** Darf der Spieler wenigstens Bildschirm und Dateien ansehen? */
    public static boolean maySee(ServerPlayer player, BlockPos pos) {
        return bypass(player) || allowed(player.level(), pos, player.getUUID(), SecurityLevel.VIEW);
    }

    private static boolean allowed(Level level, BlockPos pos, UUID player, SecurityLevel need) {
        BlockPos at = source(level, pos);
        List<SecurityBlockEntity> locks = locks(level, at);
        // Ein ausgeschlossener Computer bleibt seinem Besitzer; andere nur, wenn dessen eigene Blöcke sie hereinlassen
        if (NetGuard.outside(level, at) && level.getBlockEntity(at) instanceof ComputerContainer cc) {
            if (cc.netOwner().is(player)) return true;
            if (locks.isEmpty()) locks = cc.netOwner().isNone() ? NetGuard.governing(level, at) : List.of();
            if (locks.isEmpty()) return false;
        }
        for (SecurityBlockEntity s : locks) if (!s.level(player).atLeast(need)) return false;
        return true;
    }

    /** Wem der Computer an dieser Stelle gehört. */
    public static PlayerRef ownerOf(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof ComputerContainer cc ? cc.netOwner() : PlayerRef.NONE;
    }

    /** Empfängt ein Radio oder Computer die öffentliche Sendung eines Netzes mit diesen Sicherheitsblöcken? */
    public static boolean hears(Level level, List<SecurityBlockEntity> sender, BlockPos receiver, PlayerRef owner) {
        if (sender.isEmpty() || locks(level, receiver).containsAll(sender)) return true;
        return sender.stream().allMatch(s -> s.level(owner.id()).atLeast(SecurityLevel.LISTEN));
    }

    /** Monitor oder Tastatur ohne eigene Leitung: gehört zum geschützten Computer daneben. */
    private static BlockPos source(Level level, BlockPos pos) {
        if (!NetGuard.all(level, pos).isEmpty()) return pos;
        for (Direction d : Direction.values()) {
            BlockPos n = pos.relative(d);
            if (!NetGuard.all(level, n).isEmpty() && level.isLoaded(n) && level.getBlockEntity(n) instanceof ComputerContainer) return n;
        }
        return pos;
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

    /** Die geltenden Sicherheitsblöcke im Netz eines Geräts; für einen ausgeschlossenen Computer nur die, die seinen Besitzer kennen. */
    public static List<SecurityBlockEntity> locks(Level level, BlockPos pos) {
        BlockPos at = source(level, pos);
        if (!NetGuard.outside(level, at) || !(level.getBlockEntity(at) instanceof ComputerContainer cc)) return NetGuard.governing(level, at);
        return cc.netOwner().isNone() ? List.of() : NetGuard.all(level, at).stream().filter(s -> s.permits(cc.netOwner().id())).toList();
    }

    /** Alle Geräte im Netz (mit dem Gerät selbst), ohne die Netze hinter Funkbrücken. */
    static List<BlockPos> network(Level level, BlockPos pos) {
        List<BlockPos> from = level.getBlockEntity(pos) instanceof ComputerContainer cc ? cc.connectors(pos) : List.of(pos);
        List<BlockPos> out = new ArrayList<>(from);
        WiredNetworks.trace(level, from, false).forEach((p, perms) -> {
            if ((perms & WiredNetworks.DEVICES) != 0 && !out.contains(p)) out.add(p);
        });
        return out;
    }

    /** Wer nicht mehr darf, fliegt sofort aus offenen Fenstern der Computer im Netz. */
    static void kick(ServerLevel level, BlockPos pos) {
        for (BlockPos p : network(level, pos)) {
            if (!(level.getBlockEntity(p) instanceof ComputerContainer cc)) continue;
            for (Computer c : cc.networkComputers()) {
                if (c.host instanceof ComputerUnit unit) kick(level, unit);
                if (c.isOn()) c.scanPeripherals(true);   // Programme verlieren gesperrte Geräte sofort
            }
        }
    }

    /** Dasselbe für einen einzelnen Computer – auch sofort, wenn jemand ein Kabel zu einem geschützten Netz anschließt. */
    public static void kick(ServerLevel level, ComputerUnit unit) {
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            if (!unit.isViewer(player) || maySee(player, unit.getBlockPos())) continue;
            unit.removeViewer(player);
            player.connection.send(new ClientboundContainerClosePacket(0));   // schließt jedes offene Fenster
            deny(player);
        }
    }

    // ------------------------------------------------------------------ Benutzen und Abbauen

    /** Geräte des Netzes; Leitungen bleiben frei (wer sie kappt, trennt das Gerät vom Netz). */
    static boolean guarded(BlockState state) {
        return state.getBlock() instanceof ConduitTarget && !(state.getBlock() instanceof ConduitBlock);
    }

    private static void onUse(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !guarded(event.getLevel().getBlockState(event.getPos()))) return;
        // Vor Türschloss, Ticketautomat und Ticketschranke stehen gerade Leute ohne Rechte – was sie dürfen, entscheidet das Gerät selbst
        var block = event.getLevel().getBlockState(event.getPos()).getBlock();
        if (block instanceof de.marcel1853.crazypc.door.DoorLockBlock || block instanceof de.marcel1853.crazypc.ticket.TicketMachineBlock || block instanceof de.marcel1853.crazypc.ticket.TicketGateBlock) return;
        if (ownLock(player, event.getPos())) return;
        if (!allowed(player, event.getPos())) {
            event.setCanceled(true);
            if (event.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) return;
            ComputerUnit unit = !(player instanceof net.neoforged.neoforge.common.util.FakePlayer) && maySee(player, event.getPos()) ? ComputerUnit.shownAt(event.getLevel(), event.getPos(), event.getHitVec()) : null;
            if (unit != null) unit.openTerminal(player);   // nur ansehen
            else deny(player);
        } else if (event.getLevel().getBlockEntity(event.getPos()) instanceof ComputerContainer cc && cc.netOwner().isNone()
                && !NetGuard.all(player.level(), event.getPos()).isEmpty()) cc.setNetOwner(PlayerRef.of(player));   // ohne Besitzer: ein Erlaubter gibt ihn frei
    }

    /** An den eigenen Sicherheitsblock kommt sein Besitzer immer, auch wenn jemand ein fremdes Netz angeschlossen hat. */
    private static boolean ownLock(ServerPlayer player, BlockPos pos) {
        return player.level().getBlockEntity(pos) instanceof SecurityBlockEntity s && s.owner().is(player.getUUID());
    }

    private static void onBreak(BreakBlockEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player) || !guarded(event.getState())) return;
        BlockPos pos = de.marcel1853.crazypc.ticket.TicketMachineBlock.base(event.getState(), event.getPos());
        boolean own = !(player.level().getBlockEntity(pos) instanceof SecurityBlockEntity s) || s.mayManage(player);
        if (ownLock(player, pos)) return;
        if (own && BridgeAccess.mayBreak(player, pos) && allowed(player, pos)) return;
        deny(player);
        event.setCanceled(true);
        event.setNotifyClient(true);
    }
}
