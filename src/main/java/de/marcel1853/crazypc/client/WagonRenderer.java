package de.marcel1853.crazypc.client;

import com.mojang.blaze3d.vertex.PoseStack;
import de.marcel1853.crazypc.train.Wagon;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.AABB;

/** Zeichnet einen Waggon; die Kupplungsstangen gehören zur Lok. */
public class WagonRenderer extends EntityRenderer<Wagon, WagonRenderer.State> {
    public static class State extends EntityRenderState {
        float yaw, pitch;
        String model = "wagon";
    }

    public WagonRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.7f;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    protected AABB getBoundingBoxForCulling(Wagon w, float partialTicks) {
        return super.getBoundingBoxForCulling(w, partialTicks).inflate(0.6);
    }

    @Override
    public void extractRenderState(Wagon w, State s, float partialTicks) {
        super.extractRenderState(w, s, partialTicks);
        s.yaw = w.getYRot(partialTicks);
        s.pitch = w.getXRot(partialTicks);
        s.model = TrainModels.name("wagon", w.look(), false);
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        super.submit(s, pose, out, camera);
        TrainModels.draw(s.model, pose, out, s.lightCoords, s.yaw, s.pitch);
    }
}
