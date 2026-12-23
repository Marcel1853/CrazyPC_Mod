package de.marcel1853.crazypc.gametest;

import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.block.MonitorBlockEntity;
import io.netty.buffer.Unpooled;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Mess-Sonde für die Test-Spieler (runSpieler1/2): schreibt alle 2 Sekunden FPS und eine Prüfsumme aller Monitorbilder
 * ins Log. Gleiche Prüfsummen bei gleicher Spielzeit = beide Spieler sehen dasselbe.
 */
@EventBusSubscriber(modid = CrazyPC.MODID, value = Dist.CLIENT)
final class ClientProbe {
    private static long last;

    private ClientProbe() {
    }

    @SubscribeEvent
    static void tick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (System.getenv("CRAZYPC_SERVER") == null || mc.level == null || mc.player == null) return;
        long now = mc.level.getGameTime();
        if (now / 40 == last / 40) return;
        last = now;
        int monitors = 0;
        long sum = 0;
        var c = mc.player.chunkPosition();
        for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) {
            for (var be : mc.level.getChunk(c.x() + x, c.z() + z).getBlockEntities().values()) {
                if (!(be instanceof MonitorBlockEntity m) || !m.isOrigin() || m.terminal == null) continue;
                monitors++;
                FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
                m.terminal.write(buf);
                sum += buf.hashCode() * 31L ^ m.getBlockPos().asLong();
            }
        }
        CrazyPC.LOGGER.info("SONDE zeit={} fps={} monitore={} summe={}", now / 40, mc.getFps(), monitors, Long.toHexString(sum));
    }
}
