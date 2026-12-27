package de.marcel1853.crazypc.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.gps.GpsHeadBlock;
import de.marcel1853.crazypc.gps.GpsHeadBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.standalone.SimpleUnbakedStandaloneModel;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** Die sieben Blöcke breite Schüssel auf dem Drehkopf; im Modell steht sie gerade und auf ein Drittel verkleinert. */
public class GpsDishRenderer implements BlockEntityRenderer<GpsHeadBlockEntity, GpsDishRenderer.State> {
    private static final StandaloneModelKey<BlockStateModelPart> KEY = new StandaloneModelKey<>(() -> "crazypc gps_dish");
    private static final int[] NO_TINT = new int[0];
    /** Lager der Schüssel über dem Drehkopf und ihre Neigung. */
    private static final float PIVOT = 21.5f / 16, TILT = -22.5f, SCALE = 3;

    public static class State extends BlockEntityRenderState {
        float angle;
    }

    public GpsDishRenderer(BlockEntityRendererProvider.Context context) {
    }

    public static void registerModel(ModelEvent.RegisterStandalone event) {
        event.register(KEY, SimpleUnbakedStandaloneModel.simpleModelWrapper(Identifier.fromNamespaceAndPath(CrazyPC.MODID, "block/gps_v1/dish")));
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
    public void extractRenderState(GpsHeadBlockEntity be, State s, float partialTicks, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(be, s, partialTicks, camera, breaking);
        s.angle = be.angle(partialTicks);
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        BlockStateModelPart model = Minecraft.getInstance().getModelManager().getStandaloneModel(KEY);
        if (model == null) return;
        pose.pushPose();
        pose.translate(0.5f, PIVOT, 0.5f);
        pose.rotateDegrees(Axis.YP, -s.angle);
        pose.rotateDegrees(Axis.XP, TILT);
        pose.scale(SCALE, SCALE, SCALE);
        pose.translate(-0.5f, -0.5f, -0.5f);
        out.submitBlockModel(pose, Sheets.cutoutBlockItemSheet(), List.of(model), NO_TINT, s.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
    }
}
