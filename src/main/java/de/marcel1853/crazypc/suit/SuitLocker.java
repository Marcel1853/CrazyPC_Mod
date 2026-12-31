package de.marcel1853.crazypc.suit;

import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.station.LockerMenu;
import de.marcel1853.crazypc.station.PlayerLocker;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Lager-Verbindung: öffnet das eigene Spieler-Lager von unterwegs, solange sein Chunk geladen ist. */
public final class SuitLocker {
    private static final int ENERGY = 1000;

    private SuitLocker() {
    }

    /** Modul am Lager anmelden; nur am eigenen. */
    public static boolean link(ServerPlayer p, ItemStack module, PlayerLocker l) {
        if (!l.owner().is(p.getUUID())) return false;
        module.set(ModComponents.SUIT_LOCKER.get(), GlobalPos.of(p.level().dimension(), l.getBlockPos()));
        return true;
    }

    private static @Nullable PlayerLocker find(Player p) {
        if (!SuitModule.LOCKER.active(p)) return null;
        for (ItemStack s : SuitModules.list(p.getItemBySlot(SuitModule.LOCKER.slot))) {
            GlobalPos at = s.get(ModComponents.SUIT_LOCKER.get());
            if (at != null && at.dimension() == p.level().dimension() && p.level().isLoaded(at.pos()) && p.level().getBlockEntity(at.pos()) instanceof PlayerLocker l
                    && l.owner().is(p.getUUID())) return l;
        }
        return null;
    }

    /** Bleibt das Fenster trotz der Entfernung offen? */
    public static boolean linked(Player p, PlayerLocker l) {
        return find(p) == l;
    }

    /** Öffnet das Lager; sonst der Schlüssel des Grundes. */
    public static @Nullable String open(ServerPlayer p) {
        PlayerLocker l = find(p);
        if (l == null) return "message.crazypc.suit_no_locker";
        if (!Suit.use(p, ENERGY)) return "message.crazypc.suit_no_power";
        LockerMenu.open(p, l);
        return null;
    }
}
