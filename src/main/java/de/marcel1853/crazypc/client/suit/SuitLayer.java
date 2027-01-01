package de.marcel1853.crazypc.client.suit;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.suit.Suit;
import de.marcel1853.crazypc.suit.SuitItem;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Zeichnet die Technik-Rüstung an Spieler und Rüstungsständer. */
public class SuitLayer<S extends HumanoidRenderState, M extends HumanoidModel<S>> extends RenderLayer<S, M> {
    /** Wie weit das Visier offen ist, 0 bis 1. */
    public static final ContextKey<Float> OPEN = new ContextKey<>(id("suit_open"));
    /** Bild auf dem Bildschirmhelm; ohne gilt das aufgemalte Gesicht (Rüstungsständer). */
    public static final ContextKey<Identifier> FACE = new ContextKey<>(id("suit_face"));
    static final Identifier TEXTURE = id("textures/entity/suit/suit.png"), GLOW = id("textures/entity/suit/suit_glow.png");
    /** Drehpunkt der Klappe ab dem Hals. */
    private static final float HINGE_Y = -4.5f / 16, HINGE_Z = 0.5f / 16;
    /** Schultergelenk der Flügel und Ticks bis zum Ausklappen. */
    private static final float WING_X = 3.6f / 16, WING_Y = 1f / 16, UNFOLD = 7;

    public SuitLayer(RenderLayerParent<S, M> parent) {
        super(parent);
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(CrazyPC.MODID, path);
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector out, int light, S s, float yRot, float xRot) {
        if (s.isBaby) return;
        M m = getParentModel();
        boolean power = Suit.get(s.chestEquipment) > 0;
        int overlay = LivingEntityRenderer.getOverlayCoords(s, 0);
        if (s.headEquipment.getItem() instanceof SuitItem i) {
            Float moving = s.getRenderData(OPEN);
            float open = moving != null ? moving : Suit.open(s.headEquipment) ? 1 : 0;
            part(pose, out, m, m.head, i.screen ? "helm2" : "helm", 0, light, overlay, power, null);
            part(pose, out, m, m.head, i.screen ? "front2" : "visier", -(i.screen ? 88 : 62) * open, light, overlay, power, s.getRenderData(FACE));
        }
        if (is(s.chestEquipment)) {
            part(pose, out, m, m.body, "brustplatte", 0, light, overlay, power, null);
            part(pose, out, m, m.rightArm, "arm_rechts", 0, light, overlay, power, null);
            part(pose, out, m, m.leftArm, "arm_links", 0, light, overlay, power, null);
            if (s.isFallFlying && s instanceof AvatarRenderState a) {   // beim Gleiten klappen die Flügel aus dem Rücken
                float shut = 1 - Math.min(1, a.fallFlyingTimeInTicks / UNFOLD);
                part(pose, out, m, m.body, "schwinge_rechts", 80 * shut * shut, light, overlay, power, null);
                part(pose, out, m, m.body, "schwinge_links", -80 * shut * shut, light, overlay, power, null);
            }
        }
        if (is(s.legsEquipment)) {
            part(pose, out, m, m.body, "hose", 0, light, overlay, power, null);
            part(pose, out, m, m.rightLeg, "bein_rechts", 0, light, overlay, power, null);
            part(pose, out, m, m.leftLeg, "bein_links", 0, light, overlay, power, null);
        }
        if (is(s.feetEquipment)) {
            part(pose, out, m, m.rightLeg, "stiefel_rechts", 0, light, overlay, power, null);
            part(pose, out, m, m.leftLeg, "stiefel_links", 0, light, overlay, power, null);
        }
    }

    /** Arm der eigenen Rüstung in der Ich-Ansicht; Lage wie beim nackten Arm. */
    static void arm(PoseStack pose, SubmitNodeCollector out, boolean right, int light, boolean power) {
        SuitMesh mesh = SuitMesh.get(right ? "arm_rechts" : "arm_links");
        if (mesh == null) return;
        pose.pushPose();
        pose.translate((right ? -5 : 5) / 16f, 2 / 16f, 0);
        pose.rotate(Axis.ZP.rotation(right ? 0.1f : -0.1f));
        out.submitCustomGeometry(pose, RenderTypes.entityCutoutCull(TEXTURE), (m, buf) -> mesh.draw(m, buf, 1 << SuitMesh.PLAIN | 1 << SuitMesh.SHINY, light, OverlayTexture.NO_OVERLAY));
        if (power) out.submitCustomGeometry(pose, RenderTypes.eyes(GLOW), (m, buf) -> mesh.draw(m, buf, 1 << SuitMesh.SHINY, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY));
        pose.popPose();
    }

    private static boolean is(ItemStack s) {
        return s.getItem() instanceof SuitItem;
    }

    private void part(PoseStack pose, SubmitNodeCollector out, M model, ModelPart bone, String group, float angle, int light, int overlay, boolean power, @Nullable Identifier own) {
        SuitMesh mesh = SuitMesh.get(group);
        if (mesh == null) return;
        pose.pushPose();
        model.root().translateAndRotate(pose);
        bone.translateAndRotate(pose);
        if (group.equals("visier") || group.equals("front2")) {
            pose.translate(0, HINGE_Y, HINGE_Z);
            pose.rotateDegrees(Axis.XP, angle);
            pose.translate(0, -HINGE_Y, -HINGE_Z);
        }
        if (group.startsWith("schwinge") && angle != 0) {
            float x = group.endsWith("rechts") ? -WING_X : WING_X;
            pose.translate(x, WING_Y, 0);
            pose.rotateDegrees(Axis.ZP, -angle);
            pose.translate(-x, -WING_Y, 0);
        }
        out.submitCustomGeometry(pose, RenderTypes.entityCutoutCull(TEXTURE), (m, buf) ->
                mesh.draw(m, buf, 1 << SuitMesh.PLAIN | 1 << SuitMesh.SHINY | 1 << SuitMesh.SCREEN, light, overlay));
        if (group.equals("visier")) out.submitCustomGeometry(pose, RenderTypes.entityTranslucent(TEXTURE), (m, buf) -> mesh.draw(m, buf, 1 << SuitMesh.GLASS, light, overlay));
        Identifier face = group.equals("front2") ? own : null;
        if (power && face != null) out.submitCustomGeometry(pose, RenderTypes.eyes(face), (m, buf) -> mesh.drawScreen(m, buf, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY));
        if (power) out.submitCustomGeometry(pose, RenderTypes.eyes(GLOW), (m, buf) ->
                mesh.draw(m, buf, 1 << SuitMesh.SHINY | (face == null ? 1 << SuitMesh.SCREEN : 0) | 1 << SuitMesh.GLASS, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY));
        pose.popPose();
    }
}
