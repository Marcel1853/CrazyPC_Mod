package de.marcel1853.crazypc.client;

import com.mojang.blaze3d.vertex.PoseStack;
import de.marcel1853.crazypc.block.MonitorBlockEntity;
import de.marcel1853.crazypc.computer.PixelBuffer;
import de.marcel1853.crazypc.computer.Terminal;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

/**
 * Zeichnet den Bildschirminhalt eines (Mehrblock-)Monitors auf die Vorderseite.
 * Nur der Ursprungsblock (oben links) zeichnet – für den ganzen Verbund. Immer voll beleuchtet.
 */
public class MonitorRenderer implements BlockEntityRenderer<MonitorBlockEntity, MonitorRenderer.State> {
    /** Schriftpixel pro Zelle; 96 Schriftpixel = 1 Block bei Textgröße 1. */
    static final int CELL_W = 6, CELL_H = 9;

    public static class State extends BlockEntityRenderState {
        Direction facing = Direction.NORTH;
        int width = 1, height = 1;
        double scale = 1;
        @Nullable Terminal terminal;
        @Nullable Identifier pixels;
    }

    private final Font font;

    public MonitorRenderer(BlockEntityRendererProvider.Context context) {
        this.font = context.font();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(MonitorBlockEntity be, State state, float partialTicks, Vec3 cameraPosition,
                                   ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(be, state, partialTicks, cameraPosition, breakProgress);
        state.facing = be.getFacing();
        state.width = be.width;
        state.height = be.height;
        state.scale = be.textScale;
        // Von hinten ist der Bildschirm nicht zu sehen
        Vec3 look = cameraPosition.subtract(Vec3.atCenterOf(be.getBlockPos()));
        boolean front = look.x * state.facing.getStepX() + look.z * state.facing.getStepZ() > 0.4;
        state.terminal = front && be.isOrigin() ? be.terminal : null;
        PixelBuffer px = state.terminal == null ? null : state.terminal.getPixels();
        state.pixels = px == null ? null : PixelTextures.get(px, state.terminal.isColor());
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        Terminal t = state.terminal;
        if (t == null) return;
        int light = LightCoordsUtil.FULL_BRIGHT;
        pose.pushPose();
        pose.mulPose(faceMatrix(state.facing));
        // Glasfläche (zwischen den Rahmen) im Bildschirm-Dunkel
        float b = (float) MonitorBlockEntity.BORDER;
        pose.translate(0, 0, -0.5f / 16f + 0.002f);   // Glas liegt 0,5 px hinter der Rahmenvorderkante
        out.submitTextBackground(pose, b, b, state.width - b, state.height - b, Theme.SCREEN, Font.DisplayMode.POLYGON_OFFSET, light);

        pose.translate(b, b, 0.001f);
        float u = (float) (state.scale / 96.0);
        pose.scale(u, u, u);
        int w = t.getWidth(), h = t.getHeight();
        MonitorText text = MonitorText.get(t, font);
        for (MonitorText.Strip s : text.strips) {
            out.submitTextBackground(pose, s.from() * CELL_W, s.row() * CELL_H, s.to() * CELL_W, (s.row() + 1) * CELL_H,
                    s.color(), Font.DisplayMode.POLYGON_OFFSET, light);
        }
        // Pixelebene der Grafikkarte (zwischen Hintergrund und Text)
        if (state.pixels != null) {
            float pw = w * CELL_W, ph = h * CELL_H;
            pose.translate(0, 0, 0.25f);
            out.submitCustomGeometry(pose, RenderTypes.textPolygonOffset(state.pixels), (m, buf) -> {
                buf.addVertex(m, 0, ph, 0).setColor(-1).setUv(0, 1).setLight(light);
                buf.addVertex(m, pw, ph, 0).setColor(-1).setUv(1, 1).setLight(light);
                buf.addVertex(m, pw, 0, 0).setColor(-1).setUv(1, 0).setLight(light);
                buf.addVertex(m, 0, 0, 0).setColor(-1).setUv(0, 0).setLight(light);
            });
            pose.translate(0, 0, -0.25f);
        }
        pose.translate(0, 0, 0.5f);
        for (MonitorText.Line l : text.lines) {
            out.submitText(pose, 0, l.row() * CELL_H + 1, l.text(), false, Font.DisplayMode.POLYGON_OFFSET, light, -1, 0, 0);
        }
        pose.popPose();
    }

    /**
     * Koordinaten auf der Vorderseite: x nach rechts (aus Sicht des Betrachters), y nach unten,
     * z aus dem Bildschirm heraus; Ursprung in der oberen linken Ecke des Ursprungsblocks.
     */
    private static Matrix4f faceMatrix(Direction facing) {
        Direction right = MonitorBlockEntity.rightOf(facing);
        float rx = right.getStepX(), rz = right.getStepZ();
        float nx = facing.getStepX(), nz = facing.getStepZ();
        // Ecke: Vorderseite (Normale), linke Kante (gegen „rechts“), oben
        float cx = 0.5f + nx * 0.5f - rx * 0.5f;
        float cz = 0.5f + nz * 0.5f - rz * 0.5f;
        return new Matrix4f(
                rx, 0, rz, 0,
                0, -1, 0, 0,
                nx, 0, nz, 0,
                cx, 1, cz, 1);
    }

    @Override
    public AABB getRenderBoundingBox(MonitorBlockEntity be) {
        BlockPos pos = be.getBlockPos();
        if (!be.isOrigin()) return new AABB(pos);
        Direction right = MonitorBlockEntity.rightOf(be.getFacing());
        BlockPos far = pos.relative(right, be.width - 1).below(be.height - 1);
        return new AABB(Vec3.atLowerCornerOf(pos), Vec3.atLowerCornerOf(far)).expandTowards(1, 1, 1).inflate(0.1);
    }

    @Override
    public int getViewDistance() {
        return 96;
    }
}
