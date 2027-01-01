package de.marcel1853.crazypc.gps;

import de.marcel1853.crazypc.computer.Computer;
import de.marcel1853.crazypc.core.init.ModComponents;
import de.marcel1853.crazypc.core.init.ModItems;
import de.marcel1853.crazypc.enet.NetId;
import de.marcel1853.crazypc.tablet.TabletBattery;
import de.marcel1853.crazypc.tablet.TabletItem;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jspecify.annotations.Nullable;

/** Wer das Tablet in der Hand hält, sieht über der Schnellleiste seine Position, sobald er GPS empfängt. */
public final class GpsTablet {
    private GpsTablet() {
    }

    public static void register(IEventBus bus) {
        bus.addListener((ServerTickEvent.Post e) -> {
            if (e.getServer().getTickCount() % 20 != 0) return;
            for (ServerPlayer p : e.getServer().getPlayerList().getPlayers()) {
                Component text = text(p);
                if (text != null) p.displayClientMessage(text, true);
            }
        });
    }

    public static @Nullable Component text(ServerPlayer p) {
        ItemStack s = p.getMainHandItem().is(ModItems.TABLET.get()) ? p.getMainHandItem() : p.getOffhandItem();
        if (!s.is(ModItems.TABLET.get()) || !TabletBattery.usable(s)) return null;
        Computer c = TabletItem.linked(p, s.get(ModComponents.TABLET.get()));
        GpsNetwork.Fix f = GpsNetwork.locate(p.serverLevel(), p.position(), g -> receives(p, g) || c != null && GpsNetwork.usable(g, c));
        if (f == null) return null;
        return f.error() == 0 ? Component.translatable("message.crazypc.gps", f.x(), f.y(), f.z())
                : Component.translatable("message.crazypc.gps_rough", f.x(), f.y(), f.z(), f.error());
    }

    /** Position über Sender, die offen oder im eigenen Funknetz des Spielers senden; null ohne Empfang. */
    public static GpsNetwork.@Nullable Fix fix(ServerPlayer p) {
        return GpsNetwork.locate(p.serverLevel(), p.position(), g -> receives(p, g));
    }

    /** Offen gesendet oder im eigenen Funknetz des Spielers. */
    private static boolean receives(ServerPlayer p, GpsConsoleBlockEntity g) {
        var nets = GpsNetwork.nets(g);
        return nets.contains("") || !nets.isEmpty() && nets.contains(NetId.own(p.level().getServer(), p.getUUID()));
    }
}
