package de.marcel1853.crazypc.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.train.Locomotive;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ModelEvent;

/** Zeichnet die Lok und die Kupplungsstangen zwischen den Wagen ihres Zugs. */
public class LocomotiveRenderer extends EntityRenderer<Locomotive> {
    private static final ModelResourceLocation BODY = key("locomotive"), LIT = key("locomotive_on"), AUTO = key("auto"), AUTO_LIT = key("auto_on"), BAR = key("bar");

    public LocomotiveRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.7f;
    }

    private static ModelResourceLocation key(String name) {
        return ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(CrazyPC.MODID, "block/train_v1/" + name));
    }

    public static void registerModels(ModelEvent.RegisterAdditional event) {
        event.register(BODY);
        event.register(LIT);
        event.register(AUTO);
        event.register(AUTO_LIT);
        event.register(BAR);
    }

    @Override
    public ResourceLocation getTextureLocation(Locomotive l) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    @Override
    public void render(Locomotive l, float entityYaw, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(l, entityYaw, partialTicks, pose, buffers, light);
        part(pose, buffers, light, l.automatic() ? l.lightOn() ? AUTO_LIT : AUTO : l.lightOn() ? LIT : BODY, Mth.rotLerp(partialTicks, l.yRotO, l.getYRot()), Mth.lerp(partialTicks, l.xRotO, l.getXRot()));
        Vec3 origin = l.getPosition(partialTicks), before = origin;
        float half = 0.8f;
        for (int id : l.wagonIds()) {
            Entity e = l.level().getEntity(id);
            if (e == null) break;
            Vec3 at = e.getPosition(partialTicks), way = before.subtract(at);
            double length = way.length();
            if (length > 0.1 && length < 4) {
                // Mitte der Lücke: Die Lok ist etwas länger als eine Lore
                Vec3 middle = at.add(way.scale((0.625 + length - half) / 2 / length)).subtract(origin);
                pose.pushPose();
                pose.translate(middle.x, middle.y, middle.z);
                part(pose, buffers, light, BAR, (float) (Mth.atan2(-way.x, way.z) * Mth.RAD_TO_DEG), (float) -Math.toDegrees(Math.asin(way.y / length)));
                pose.popPose();
            }
            before = at;
            half = 0.625f;
        }
    }

    /** Die Modelle schauen nach Norden. */
    private static void part(PoseStack pose, MultiBufferSource buffers, int light, ModelResourceLocation key, float yaw, float pitch) {
        BakedModel model = Minecraft.getInstance().getModelManager().getModel(key);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180 - yaw));
        pose.mulPose(Axis.XP.rotationDegrees(-pitch));
        pose.translate(-0.5f, 0, -0.5f);
        Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(Sheets.cutoutBlockSheet()), null, model, 1, 1, 1, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
