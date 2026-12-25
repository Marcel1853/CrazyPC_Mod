package de.marcel1853.crazypc.client;

import de.marcel1853.crazypc.conduit.ConduitBlock;
import de.marcel1853.crazypc.conduit.ConduitGeometry;
import de.marcel1853.crazypc.conduit.Facades;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.client.event.RenderHighlightEvent;

/** Umriss beim Anschauen eines Leitungsbündels: nur um die angezielte Leitung, sonst wie bei jedem Block. */
final class ConduitOutline {
    private ConduitOutline() {
    }

    static void extract(RenderHighlightEvent.Block event) {
        Minecraft mc = Minecraft.getInstance();
        BlockPos pos = event.getTarget().getBlockPos();
        if (mc.player == null || mc.level == null || !(mc.level.getBlockState(pos).getBlock() instanceof ConduitBlock)) return;
        if (Facades.hides(mc.level, pos, mc.player)) return;   // Fassade: Umriss wie jeder Block
        ConduitGeometry.Arms arms = Facades.only(ConduitBlock.arms(mc.level, pos), Facades.mask(mc.player));
        if (arms == null) return;
        VoxelShape shape = ConduitGeometry.shape(arms, ConduitBlock.aimed(mc.level, pos, mc.player));
        Vec3 cam = event.getCamera().getPosition();
        // Hell statt schwarz: Auf den dunklen Rohren wäre der übliche Umriss kaum zu sehen
        LevelRenderer.renderVoxelShape(event.getPoseStack(), event.getMultiBufferSource().getBuffer(RenderType.lines()), shape,
                pos.getX() - cam.x, pos.getY() - cam.y, pos.getZ() - cam.z, 0.86f, 0.9f, 0.96f, 0.75f, true);
        event.setCanceled(true);   // den Umriss des ganzen Bündels weglassen
    }
}
