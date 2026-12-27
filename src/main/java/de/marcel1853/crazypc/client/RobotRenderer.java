package de.marcel1853.crazypc.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.computer.PixelBuffer;
import de.marcel1853.crazypc.robot.RobotBlockEntity;
import de.marcel1853.crazypc.robot.RobotCore;
import de.marcel1853.crazypc.robot.RobotLook;
import de.marcel1853.crazypc.robot.RobotModule;
import de.marcel1853.crazypc.robot.RobotModuleItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.standalone.SimpleUnbakedStandaloneModel;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Der ganze Roboter: Gehäuse, Gesicht, Module als Kästen und Werkzeuge als echte Items links und rechts. */
public class RobotRenderer implements BlockEntityRenderer<RobotBlockEntity, RobotRenderer.State> {
    private static final Map<String, StandaloneModelKey<BlockStateModelPart>> KEYS = new HashMap<>();
    private static final int[] NO_TINT = new int[0];
    private static final String[] SIDES = {"left", "right", "back"};
    /** Bildfläche auf der Vorderseite (Norden) in Modellpixeln; aus Sicht des Betrachters ist links großes x. */
    private static final float X0 = 13.0375f, X1 = 2.9625f, Y0 = 12.7625f, Y1 = 4.30625f, Z = 0.985f;

    public static class State extends BlockEntityRenderState {
        float x, y, z, angle;
        final float[] swing = new float[2];
        @Nullable Identifier face, own;
        final String[] modules = new String[RobotCore.GEAR];
        final ItemStackRenderState[] tools = {new ItemStackRenderState(), new ItemStackRenderState()};
    }

    private final ItemModelResolver items;

    public RobotRenderer(BlockEntityRendererProvider.Context context) {
        items = context.itemModelResolver();
    }

    public static void registerModels(ModelEvent.RegisterStandalone event) {
        register(event, "robot");
        for (RobotModule m : RobotModule.values()) for (String side : SIDES) register(event, m.id + "_" + side);
    }

    private static void register(ModelEvent.RegisterStandalone event, String name) {
        event.register(KEYS.computeIfAbsent(name, n -> new StandaloneModelKey<>(() -> "crazypc robot " + n)),
                SimpleUnbakedStandaloneModel.simpleModelWrapper(Identifier.fromNamespaceAndPath(CrazyPC.MODID, "block/robot_v1/" + name)));
    }

    static Identifier faceTexture(String name) {
        return Identifier.fromNamespaceAndPath(CrazyPC.MODID, "textures/block/robot/face_" + name + ".png");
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
    public AABB getRenderBoundingBox(RobotBlockEntity be) {
        return new AABB(be.getBlockPos()).inflate(1);
    }

    @Override
    public void extractRenderState(RobotBlockEntity be, State s, float partialTicks, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(be, s, partialTicks, camera, breaking);
        RobotLook look = be.look;
        s.x = look.offset(Direction.Axis.X, partialTicks);
        s.y = look.offset(Direction.Axis.Y, partialTicks);
        s.z = look.offset(Direction.Axis.Z, partialTicks);
        s.angle = 180 - be.getFacing().toYRot() - look.angle(partialTicks);
        PixelBuffer own = look.own;
        s.own = own == null ? null : PixelTextures.get(own, true);
        s.face = own != null ? null : faceTexture(look.face.equals("normal") && look.blinking() ? "blink" : look.face);
        for (int i = 0; i < RobotCore.GEAR; i++) {
            ItemStack item = look.gear[i];
            s.modules[i] = item.getItem() instanceof RobotModuleItem m ? m.module.id + "_" + SIDES[i] : null;
            if (i < 2) s.swing[i] = look.swing(i, partialTicks);
            if (i < 2) items.updateForTopItem(s.tools[i], s.modules[i] == null ? item : ItemStack.EMPTY, ItemDisplayContext.FIXED, be.getLevel(), null, 0);
        }
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        pose.pushPose();
        pose.translate(0.5f + s.x, s.y, 0.5f + s.z);
        pose.rotateDegrees(Axis.YP, s.angle);
        pose.translate(-0.5f, 0, -0.5f);
        part(s, pose, out, "robot");
        for (String m : s.modules) if (m != null) part(s, pose, out, m);
        tool(s, s.tools[RobotCore.LEFT], pose, out, 1.2f, s.swing[RobotCore.LEFT]);
        tool(s, s.tools[RobotCore.RIGHT], pose, out, 14.8f, s.swing[RobotCore.RIGHT]);
        pose.scale(1 / 16f, 1 / 16f, 1 / 16f);
        if (s.face != null) picture(pose, out, s.face);
        if (s.own != null) picture(pose, out, s.own);
        pose.popPose();
    }

    private static void picture(PoseStack pose, SubmitNodeCollector out, Identifier texture) {
        int light = LightCoordsUtil.FULL_BRIGHT;
        out.submitCustomGeometry(pose, RenderTypes.textPolygonOffset(texture), (m, buf) -> {
            buf.addVertex(m, X0, Y1, Z).setColor(-1).setUv(0, 1).setLight(light);
            buf.addVertex(m, X1, Y1, Z).setColor(-1).setUv(1, 1).setLight(light);
            buf.addVertex(m, X1, Y0, Z).setColor(-1).setUv(1, 0).setLight(light);
            buf.addVertex(m, X0, Y0, Z).setColor(-1).setUv(0, 0).setLight(light);
        });
    }

    private static void part(State s, PoseStack pose, SubmitNodeCollector out, String name) {
        BlockStateModelPart model = Minecraft.getInstance().getModelManager().getStandaloneModel(KEYS.get(name));
        if (model != null) out.submitBlockModel(pose, Sheets.cutoutBlockItemSheet(), List.of(model), NO_TINT, s.lightCoords, OverlayTexture.NO_OVERLAY, 0);
    }

    /** Werkzeug flach an der Seite, der Kopf zeigt nach vorn. */
    private static void tool(State s, ItemStackRenderState item, PoseStack pose, SubmitNodeCollector out, float x, float swing) {
        if (item.isEmpty()) return;
        pose.pushPose();
        pose.translate(x / 16, 8 / 16f, 7 / 16f);
        pose.rotateDegrees(Axis.XP, -swing);   // schlägt nach vorn
        pose.rotateDegrees(Axis.YP, -90);
        // um den Stiel wenden: Schneide von Axt und Hacke nach vorn
        pose.rotateDegrees(Axis.ZP, 135);
        pose.rotateDegrees(Axis.XP, 180);
        pose.rotateDegrees(Axis.ZP, -135);
        pose.scale(0.7f, 0.7f, 0.7f);
        item.submit(pose, out, s.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
    }
}
