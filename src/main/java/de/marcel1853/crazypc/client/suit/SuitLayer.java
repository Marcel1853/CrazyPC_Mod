package de.marcel1853.crazypc.client.suit;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.suit.Suit;
import de.marcel1853.crazypc.suit.SuitItem;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/** Zeichnet die Technik-Rüstung an Spieler und Rüstungsständer. */
public class SuitLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    static final ResourceLocation TEXTURE = id("textures/entity/suit/suit.png"), GLOW = id("textures/entity/suit/suit_glow.png");
    /** Drehpunkt der Klappe ab dem Hals. */
    private static final float HINGE_Y = -4.5f / 16, HINGE_Z = 0.5f / 16;
    /** Schultergelenk der Flügel und Ticks bis zum Ausklappen. */
    private static final float WING_X = 3.6f / 16, WING_Y = 1f / 16, UNFOLD = 7;

    public SuitLayer(RenderLayerParent<T, M> parent) {
        super(parent);
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(CrazyPC.MODID, path);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource out, int light, T e, float limbSwing, float limbAmount, float partial, float age, float yaw, float pitch) {
        if (e.isBaby() || Suit.worn(e) == 0) return;
        M m = getParentModel();
        boolean power = Suit.powered(e);
        int overlay = LivingEntityRenderer.getOverlayCoords(e, 0);
        if (e.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof SuitItem i) {
            float open = VisorMotion.open(e, partial);
            // Am Rüstungsständer gilt das aufgemalte Gesicht
            ResourceLocation face = i.screen && e instanceof Player ? SuitFaces.texture(e.getId(), age) : null;
            part(pose, out, m.head, i.screen ? "helm2" : "helm", 0, light, overlay, power, null);
            part(pose, out, m.head, i.screen ? "front2" : "visier", -(i.screen ? 88 : 62) * open, light, overlay, power, face);
        }
        if (Suit.wears(e, EquipmentSlot.CHEST)) {
            part(pose, out, m.body, "brustplatte", 0, light, overlay, power, null);
            part(pose, out, m.rightArm, "arm_rechts", 0, light, overlay, power, null);
            part(pose, out, m.leftArm, "arm_links", 0, light, overlay, power, null);
            if (e.isFallFlying()) {   // beim Gleiten klappen die Flügel aus dem Rücken
                float shut = 1 - Math.min(1, (e.getFallFlyingTicks() + partial) / UNFOLD);
                part(pose, out, m.body, "schwinge_rechts", 80 * shut * shut, light, overlay, power, null);
                part(pose, out, m.body, "schwinge_links", -80 * shut * shut, light, overlay, power, null);
            }
        }
        if (Suit.wears(e, EquipmentSlot.LEGS)) {
            part(pose, out, m.body, "hose", 0, light, overlay, power, null);
            part(pose, out, m.rightLeg, "bein_rechts", 0, light, overlay, power, null);
            part(pose, out, m.leftLeg, "bein_links", 0, light, overlay, power, null);
        }
        if (Suit.wears(e, EquipmentSlot.FEET)) {
            part(pose, out, m.rightLeg, "stiefel_rechts", 0, light, overlay, power, null);
            part(pose, out, m.leftLeg, "stiefel_links", 0, light, overlay, power, null);
        }
    }

    /** Arm der eigenen Rüstung in der Ich-Ansicht; Lage wie beim nackten Arm. */
    static void arm(PoseStack pose, MultiBufferSource out, boolean right, int light, boolean power) {
        SuitMesh mesh = SuitMesh.get(right ? "arm_rechts" : "arm_links");
        if (mesh == null) return;
        pose.pushPose();
        pose.translate((right ? -5 : 5) / 16f, 2 / 16f, 0);
        pose.mulPose(Axis.ZP.rotation(right ? 0.1f : -0.1f));
        mesh.draw(pose.last(), out.getBuffer(RenderType.entityCutout(TEXTURE)), 1 << SuitMesh.PLAIN | 1 << SuitMesh.SHINY, light, OverlayTexture.NO_OVERLAY);
        if (power) mesh.draw(pose.last(), out.getBuffer(RenderType.eyes(GLOW)), 1 << SuitMesh.SHINY, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    private static void part(PoseStack pose, MultiBufferSource out, ModelPart bone, String group, float angle, int light, int overlay, boolean power, @Nullable ResourceLocation own) {
        SuitMesh mesh = SuitMesh.get(group);
        if (mesh == null) return;
        pose.pushPose();
        bone.translateAndRotate(pose);
        if (group.equals("visier") || group.equals("front2")) {
            pose.translate(0, HINGE_Y, HINGE_Z);
            pose.mulPose(Axis.XP.rotationDegrees(angle));
            pose.translate(0, -HINGE_Y, -HINGE_Z);
        }
        if (group.startsWith("schwinge") && angle != 0) {
            float x = group.endsWith("rechts") ? -WING_X : WING_X;
            pose.translate(x, WING_Y, 0);
            pose.mulPose(Axis.ZP.rotationDegrees(-angle));
            pose.translate(-x, -WING_Y, 0);
        }
        PoseStack.Pose at = pose.last();
        mesh.draw(at, out.getBuffer(RenderType.entityCutout(TEXTURE)), 1 << SuitMesh.PLAIN | 1 << SuitMesh.SHINY | 1 << SuitMesh.SCREEN, light, overlay);
        if (group.equals("visier")) mesh.draw(at, out.getBuffer(RenderType.entityTranslucent(TEXTURE)), 1 << SuitMesh.GLASS, light, overlay);
        if (power) {
            if (own != null) mesh.drawScreen(at, out.getBuffer(RenderType.eyes(own)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            mesh.draw(at, out.getBuffer(RenderType.eyes(GLOW)), 1 << SuitMesh.SHINY | (own == null ? 1 << SuitMesh.SCREEN : 0) | 1 << SuitMesh.GLASS, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        }
        pose.popPose();
    }
}
