package de.marcel1853.crazypc.client;

import com.mojang.blaze3d.vertex.PoseStack;
import de.marcel1853.crazypc.train.Locomotive;
import de.marcel1853.crazypc.train.Train;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Zeichnet die Lok und die Kupplungsstangen zwischen den Wagen ihres Zugs. */
public class LocomotiveRenderer extends EntityRenderer<Locomotive> {
    public LocomotiveRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.7f;
    }

    @Override
    public ResourceLocation getTextureLocation(Locomotive l) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    @Override
    public void render(Locomotive l, float entityYaw, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(l, entityYaw, partialTicks, pose, buffers, light);
        TrainModels.draw(TrainModels.name(l.automatic() ? "auto" : "locomotive", l.look(), l.lightOn()), pose, buffers, light, Mth.rotLerp(partialTicks, l.yRotO, l.getYRot()), Mth.lerp(partialTicks, l.xRotO, l.getXRot()));
        Vec3 origin = l.getPosition(partialTicks), before = origin;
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
                pose.pushPose();
                pose.translate(middle.x, middle.y, middle.z);
                TrainModels.draw("bar", pose, buffers, light, (float) (Mth.atan2(-way.x, way.z) * Mth.RAD_TO_DEG), (float) -Math.toDegrees(Math.asin(way.y / length)));
                pose.popPose();
            }
            before = at;
            half = own;
        }
    }
}
