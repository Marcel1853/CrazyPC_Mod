package de.marcel1853.crazypc.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.train.Locomotive;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.standalone.SimpleUnbakedStandaloneModel;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;

import java.util.ArrayList;
import java.util.List;

/** Zeichnet die Lok und die Kupplungsstangen zwischen den Wagen ihres Zugs. */
public class LocomotiveRenderer extends EntityRenderer<Locomotive, LocomotiveRenderer.State> {
    private static final StandaloneModelKey<BlockStateModelPart> BODY = new StandaloneModelKey<>(() -> "crazypc locomotive"), LIT = new StandaloneModelKey<>(() -> "crazypc locomotive on"),
            AUTO = new StandaloneModelKey<>(() -> "crazypc auto locomotive"), AUTO_LIT = new StandaloneModelKey<>(() -> "crazypc auto locomotive on"),
            BAR = new StandaloneModelKey<>(() -> "crazypc coupler");
    private static final int[] NO_TINT = new int[0];

    /** Kupplungsstange: Mitte neben der Lok, Drehung und Neigung. */
    record Bar(Vec3 at, float yaw, float pitch) {
    }

    public static class State extends EntityRenderState {
        float yaw, pitch;
        boolean lit, automatic;
        final List<Bar> bars = new ArrayList<>();
    }

    public LocomotiveRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.7f;
    }

    public static void registerModels(ModelEvent.RegisterStandalone event) {
        event.register(BODY, SimpleUnbakedStandaloneModel.simpleModelWrapper(id("locomotive")));
        event.register(LIT, SimpleUnbakedStandaloneModel.simpleModelWrapper(id("locomotive_on")));
        event.register(AUTO, SimpleUnbakedStandaloneModel.simpleModelWrapper(id("auto")));
        event.register(AUTO_LIT, SimpleUnbakedStandaloneModel.simpleModelWrapper(id("auto_on")));
        event.register(BAR, SimpleUnbakedStandaloneModel.simpleModelWrapper(id("bar")));
    }

    private static Identifier id(String name) {
        return Identifier.fromNamespaceAndPath(CrazyPC.MODID, "block/train_v1/" + name);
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
        s.lit = l.lightOn();
        s.automatic = l.automatic();
        s.bars.clear();
        Vec3 origin = new Vec3(s.x, s.y, s.z), before = origin;
        float half = 0.8f;
        for (int id : l.wagonIds()) {
            Entity e = l.level().getEntity(id);
            if (e == null) break;
            Vec3 at = e.getPosition(partialTicks), way = before.subtract(at);
            double length = way.length();
            if (length > 0.1 && length < 4) {
                // Mitte der Lücke: Die Lok ist etwas länger als eine Lore
                Vec3 middle = at.add(way.scale((0.625 + length - half) / 2 / length)).subtract(origin);
                s.bars.add(new Bar(middle, yaw(way), (float) -Math.toDegrees(Math.asin(way.y / length))));
            }
            before = at;
            half = 0.625f;
        }
    }

    private static float yaw(Vec3 way) {
        return (float) (Mth.atan2(-way.x, way.z) * Mth.RAD_TO_DEG);
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        super.submit(s, pose, out, camera);
        part(s, pose, out, s.automatic ? s.lit ? AUTO_LIT : AUTO : s.lit ? LIT : BODY, s.yaw, s.pitch);
        for (Bar b : s.bars) {
            pose.pushPose();
            pose.translate(b.at.x, b.at.y, b.at.z);
            part(s, pose, out, BAR, b.yaw, b.pitch);
            pose.popPose();
        }
    }

    /** Die Modelle schauen nach Norden. */
    private static void part(State s, PoseStack pose, SubmitNodeCollector out, StandaloneModelKey<BlockStateModelPart> key, float yaw, float pitch) {
        BlockStateModelPart model = Minecraft.getInstance().getModelManager().getStandaloneModel(key);
        if (model == null) return;
        pose.pushPose();
        pose.rotateDegrees(Axis.YP, 180 - yaw);
        pose.rotateDegrees(Axis.XP, -pitch);
        pose.translate(-0.5f, 0, -0.5f);
        out.submitBlockModel(pose, Sheets.cutoutBlockItemSheet(), List.of(model), NO_TINT, s.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
    }
}
