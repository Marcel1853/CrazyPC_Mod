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
import de.marcel1853.crazypc.port.model.SubmitNodeCollector;
import de.marcel1853.crazypc.port.model.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ModelEvent;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/** Der ganze Roboter: Gehäuse, Gesicht, Module als Kästen und Werkzeuge als echte Items links und rechts. */
public class RobotRenderer implements BlockEntityRenderer<RobotBlockEntity, RobotRenderer.State> {
    private static final Map<String, ModelResourceLocation> KEYS = new HashMap<>();
    private static final String[] SIDES = {"left", "right", "back"};
    /** Bildfläche auf der Vorderseite (Norden) in Modellpixeln; aus Sicht des Betrachters ist links großes x. */
    private static final float X0 = 13.0375f, X1 = 2.9625f, Y0 = 12.7625f, Y1 = 4.30625f, Z = 0.985f;

    public static class State extends BlockEntityRenderer.State {
        float x, y, z, angle;
        final float[] swing = new float[2];
        @Nullable ResourceLocation face, own;
        final String[] modules = new String[RobotCore.GEAR];
        final ItemStack[] tools = {ItemStack.EMPTY, ItemStack.EMPTY};
    }

    public RobotRenderer(BlockEntityRendererProvider.Context context) {
    }

    public static void registerModels(ModelEvent.RegisterAdditional event) {
        register(event, "robot");
        for (RobotModule m : RobotModule.values()) for (String side : SIDES) register(event, m.id + "_" + side);
    }

    private static void register(ModelEvent.RegisterAdditional event, String name) {
        event.register(KEYS.computeIfAbsent(name, n -> ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(CrazyPC.MODID, "block/robot_v1/" + n))));
    }

    static ResourceLocation faceTexture(String name) {
        return ResourceLocation.fromNamespaceAndPath(CrazyPC.MODID, "textures/block/robot/face_" + name + ".png");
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
    public void extractRenderState(RobotBlockEntity be, State s, float partialTicks, Vec3 camera, @Nullable Object breaking) {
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
            if (i < 2) s.tools[i] = s.modules[i] == null ? item : ItemStack.EMPTY;
        }
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector out, @Nullable Object camera) {
        pose.pushPose();
        pose.translate(0.5f + s.x, s.y, 0.5f + s.z);
        pose.mulPose(Axis.YP.rotationDegrees(s.angle));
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

    private static void picture(PoseStack pose, SubmitNodeCollector out, ResourceLocation texture) {
        int light = LightTexture.FULL_BRIGHT;
        out.submitCustomGeometry(pose, RenderType.textPolygonOffset(texture), (m, buf) -> {
            buf.addVertex(m, X0, Y1, Z).setColor(-1).setUv(0, 1).setLight(light);
            buf.addVertex(m, X1, Y1, Z).setColor(-1).setUv(1, 1).setLight(light);
            buf.addVertex(m, X1, Y0, Z).setColor(-1).setUv(1, 0).setLight(light);
            buf.addVertex(m, X0, Y0, Z).setColor(-1).setUv(0, 0).setLight(light);
        });
    }

    private static void part(State s, PoseStack pose, SubmitNodeCollector out, String name) {
        BakedModel model = Minecraft.getInstance().getModelManager().getModel(KEYS.get(name));
        out.submitBlockModel(pose, Sheets.cutoutBlockSheet(), model, s.lightCoords, OverlayTexture.NO_OVERLAY);
    }

    /** Werkzeug flach an der Seite, der Kopf zeigt nach vorn. */
    private static void tool(State s, ItemStack item, PoseStack pose, SubmitNodeCollector out, float x, float swing) {
        if (item.isEmpty()) return;
        pose.pushPose();
        pose.translate(x / 16, 8 / 16f, 7 / 16f);
        pose.mulPose(Axis.XP.rotationDegrees(-swing));   // schlägt nach vorn
        pose.mulPose(Axis.YP.rotationDegrees(-90));
        // um den Stiel wenden: Schneide von Axt und Hacke nach vorn
        pose.mulPose(Axis.ZP.rotationDegrees(135));
        pose.mulPose(Axis.XP.rotationDegrees(180));
        pose.mulPose(Axis.ZP.rotationDegrees(-135));
        pose.scale(0.7f, 0.7f, 0.7f);
        Minecraft.getInstance().getItemRenderer().renderStatic(item, ItemDisplayContext.FIXED, s.lightCoords, OverlayTexture.NO_OVERLAY, pose, out.buffers(), Minecraft.getInstance().level, 0);
        pose.popPose();
    }
}
