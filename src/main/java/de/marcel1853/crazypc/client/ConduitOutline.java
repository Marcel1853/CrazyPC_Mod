package de.marcel1853.crazypc.client;

import com.mojang.blaze3d.vertex.PoseStack;
import de.marcel1853.crazypc.conduit.ConduitBlock;
import de.marcel1853.crazypc.conduit.ConduitGeometry;
import de.marcel1853.crazypc.conduit.Facades;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.BlockOutlineRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.client.event.ExtractBlockOutlineRenderStateEvent;

/** Umriss beim Anschauen eines Leitungsbündels: nur um die angezielte Leitung, sonst wie bei jedem Block. */
final class ConduitOutline {
    /** Hell statt schwarz: Auf den dunklen Rohren wäre der übliche Umriss kaum zu sehen. */
    private static final int COLOR = 0xC0DCE6F5;

    private ConduitOutline() {
    }

    static void extract(ExtractBlockOutlineRenderStateEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !(event.getBlockState().getBlock() instanceof ConduitBlock)) return;
        if (Facades.hides(event.getLevel(), event.getBlockPos(), mc.player)) return;   // Fassade: Umriss wie jeder Block
        ConduitGeometry.Arms arms = Facades.only(ConduitBlock.arms(event.getLevel(), event.getBlockPos()), Facades.mask(mc.player));
        if (arms == null) return;
        VoxelShape shape = ConduitGeometry.shape(arms, ConduitBlock.aimed(event.getLevel(), event.getBlockPos(), mc.player));
        event.addCustomRenderer((state, out, pose, level) -> {
            draw(state, shape, out, pose, level.cameraRenderState.pos);
            return true;   // den Umriss des ganzen Bündels weglassen
        });
    }

    /** Wie LevelRenderer#submitBlockOutline, nur mit eigener Form. */
    private static void draw(BlockOutlineRenderState state, VoxelShape shape, SubmitNodeCollector out, PoseStack pose, Vec3 camera) {
        Minecraft mc = Minecraft.getInstance();
        BlockPos pos = state.pos();
        pose.pushPose();
        pose.translate(pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z);
        float width = mc.gameRenderer.gameRenderState().windowRenderState.appropriateLineWidth;
        if (state.highContrast()) {
            out.submitShapeOutline(pose, shape, RenderTypes.secondaryBlockOutline(), 0xFF000000, 7, state.isTranslucent());
            out.submitShapeOutline(pose, shape, RenderTypes.linesDepthBias(), 0xFF57FFE1, width, state.isTranslucent());
        } else {
            var type = mc.gameRenderer.useImprovedTransparency() ? RenderTypes.linesTranslucentNoDepthWrite() : RenderTypes.linesTranslucent();
            out.submitShapeOutline(pose, shape, type, COLOR, width, state.isTranslucent());
        }
        pose.popPose();
    }
}
