package de.marcel1853.crazypc.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.rail.RailCrossing;
import de.marcel1853.crazypc.station.StationBlock;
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

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Balken und Blinklichter des Bahnübergangs. Der Balken besteht aus drei Stücken je Block, siehe design_crossing.py. */
public class CrossingRenderer implements BlockEntityRenderer<RailCrossing, CrossingRenderer.State> {
    private static final Map<String, StandaloneModelKey<BlockStateModelPart>> KEYS = new HashMap<>();
    private static final int[] NO_TINT = new int[0];
    /** Drehpunkt des Balkens im Modell und Winkel, wenn er oben ist. */
    private static final float PIVOT_X = 14 / 16f, PIVOT_Y = 8.5f / 16, PIVOT_Z = 7.5f / 16, OPEN = 88;

    static {
        for (String n : List.of("arm", "part", "part_open", "part_closed", "cap_open", "cap_closed", "lamp_left", "lamp_right"))
            KEYS.put(n, new StandaloneModelKey<>(() -> "crazypc crossing " + n));
    }

    public static class State extends BlockEntityRenderState {
        float yaw, angle;
        int parts;
        boolean closed;
        /** Leuchtendes Licht oder null. */
        @Nullable String lamp;
    }

    public CrossingRenderer(BlockEntityRendererProvider.Context context) {
    }

    public static void registerModels(ModelEvent.RegisterStandalone event) {
        KEYS.forEach((name, key) -> event.register(key, SimpleUnbakedStandaloneModel.simpleModelWrapper(Identifier.fromNamespaceAndPath(CrazyPC.MODID, "block/crossing_v1/" + name))));
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    @Override
    public AABB getRenderBoundingBox(RailCrossing be) {
        return new AABB(be.getBlockPos()).inflate(be.length() + 1);
    }

    @Override
    public void extractRenderState(RailCrossing be, State s, float partialTicks, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(be, s, partialTicks, camera, breaking);
        float t = be.lowered(partialTicks);
        s.yaw = 180 - be.getBlockState().getValue(StationBlock.FACING).toYRot();
        s.angle = OPEN * (1 - t * t * (3 - 2 * t));   // sanft anfahren und bremsen
        s.parts = be.length() * 3 - 1;
        s.closed = be.getBlockState().getValue(StationBlock.ON);
        s.lamp = !be.warning() || be.getLevel() == null ? null : be.getLevel().getGameTime() / 10 % 2 == 0 ? "lamp_left" : "lamp_right";
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        pose.pushPose();
        pose.translate(0.5f, 0, 0.5f);
        pose.rotateDegrees(Axis.YP, s.yaw);
        pose.translate(-0.5f, 0, -0.5f);
        if (s.lamp != null) draw(s.lamp, s, pose, out);
        pose.translate(PIVOT_X, PIVOT_Y, PIVOT_Z);
        pose.rotateDegrees(Axis.ZP, s.angle);
        pose.translate(-PIVOT_X, -PIVOT_Y, -PIVOT_Z);
        draw("arm", s, pose, out);
        String lit = s.closed ? "_closed" : "_open";
        for (int i = 0; i < s.parts; i++) {
            draw(i % 2 == 0 ? "part" + lit : "part", s, pose, out);
            pose.translate(1 / 3f, 0, 0);
        }
        draw("cap" + lit, s, pose, out);
        pose.popPose();
    }

    private static void draw(String name, State s, PoseStack pose, SubmitNodeCollector out) {
        BlockStateModelPart model = Minecraft.getInstance().getModelManager().getStandaloneModel(KEYS.get(name));
        if (model != null) out.submitBlockModel(pose, Sheets.cutoutBlockItemSheet(), List.of(model), NO_TINT, s.lightCoords, OverlayTexture.NO_OVERLAY, 0);
    }
}
