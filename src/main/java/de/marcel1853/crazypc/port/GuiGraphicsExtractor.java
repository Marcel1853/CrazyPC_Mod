package de.marcel1853.crazypc.port;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** Zeichenfläche für Fenster; heißt und funktioniert wie in neueren Minecraft-Versionen, gezeichnet wird mit {@link GuiGraphics}. */
public final class GuiGraphicsExtractor {
    /** Abstand zwischen zwei Ebenen; Items sind bis zu 232 hoch. */
    private static final int LAYER = 250;

    public final GuiGraphics real;
    private final Pose pose;
    private float top;
    private @Nullable Runnable tooltip;

    public GuiGraphicsExtractor(GuiGraphics real) {
        this.real = real;
        pose = new Pose(real.pose());
    }

    /** Verschieben und Vergrößern in der Ebene. */
    public record Pose(PoseStack real) {
        public Pose pushMatrix() {
            real.pushPose();
            return this;
        }

        public Pose popMatrix() {
            real.popPose();
            return this;
        }

        public Pose translate(float x, float y) {
            real.translate(x, y, 0);
            return this;
        }

        public Pose scale(float x, float y) {
            real.scale(x, y, 1);
            return this;
        }
    }

    public Pose pose() {
        return pose;
    }

    /** Alles Weitere liegt über allem bisher Gezeichneten, auch über Items. */
    public void nextStratum() {
        real.pose().translate(0, 0, LAYER);
        top = Math.max(top, real.pose().last().pose().m32());
    }

    public int guiWidth() {
        return real.guiWidth();
    }

    public int guiHeight() {
        return real.guiHeight();
    }

    /** Der Ausschnitt folgt hier der Verschiebung und Vergrößerung. */
    public void enableScissor(int x0, int y0, int x1, int y1) {
        Matrix4f m = real.pose().last().pose();
        Vector3f a = m.transformPosition(new Vector3f(x0, y0, 0)), b = m.transformPosition(new Vector3f(x1, y1, 0));
        real.enableScissor((int) Math.floor(a.x), (int) Math.floor(a.y), (int) Math.ceil(b.x), (int) Math.ceil(b.y));
    }

    public void disableScissor() {
        real.disableScissor();
    }

    public void fill(int x0, int y0, int x1, int y1, int color) {
        real.fill(x0, y0, x1, y1, color);
    }

    public void fillGradient(int x0, int y0, int x1, int y1, int from, int to) {
        real.fillGradient(x0, y0, x1, y1, from, to);
    }

    public void outline(int x, int y, int w, int h, int color) {
        real.renderOutline(x, y, w, h, color);
    }

    public void text(Font f, String s, int x, int y, int color) {
        real.drawString(f, s, x, y, color);
    }

    public void text(Font f, String s, int x, int y, int color, boolean shadow) {
        real.drawString(f, s, x, y, color, shadow);
    }

    public void text(Font f, Component s, int x, int y, int color) {
        real.drawString(f, s, x, y, color);
    }

    public void text(Font f, Component s, int x, int y, int color, boolean shadow) {
        real.drawString(f, s, x, y, color, shadow);
    }

    public void text(Font f, FormattedCharSequence s, int x, int y, int color, boolean shadow) {
        real.drawString(f, s, x, y, color, shadow);
    }

    public void centeredText(Font f, String s, int x, int y, int color) {
        real.drawCenteredString(f, s, x, y, color);
    }

    public void centeredText(Font f, Component s, int x, int y, int color) {
        real.drawCenteredString(f, s, x, y, color);
    }

    public void item(ItemStack s, int x, int y) {
        real.renderItem(s, x, y);
    }

    public void itemDecorations(Font f, ItemStack s, int x, int y) {
        real.renderItemDecorations(f, s, x, y);
    }

    /** Bild von (x0, y0) bis (x1, y1) mit dem Ausschnitt u0–u1, v0–v1 (0 bis 1). */
    public void blit(ResourceLocation texture, int x0, int y0, int x1, int y1, float u0, float u1, float v0, float v1) {
        real.flush();
        RenderSystem.setShaderTexture(0, texture);
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        Matrix4f m = real.pose().last().pose();
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        b.addVertex(m, x0, y0, 0).setUv(u0, v0);
        b.addVertex(m, x0, y1, 0).setUv(u0, v1);
        b.addVertex(m, x1, y1, 0).setUv(u1, v1);
        b.addVertex(m, x1, y0, 0).setUv(u1, v0);
        BufferUploader.drawWithShader(b.buildOrThrow());
        RenderSystem.disableBlend();
    }

    public void setTooltipForNextFrame(Component text, int x, int y) {
        setTooltipForNextFrame(net.minecraft.client.Minecraft.getInstance().font, text, x, y);
    }

    public void setTooltipForNextFrame(Font f, Component text, int x, int y) {
        tooltip = () -> real.renderTooltip(f, text, x, y);
    }

    public void setTooltipForNextFrame(Font f, ItemStack s, int x, int y) {
        tooltip = () -> real.renderTooltip(f, s, x, y);
    }

    public void setTooltipForNextFrame(Font f, List<? extends FormattedCharSequence> lines, int x, int y) {
        tooltip = () -> real.renderTooltip(f, lines, x, y);
    }

    /** Hinweis an der Maus ganz oben zeichnen, sobald das Fenster fertig ist. */
    void finish() {
        if (tooltip == null) return;
        real.pose().pushPose();
        real.pose().translate(0, 0, top);
        tooltip.run();
        real.pose().popPose();
        tooltip = null;
    }
}
