package de.marcel1853.crazypc.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.Direction;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Zeichnet das {@link Hologram}: fehlende Blöcke bläulich durchsichtig, rot, wo etwas anderes im Weg steht. */
final class HologramRenderer {
    static final int FREE = 0xA8E4FF, BLOCKED = 0xFF5A4D;

    private HologramRenderer() {
    }

    static void submit(SubmitCustomGeometryEvent e) {
        if (Hologram.ghosts().isEmpty() && Hologram.labels().isEmpty()) return;
        CameraRenderState camera = e.getLevelRenderState().cameraRenderState;
        PoseStack pose = e.getPoseStack();
        int alpha = 130 + Math.round(35 * Mth.sin((System.currentTimeMillis() % 2000) / 2000f * Mth.TWO_PI));
        QuadInstance free = look(alpha << 24 | FREE), blocked = look(alpha << 24 | BLOCKED);
        Map<BlockState, List<BakedQuad>> models = new HashMap<>();
        for (Hologram.Ghost g : Hologram.ghosts()) {
            List<BakedQuad> quads = models.computeIfAbsent(g.state(), s -> quads(s, 63));
            float size = g.blocked() ? 1.02f : 0.98f;   // rot außen um den falschen Block, sonst knapp im freien Platz
            pose.pushPose();
            pose.translate(g.at().getX() + 0.5 - camera.pos.x, g.at().getY() + 0.5 - camera.pos.y, g.at().getZ() + 0.5 - camera.pos.z);
            pose.scale(size, size, size);
            pose.translate(-0.5f, -0.5f, -0.5f);
            e.getSubmitNodeCollector().submitCustomGeometry(pose, Sheets.translucentBlockItemSheet(),
                    (m, buf) -> quads.forEach(q -> buf.putBakedQuad(m, q, g.blocked() ? blocked : free)));
            pose.popPose();
        }
        for (Hologram.Label l : Hologram.labels()) label(l, pose, e.getSubmitNodeCollector(), camera);
    }

    private static void label(Hologram.Label l, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        Font font = Minecraft.getInstance().font;
        var lines = font.split(l.text(), 150);
        pose.pushPose();
        pose.translate(l.at().x - camera.pos.x, l.at().y - camera.pos.y, l.at().z - camera.pos.z);
        pose.rotate(camera.orientation);
        pose.scale(0.02f, -0.02f, 0.02f);
        for (int i = 0; i < lines.size(); i++) {
            out.submitText(pose, -font.width(lines.get(i)) / 2f, (i - lines.size()) * 10, lines.get(i), false, Font.DisplayMode.SEE_THROUGH, LightCoordsUtil.FULL_BRIGHT, 0xFFFFFFFF, 0xB0101822, 0);
        }
        pose.popPose();
    }

    private static final QuadInstance MINI = look(0xD8FFFFFF);
    private static final Map<BlockState, List<BakedQuad>> MINIS = new HashMap<>();

    /** Ein Block in einem Hologramm-Gerät, leicht durchsichtig und immer hell. Ohne festes Modell (Truhe, Wasser) ein Würfel. */
    static void mini(PoseStack pose, SubmitNodeCollector out, BlockState state) {
        List<BakedQuad> quads = MINIS.computeIfAbsent(state, s -> {
            List<BakedQuad> q = quads(s, 63);
            return q.isEmpty() ? quads(net.minecraft.world.level.block.Blocks.SNOW_BLOCK.defaultBlockState(), 63) : q;
        });
        out.submitCustomGeometry(pose, Sheets.translucentBlockItemSheet(), (m, buf) -> quads.forEach(q -> buf.putBakedQuad(m, q, MINI)));
    }

    /** Neue Texturen: gemerkte Flächen verwerfen. */
    static void forget() {
        MINIS.clear();
    }

    static QuadInstance look(int color) {
        QuadInstance q = new QuadInstance();
        for (int i = 0; i < 4; i++) {
            q.setColor(i, color);
            q.setLightCoords(i, LightCoordsUtil.FULL_BRIGHT);
        }
        return q;
    }

    /** Flächen eines Blocks; sides = Seiten, die zu sehen sind, als Bits. */
    static List<BakedQuad> quads(BlockState state, int sides) {
        List<BlockStateModelPart> parts = new ArrayList<>();
        Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(state).collectParts(RandomSource.create(0), parts);
        List<BakedQuad> out = new ArrayList<>();
        for (BlockStateModelPart p : parts) {
            out.addAll(p.getQuads(null));
            for (Direction d : Direction.values()) if ((sides >> d.ordinal() & 1) != 0) out.addAll(p.getQuads(d));
        }
        return out;
    }
}
