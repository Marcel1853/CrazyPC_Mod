package de.marcel1853.crazypc.train;

import de.marcel1853.crazypc.security.Security;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Kupplungsstange: Klick auf den Zug hängt alles an, was dahintersteht; schleichend trennt sie ab der angeklickten Lore. */
public class CouplerItem extends de.marcel1853.crazypc.port.PortItem {
    public CouplerItem(Properties properties) {
        super(properties);
    }

    /** Vor der Lore selbst, sonst öffnet sich deren Kiste. */
    public static void onUse(PlayerInteractEvent.EntityInteract e) {
        if (!(e.getItemStack().getItem() instanceof CouplerItem) || !(e.getTarget() instanceof AbstractMinecart cart)) return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        Train t = cart instanceof Locomotive l ? l.train : Train.of(cart);
        if (t == null) t = near(cart);
        if (t == null) {
            say(p, "none", 0);
            return;
        }
        if (!t.loco.owner().isNone() && !t.loco.owner().is(p.getUUID()) && !Security.bypass(p)) {
            say(p, "foreign", 0);
            return;
        }
        if (p.isSecondaryUseActive()) say(p, "off", t.uncouple(cart instanceof Locomotive ? 0 : Math.max(0, t.indexOf(cart))));
        else {
            int n = t.couple();
            say(p, n > 0 ? "on" : "nothing", n);
        }
    }

    /** Freie Lore angeklickt: der nächste Zug in der Nähe. */
    private static Train near(AbstractMinecart cart) {
        Locomotive best = null;
        for (Locomotive l : Locomotive.all(cart.level())) {
            if (l.distanceTo(cart) < 24 && (best == null || l.distanceToSqr(cart) < best.distanceToSqr(cart))) best = l;
        }
        return best == null ? null : best.train;
    }

    private static void say(ServerPlayer p, String key, int n) {
        p.displayClientMessage(Component.translatable("message.crazypc.coupler." + key, n), true);
    }
}
