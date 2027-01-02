package de.marcel1853.crazypc.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Zeichnet das {@link Hologram}: fehlende Blöcke bläulich durchsichtig, rot, wo etwas anderes im Weg steht. */
final class HologramRenderer {
    static final int FREE = 0xA8E4FF, BLOCKED = 0xFF5A4D;

    private HologramRenderer() {
    }

    static void submit(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || Hologram.ghosts().isEmpty() && Hologram.labels().isEmpty()) return;
        Camera camera = e.getCamera();
        Vec3 eye = camera.getPosition();
        PoseStack pose = e.getPoseStack();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        float alpha = (130 + 35 * Mth.sin((System.currentTimeMillis() % 2000) / 2000f * Mth.TWO_PI)) / 255;
        Map<BlockState, List<BakedQuad>> models = new HashMap<>();
        var out = buffers.getBuffer(Sheets.translucentCullBlockSheet());
        for (Hologram.Ghost g : Hologram.ghosts()) {
            float size = g.blocked() ? 1.02f : 0.98f;   // rot außen um den falschen Block, sonst knapp im freien Platz
            int c = g.blocked() ? BLOCKED : FREE;
            pose.pushPose();
            pose.translate(g.at().getX() + 0.5 - eye.x, g.at().getY() + 0.5 - eye.y, g.at().getZ() + 0.5 - eye.z);
            pose.scale(size, size, size);
            pose.translate(-0.5f, -0.5f, -0.5f);
            for (BakedQuad q : models.computeIfAbsent(g.state(), s -> quads(s, 63))) {
                out.putBulkData(pose.last(), q, (c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, alpha, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            }
            pose.popPose();
        }
        buffers.endBatch(Sheets.translucentCullBlockSheet());
        for (Hologram.Label l : Hologram.labels()) label(l, pose, buffers, camera);
    }

    private static void label(Hologram.Label l, PoseStack pose, MultiBufferSource.BufferSource buffers, Camera camera) {
        Font font = Minecraft.getInstance().font;
        var lines = font.split(l.text(), 150);
        Vec3 eye = camera.getPosition();
        pose.pushPose();
        pose.translate(l.at().x - eye.x, l.at().y - eye.y, l.at().z - eye.z);
        pose.mulPose(camera.rotation());
        pose.scale(0.02f, -0.02f, 0.02f);
        // 1.21.1 malt den Hintergrund nach der Schrift: deshalb erst nur ihn (Text fast unsichtbar), dann die Schrift
        for (boolean text : new boolean[]{false, true}) {
            for (int i = 0; i < lines.size(); i++) {
                font.drawInBatch(lines.get(i), -font.width(lines.get(i)) / 2f, (i - lines.size()) * 10, text ? 0xFFFFFFFF : 0x04FFFFFF, false, pose.last().pose(), buffers,
                        Font.DisplayMode.SEE_THROUGH, text ? 0 : 0xB0101822, LightTexture.FULL_BRIGHT);
            }
            buffers.endBatch();
        }
        pose.popPose();
    }

    private static final Map<BlockState, List<BakedQuad>> MINIS = new HashMap<>();

    /** Ein Block in einem Hologramm-Gerät, leicht durchsichtig und immer hell. Ohne festes Modell (Truhe, Wasser) ein Würfel. */
    static void mini(PoseStack pose, de.marcel1853.crazypc.port.model.SubmitNodeCollector out, BlockState state) {
        List<BakedQuad> quads = MINIS.computeIfAbsent(state, s -> {
            List<BakedQuad> q = quads(s, 63);
            return q.isEmpty() ? quads(net.minecraft.world.level.block.Blocks.SNOW_BLOCK.defaultBlockState(), 63) : q;
        });
        out.submitCustomGeometry(pose, Sheets.translucentCullBlockSheet(), (m, buf) ->
                quads.forEach(q -> buf.putBulkData(m, q, 1, 1, 1, 0xD8 / 255f, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY)));
    }

    /** Neue Texturen: gemerkte Flächen verwerfen. */
    static void forget() {
        MINIS.clear();
    }

    /** Flächen eines Blocks; sides = Seiten, die zu sehen sind, als Bits. */
    static List<BakedQuad> quads(BlockState state, int sides) {
        BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
        List<BakedQuad> out = new ArrayList<>(model.getQuads(state, null, RandomSource.create(0)));
        for (Direction d : Direction.values()) if ((sides >> d.ordinal() & 1) != 0) out.addAll(model.getQuads(state, d, RandomSource.create(0)));
        return out;
    }
}
