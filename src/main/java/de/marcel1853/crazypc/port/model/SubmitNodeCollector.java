package de.marcel1853.crazypc.port.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.client.model.data.ModelData;

import java.util.function.BiConsumer;

/** Zeichenaufträge der neueren Versionen, sofort in die Puffer von 1.21.1 geschrieben. */
public record SubmitNodeCollector(MultiBufferSource buffers) {
    private static final RenderType PLAIN = RenderType.textPolygonOffset(ResourceLocation.withDefaultNamespace("textures/misc/white.png"));

    public void submitTextBackground(PoseStack pose, float x0, float y0, float x1, float y1, int color, Font.DisplayMode mode, int light) {
        VertexConsumer b = buffers.getBuffer(PLAIN);
        PoseStack.Pose m = pose.last();
        b.addVertex(m, x0, y1, 0).setColor(color).setUv(0, 1).setLight(light);
        b.addVertex(m, x1, y1, 0).setColor(color).setUv(1, 1).setLight(light);
        b.addVertex(m, x1, y0, 0).setColor(color).setUv(1, 0).setLight(light);
        b.addVertex(m, x0, y0, 0).setColor(color).setUv(0, 0).setLight(light);
    }

    public void submitCustomGeometry(PoseStack pose, RenderType type, BiConsumer<PoseStack.Pose, VertexConsumer> draw) {
        draw.accept(pose.last(), buffers.getBuffer(type));
    }

    public void submitText(PoseStack pose, float x, float y, FormattedCharSequence text, boolean shadow, Font.DisplayMode mode, int light, int color, int background, int outline) {
        Minecraft.getInstance().font.drawInBatch(text, x, y, color, shadow, pose.last().pose(), buffers, mode, background, light);
    }

    public void submitBlockModel(PoseStack pose, RenderType type, BakedModel model, int light, int overlay) {
        Minecraft.getInstance().getBlockRenderer().getModelRenderer()
                .renderModel(pose.last(), buffers.getBuffer(type), null, model, 1, 1, 1, light, overlay, ModelData.EMPTY, null);
    }
}
