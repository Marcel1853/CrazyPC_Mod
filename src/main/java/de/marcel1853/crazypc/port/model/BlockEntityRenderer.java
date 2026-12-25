package de.marcel1853.crazypc.port.model;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Zeichnen von Blöcken in zwei Schritten: erst die Werte merken, dann zeichnen. */
public interface BlockEntityRenderer<T extends BlockEntity, S extends BlockEntityRenderer.State> extends net.minecraft.client.renderer.blockentity.BlockEntityRenderer<T> {
    class State {
        public int lightCoords;
    }

    S createRenderState();

    default void extractRenderState(T be, S state, float partialTicks, Vec3 camera, @Nullable Object breaking) {
    }

    void submit(S state, PoseStack pose, SubmitNodeCollector out, @Nullable Object camera);

    @Override
    default void render(T be, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        S s = createRenderState();
        s.lightCoords = light;
        extractRenderState(be, s, partialTicks, Minecraft.getInstance().gameRenderer.getMainCamera().getPosition(), null);
        submit(s, pose, new SubmitNodeCollector(buffers), null);
    }
}
