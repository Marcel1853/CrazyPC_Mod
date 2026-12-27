package de.marcel1853.crazypc.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.gps.GpsHeadBlock;
import de.marcel1853.crazypc.gps.GpsHeadBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Sheets;
import de.marcel1853.crazypc.port.model.SubmitNodeCollector;
import de.marcel1853.crazypc.port.model.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ModelEvent;
import org.jspecify.annotations.Nullable;

/** Die sieben Blöcke breite Schüssel auf dem Drehkopf; im Modell steht sie gerade und auf ein Drittel verkleinert. */
public class GpsDishRenderer implements BlockEntityRenderer<GpsHeadBlockEntity, GpsDishRenderer.State> {
    private static final ModelResourceLocation KEY = ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(CrazyPC.MODID, "block/gps_v1/dish"));
    /** Lager der Schüssel über dem Drehkopf und ihre Neigung. */
    private static final float PIVOT = 21.5f / 16, TILT = -22.5f, SCALE = 3;

    public static class State extends BlockEntityRenderer.State {
        float angle;
    }

    public GpsDishRenderer(BlockEntityRendererProvider.Context context) {
    }

    public static void registerModel(ModelEvent.RegisterAdditional event) {
        event.register(KEY);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public boolean shouldRender(GpsHeadBlockEntity be, Vec3 camera) {
        return be.getBlockState().getValue(GpsHeadBlock.FORMED) && BlockEntityRenderer.super.shouldRender(be, camera);
    }

    @Override
    public int getViewDistance() {
        return 256;
    }

    @Override
    public AABB getRenderBoundingBox(GpsHeadBlockEntity be) {
        return new AABB(be.getBlockPos()).inflate(4);
    }

    @Override
    public void extractRenderState(GpsHeadBlockEntity be, State s, float partialTicks, Vec3 camera, @Nullable Object breaking) {
        BlockEntityRenderer.super.extractRenderState(be, s, partialTicks, camera, breaking);
        s.angle = be.angle(partialTicks);
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector out, @Nullable Object camera) {
        BakedModel model = Minecraft.getInstance().getModelManager().getModel(KEY);
        if (model == null) return;
        pose.pushPose();
        pose.translate(0.5f, PIVOT, 0.5f);
        pose.mulPose(Axis.YP.rotationDegrees(-s.angle));
        pose.mulPose(Axis.XP.rotationDegrees(TILT));
        pose.scale(SCALE, SCALE, SCALE);
        pose.translate(-0.5f, -0.5f, -0.5f);
        out.submitBlockModel(pose, Sheets.cutoutBlockSheet(), model, s.lightCoords, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
