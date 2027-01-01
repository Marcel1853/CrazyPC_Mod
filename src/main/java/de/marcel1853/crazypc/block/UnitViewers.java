package de.marcel1853.crazypc.block;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.network.KeyboardPayload;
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

    /** CrazyOS öffnen; wer nur zusehen darf, bekommt es ohne Bedienung. */
    void openTerminal(ServerPlayer player) {
        if (unit.program() != null) {
            unit.owner.openWindow(player);
            return;
        }
        boolean use = Security.allowed(player, unit.owner.ownerPos());
        if (!use && !Security.maySee(player, unit.owner.ownerPos())) {
            Security.deny(player);
            return;
        }
        Computer c = unit.getComputer();
        if (use) c.language = player.clientInformation().language();
        if (use && !c.isOn()) c.powerOn();
        de.marcel1853.crazypc.tablet.TabletBattery.closed(player.getUUID());   // das Tablet meldet sich gleich selbst wieder an
        add(player);
        PacketDistributor.sendToPlayer(player, UnitStats.payload(unit, true, !use));
    }

    /** Tippmodus: ohne Fenster. */
    void openTyping(ServerPlayer player) {
        if (unit.program() != null) {
            unit.owner.openWindow(player);
            return;
        }
        if (!Security.check(player, unit.owner.ownerPos())) return;
        unit.getComputer().language = player.clientInformation().language();
        if (!unit.getComputer().isOn()) unit.getComputer().powerOn();
        add(player);
        PacketDistributor.sendToPlayer(player, new KeyboardPayload(unit.owner.ownerPos(), unit.slot), UnitStats.payload(unit, false, false));
    }

    /** Schickt allen das Bild; wer weggegangen ist, fällt aus der Liste. */
    void send(ServerLevel level) {
        if (ids.isEmpty()) return;
        TerminalPayload[] made = new TerminalPayload[2];   // zum Bedienen und nur zum Ansehen; erst packen, wenn es jemand braucht
        ids.removeIf(id -> {
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(id);
            if (p == null || p.level() != level || !RemoteConsoles.stillWatching(p, unit.getBlockPos())) return true;
            int look = Security.allowed(p, unit.getBlockPos()) ? 0 : 1;
            if (made[look] == null) made[look] = UnitStats.payload(unit, false, look == 1);
            PacketDistributor.sendToPlayer(p, made[look]);
            return false;
        });
    }

    void award(ServerLevel level, String action) {
        for (UUID id : ids) ModTriggers.action(level.getServer().getPlayerList().getPlayer(id), action);
    }
}
