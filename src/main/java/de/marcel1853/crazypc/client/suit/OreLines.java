package de.marcel1853.crazypc.client.suit;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import de.marcel1853.crazypc.suit.SuitPayloads;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.OptionalDouble;

/** Zeichnet die Umrandungen des Erz-Sensors durch die Wände. */
final class OreLines extends RenderStateShard {
    private static final RenderType LINES = RenderType.create("crazypc_ore_lines", DefaultVertexFormat.POSITION_COLOR_NORMAL, VertexFormat.Mode.LINES, 1536, false, false,
            RenderType.CompositeState.builder().setShaderState(RENDERTYPE_LINES_SHADER).setLineState(new LineStateShard(OptionalDouble.of(2.5))).setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setDepthTestState(NO_DEPTH_TEST).setCullState(NO_CULL).setWriteMaskState(COLOR_WRITE).createCompositeState(false));

    private OreLines() {
        super("", () -> { }, () -> { });
    }

    static void draw(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || SuitSense.ores().isEmpty()) return;
        var level = Minecraft.getInstance().level;
        Vec3 eye = e.getCamera().getPosition();
        PoseStack pose = e.getPoseStack();
        var buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        VertexConsumer out = buffers.getBuffer(LINES);
        for (SuitPayloads.Ore o : SuitSense.ores()) {
            if (level.getBlockState(o.pos()).isAir()) continue;   // Abgebautes verschwindet sofort
            LevelRenderer.renderLineBox(pose, out, new AABB(o.pos()).inflate(-0.05).move(-eye.x, -eye.y, -eye.z),
                    (o.color() >> 16 & 255) / 255f, (o.color() >> 8 & 255) / 255f, (o.color() & 255) / 255f, 1);
        }
        RenderSystem.disableDepthTest();   // NO_DEPTH_TEST lässt eine eingeschaltete Tiefenprüfung an
        buffers.endBatch(LINES);
        RenderSystem.enableDepthTest();
    }
}
