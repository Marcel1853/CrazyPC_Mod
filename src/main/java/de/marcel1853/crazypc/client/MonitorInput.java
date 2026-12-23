package de.marcel1853.crazypc.client;

import de.marcel1853.crazypc.block.MonitorBlock;
import de.marcel1853.crazypc.block.MonitorTouch;
import de.marcel1853.crazypc.network.MonitorInputPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

/** Ziehen (Rechtsklick halten) und Scrollen (Schleichen + Mausrad) mit dem Fadenkreuz auf erweiterten Monitoren. */
final class MonitorInput {
    private static boolean touching;
    private static @Nullable Vec3 last;

    private MonitorInput() {
    }

    static void register(IEventBus bus) {
        bus.addListener((InputEvent.InteractionKeyMappingTriggered e) -> {
            if (e.isUseItem() && target() != null) touching = true;
        });
        bus.addListener((ClientTickEvent.Post e) -> tick());
        bus.addListener(MonitorInput::scroll);
    }

    /** Vorderseite eines erweiterten Monitors unter dem Fadenkreuz. */
    private static @Nullable BlockHitResult target() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !(mc.hitResult instanceof BlockHitResult hit)) return null;
        BlockState st = mc.level.getBlockState(hit.getBlockPos());
        return st.getBlock() instanceof MonitorBlock b && b.advanced && hit.getDirection() == st.getValue(MonitorBlock.FACING) ? hit : null;
    }

    private static void send(BlockPos pos, Vec3 hit, int action, int amount) {
        ClientPacketDistributor.sendToServer(new MonitorInputPayload(pos, hit, action, amount));
    }

    private static void tick() {
        if (!touching) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            touching = false;
            last = null;
            return;
        }
        if (!mc.options.keyUse.isDown() || mc.gui.screen() != null) {
            send(BlockPos.ZERO, Vec3.ZERO, MonitorTouch.UP, 0);
            touching = false;
            last = null;
            return;
        }
        BlockHitResult hit = target();
        if (hit == null || last != null && last.distanceToSqr(hit.getLocation()) < 1e-6) return;
        if (last != null) send(hit.getBlockPos(), hit.getLocation(), MonitorTouch.DRAG, 0);
        last = hit.getLocation();
    }

    private static void scroll(InputEvent.MouseScrollingEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gui.screen() != null || mc.player == null || !mc.player.isShiftKeyDown() || e.getScrollDeltaY() == 0) return;
        BlockHitResult hit = target();
        if (hit == null) return;
        send(hit.getBlockPos(), hit.getLocation(), MonitorTouch.SCROLL, e.getScrollDeltaY() > 0 ? -1 : 1);
        e.setCanceled(true);   // die Schnellleiste soll dabei stehen bleiben
    }
}
