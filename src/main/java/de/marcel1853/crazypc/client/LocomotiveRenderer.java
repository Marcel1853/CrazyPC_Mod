package de.marcel1853.crazypc.client;

import com.mojang.blaze3d.vertex.PoseStack;
import de.marcel1853.crazypc.train.Locomotive;
import de.marcel1853.crazypc.train.Train;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Zeichnet die Lok und die Kupplungsstangen zwischen den Wagen ihres Zugs. */
public class LocomotiveRenderer extends EntityRenderer<Locomotive, LocomotiveRenderer.State> {
    /** Kupplungsstange: Mitte neben der Lok, Drehung und Neigung. */
    record Bar(Vec3 at, float yaw, float pitch) {
    }

    public static class State extends EntityRenderState {
        float yaw, pitch;
        String model = "locomotive";
        final List<Bar> bars = new ArrayList<>();
    }

    public LocomotiveRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.7f;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    protected AABB getBoundingBoxForCulling(Locomotive l, float partialTicks) {
        return super.getBoundingBoxForCulling(l, partialTicks).inflate(1 + 1.5 * l.wagonIds().length);
    }

    @Override
    public void extractRenderState(Locomotive l, State s, float partialTicks) {
        super.extractRenderState(l, s, partialTicks);
        s.yaw = l.getYRot(partialTicks);
        s.pitch = l.getXRot(partialTicks);
        s.model = TrainModels.name(l.automatic() ? "auto" : "locomotive", l.look(), l.lightOn());
        s.bars.clear();
        Vec3 origin = new Vec3(s.x, s.y, s.z), before = origin;
        double half = Train.half(l);
        for (int id : l.wagonIds()) {
            Entity e = l.level().getEntity(id);
            if (e == null) break;
            Vec3 at = e.getPosition(partialTicks), way = before.subtract(at);
            double length = way.length();
            double own = Train.half(e);
            if (length > 0.1 && length < 4) {
                // Mitte der Lücke: Loks und Waggons sind länger als eine Lore
                Vec3 middle = at.add(way.scale((own + length - half) / 2 / length)).subtract(origin);
                s.bars.add(new Bar(middle, yaw(way), (float) -Math.toDegrees(Math.asin(way.y / length))));
            }
            before = at;
            half = own;
        }
    }

    private static float yaw(Vec3 way) {
        return (float) (Mth.atan2(-way.x, way.z) * Mth.RAD_TO_DEG);
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        super.submit(s, pose, out, camera);
        TrainModels.draw(s.model, pose, out, s.lightCoords, s.yaw, s.pitch);
        for (Bar b : s.bars) {
            pose.pushPose();
            pose.translate(b.at.x, b.at.y, b.at.z);
            TrainModels.draw("bar", pose, out, s.lightCoords, b.yaw, b.pitch);
            pose.popPose();
        }
    }
}
