package de.marcel1853.crazypc.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.marcel1853.crazypc.client.plan.PlanFrame;
import de.marcel1853.crazypc.client.plan.PlanHologram;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Zeichnet das {@link PlanHologram}: das ganze Bauwerk in einem Stück, verdeckte Seiten fehlen schon. */
final class PlanRenderer {
    /** Ein Block mit den Flächen, die zu sehen sind. */
    private record Piece(float x, float y, float z, float size, boolean wrong, List<BakedQuad> quads) {
    }

    private static List<PlanHologram.Ghost> shown = List.of();
    private static List<Piece> pieces = List.of();

    private PlanRenderer() {
    }

    static void submit(RenderLevelStageEvent e) {
        List<PlanHologram.Ghost> ghosts = PlanHologram.ghosts();
        BlockPos at = PlanHologram.origin();
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || at == null || ghosts.isEmpty()) return;
        if (ghosts != shown) {
            pieces = pieces(ghosts);
            shown = ghosts;
        }
        Vec3 eye = e.getCamera().getPosition();
        PoseStack pose = e.getPoseStack();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        VertexConsumer out = buffers.getBuffer(Sheets.translucentCullBlockSheet());
        float alpha = (130 + 20 * Mth.sin((System.currentTimeMillis() % 2000) / 2000f * Mth.TWO_PI)) / 255;
        pose.pushPose();
        pose.translate(at.getX() - eye.x, at.getY() - eye.y, at.getZ() - eye.z);
        for (Piece p : pieces) {
            int c = p.wrong ? HologramRenderer.BLOCKED : HologramRenderer.FREE;
            pose.pushPose();
            pose.translate(p.x, p.y, p.z);
            if (p.size != 1) pose.scale(p.size, p.size, p.size);
            for (BakedQuad q : p.quads) {
                out.putBulkData(pose.last(), q, (c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, alpha, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            }
            pose.popPose();
        }
        buffers.endBatch(Sheets.translucentCullBlockSheet());
        pose.popPose();
    }

    /** Rahmen um den Bereich, den das Blaupausenpapier gerade aufnimmt. */
    static void frame(RenderLevelStageEvent e) {
        PlanFrame.Box box = PlanFrame.box();
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || box == null) return;
        Vec3 eye = e.getCamera().getPosition();
        PoseStack pose = e.getPoseStack();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        VertexConsumer out = buffers.getBuffer(Sheets.translucentCullBlockSheet());
        int c = box.fits() ? HologramRenderer.FREE : HologramRenderer.BLOCKED;
        List<BakedQuad> quads = HologramRenderer.quads(Blocks.SNOW_BLOCK.defaultBlockState(), 63);
        pose.pushPose();
        pose.translate(box.at().getX() - eye.x, box.at().getY() - eye.y, box.at().getZ() - eye.z);
        for (float[] b : bars(box)) {
            pose.pushPose();
            pose.translate(b[0], b[1], b[2]);
            pose.scale(b[3], b[4], b[5]);
            for (BakedQuad q : quads) {
                out.putBulkData(pose.last(), q, (c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, 0.88f, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            }
            pose.popPose();
        }
        buffers.endBatch(Sheets.translucentCullBlockSheet());
        pose.popPose();
    }

    /** Die zwölf Kanten als dünne Balken: Ort und Maße. */
    private static List<float[]> bars(PlanFrame.Box box) {
        float t = 0.08f, o = 0.02f, w = box.width() + 2 * o, h = box.height() + 2 * o, l = box.length() + 2 * o;   // knapp außen, sonst flimmert es
        List<float[]> out = new ArrayList<>(12);
        for (int i = 0; i < 4; i++) {
            boolean p = (i & 1) != 0, q = (i & 2) != 0;
            out.add(new float[]{-o, p ? h - t - o : -o, q ? l - t - o : -o, w, t, t});
            out.add(new float[]{p ? w - t - o : -o, -o, q ? l - t - o : -o, t, h, t});
            out.add(new float[]{p ? w - t - o : -o, q ? h - t - o : -o, -o, t, t, l});
        }
        return out;
    }

    private static List<Piece> pieces(List<PlanHologram.Ghost> ghosts) {
        Map<BlockState, Map<Integer, List<BakedQuad>>> models = new HashMap<>();
        List<Piece> out = new ArrayList<>(ghosts.size());
        for (PlanHologram.Ghost g : ghosts) {
            BlockState state = g.wrong() ? Blocks.SNOW_BLOCK.defaultBlockState() : g.state();
            List<BakedQuad> quads = models.computeIfAbsent(state, s -> new HashMap<>()).computeIfAbsent(g.sides(), n -> HologramRenderer.quads(state, n));
            float size = g.wrong() ? 1.02f : 1;   // rot außen um den falschen Block
            if (state.is(Blocks.LIGHT) || state.is(Blocks.BARRIER)) continue;   // auch gebaut unsichtbar
            if (quads.isEmpty() && HologramRenderer.quads(state, 63).isEmpty()) {   // Truhen, Betten oder Wasser haben kein festes Modell: kleiner Würfel
                quads = HologramRenderer.quads(Blocks.SNOW_BLOCK.defaultBlockState(), 63);
                size = 0.7f;
            }
            if (quads.isEmpty()) continue;
            float off = (1 - size) / 2;
            out.add(new Piece(g.x() + off, g.y() + off, g.z() + off, size, g.wrong(), quads));
        }
        return out;
    }
}
