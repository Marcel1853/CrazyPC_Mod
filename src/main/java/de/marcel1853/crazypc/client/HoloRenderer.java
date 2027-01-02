package de.marcel1853.crazypc.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.marcel1853.crazypc.holo.HoloKind;
import de.marcel1853.crazypc.holo.HoloProjectorBlock;
import de.marcel1853.crazypc.holo.HoloShape;
import de.marcel1853.crazypc.holo.HoloView;
import de.marcel1853.crazypc.holo.HologramBlockEntity;
import de.marcel1853.crazypc.station.StationBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Zeichnet, was Hologramm-Tisch und Hologramm-Beamer in die Luft werfen. */
public class HoloRenderer implements BlockEntityRenderer<HologramBlockEntity, HoloRenderer.State> {
    private static final int BEAM = 0x59D9FF;
    /** Steht da, solange noch kein Programm etwas gezeichnet hat. */
    private static final Scene IDLE = Scene.of(List.of(new HoloShape(HoloShape.BOX, 0, 8, 0, 6, 6, 6, 0x59D9FF, ""), new HoloShape(HoloShape.FRAME, 0, 8, 0, 9, 9, 9, 0xB266E5, "")));

    record Mini(float x, float y, float z, float size, BlockState state) {
    }

    /** Fertig zum Zeichnen: Flächen, Schriften und kleine Blöcke. */
    record Scene(HoloMesh mesh, List<HoloShape> texts, List<Mini> blocks) {
        static Scene of(List<HoloShape> shapes) {
            List<Mini> blocks = new ArrayList<>();
            for (HoloShape s : shapes) {
                Identifier id = s.kind() == HoloShape.BLOCK ? Identifier.tryParse(s.text()) : null;
                if (id != null) blocks.add(new Mini(s.x(), s.y(), s.z(), s.a(), BuiltInRegistries.BLOCK.getValue(id).defaultBlockState()));
            }
            return new Scene(new HoloMesh(shapes), shapes.stream().filter(s -> s.kind() == HoloShape.TEXT).toList(), blocks);
        }
    }

    public static class State extends BlockEntityRenderState {
        @Nullable Scene scene;
        AttachFace mount = AttachFace.FLOOR;
        /** Mitte des Hologramms vom Blockmittelpunkt aus; distance = Weg von der Montagefläche bis dorthin. */
        Vec3 middle = Vec3.ZERO;
        float size, distance, lens, front, angle, glow;
        /** Weit weg: Kanten sind nur noch ein, zwei Bildpunkte dick. */
        boolean far;
    }

    public HoloRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public boolean shouldRender(HologramBlockEntity be, Vec3 camera) {
        return be.view().on() && BlockEntityRenderer.super.shouldRender(be, camera);
    }

    /** Das Hologramm schwebt bis zu 12 Blöcke weit weg: auch zeichnen, wenn das Gerät selbst nicht im Bild ist. */
    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 96;
    }

    @Override
    public AABB getRenderBoundingBox(HologramBlockEntity be) {
        HoloView v = be.view();
        Vec3 m = Vec3.atCenterOf(be.getBlockPos()).add(middle(be));
        double r = v.size() * 0.75 + 0.5;   // gedreht ragen die Ecken weiter hinaus
        return new AABB(m.x - r, m.y - r, m.z - r, m.x + r, m.y + r, m.z + r).minmax(new AABB(be.getBlockPos()));
    }

    private static float distance(HologramBlockEntity be) {
        float size = be.view().size(), gap = be.kind().base + be.view().height() + (be.kind() == HoloKind.PROJECTOR ? 0.6f : 0.02f);
        // an der Wand mehr Platz, sonst stoßen beim Drehen die Ecken hinein
        return gap + size * (HoloProjectorBlock.mount(be.getBlockState()) == AttachFace.WALL ? 0.7f : 0.5f);
    }

    private static Vec3 middle(HologramBlockEntity be) {
        double d = distance(be) - 0.5;
        return switch (HoloProjectorBlock.mount(be.getBlockState())) {
            case FLOOR -> new Vec3(0, d, 0);
            case CEILING -> new Vec3(0, -d, 0);
            case WALL -> {
                var front = be.getBlockState().getValue(StationBlock.FACING);
                yield new Vec3(front.getStepX() * d, 0, front.getStepZ() * d);
            }
        };
    }

    @Override
    public void extractRenderState(HologramBlockEntity be, State s, float partialTicks, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(be, s, partialTicks, camera, breaking);
        HoloView v = be.view();
        if (!(be.drawn instanceof Scene)) be.drawn = v.shapes().isEmpty() ? IDLE : Scene.of(v.shapes());
        s.scene = v.on() ? (Scene) be.drawn : null;
        s.size = v.size();
        s.lens = be.kind() == HoloKind.PROJECTOR ? be.kind().base : 0;
        s.mount = HoloProjectorBlock.mount(be.getBlockState());
        s.middle = middle(be);
        s.distance = distance(be);
        s.far = camera.distanceToSqr(Vec3.atCenterOf(be.getBlockPos()).add(s.middle)) > 36 * s.size * s.size;
        s.front = be.getBlockState().getValue(StationBlock.FACING).toYRot();
        double time = be.getLevel() == null ? 0 : be.getLevel().getGameTime() + (double) partialTicks;
        s.angle = (float) (time * v.spin() / 20 % 360) - s.front;   // z = 8 liegt vorn
        s.glow = 0.94f + 0.06f * Mth.sin((float) (time % 1000) * 0.31f);
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        Scene scene = s.scene;
        if (scene == null) return;
        float unit = s.size / 16;
        pose.pushPose();
        pose.translate(0.5f, 0.5f, 0.5f);
        if (s.lens > 0) {
            pose.pushPose();
            if (s.mount == AttachFace.CEILING) pose.rotateDegrees(Axis.XP, 180);
            if (s.mount == AttachFace.WALL) {
                pose.rotateDegrees(Axis.YP, -s.front);
                pose.rotateDegrees(Axis.XP, 90);
            }
            pose.translate(0, -0.5f, 0);
            out.submitCustomGeometry(pose, HoloLight.BEAM, (m, buf) -> beam(m, buf, s.lens, s.distance - s.size * 0.25f, s.size * 0.42f));
            pose.popPose();
        }
        pose.translate(s.middle.x, s.middle.y - s.size / 2, s.middle.z);
        pose.pushPose();
        pose.rotateDegrees(Axis.YP, s.angle);
        pose.scale(unit, unit, unit);
        HoloMesh.Faces edges = s.far ? scene.mesh.farEdges : scene.mesh.edges;
        if (!edges.isEmpty()) out.submitCustomGeometry(pose, HoloLight.EDGES, (m, buf) -> edges.draw(m, buf, s.glow));
        if (!scene.mesh.fills.isEmpty()) out.submitCustomGeometry(pose, HoloLight.FILLS, (m, buf) -> scene.mesh.fills.draw(m, buf, s.glow));
        for (Mini b : scene.blocks) {
            pose.pushPose();
            pose.translate(b.x, b.y, b.z);
            pose.scale(b.size, b.size, b.size);
            pose.translate(-0.5f, -0.5f, -0.5f);
            HologramRenderer.mini(pose, out, b.state);
            pose.popPose();
        }
        pose.popPose();
        // Schrift dreht sich mit, schaut aber immer zum Betrachter
        Font font = Minecraft.getInstance().font;
        float cos = Mth.cos(s.angle * Mth.DEG_TO_RAD), sin = Mth.sin(s.angle * Mth.DEG_TO_RAD);
        for (HoloShape t : scene.texts) {
            var line = Component.literal(t.text()).getVisualOrderText();
            float k = t.a() * unit / 9;
            pose.pushPose();
            pose.translate((t.x() * cos + t.z() * sin) * unit, t.y() * unit, (t.z() * cos - t.x() * sin) * unit);
            pose.rotate(camera.orientation);
            pose.scale(k, -k, k);
            out.submitText(pose, -font.width(line) / 2f, -4, line, false, Font.DisplayMode.NORMAL, LightCoordsUtil.FULL_BRIGHT, 0xFF000000 | t.color(), 0, 0);
            pose.popPose();
        }
        pose.popPose();
    }

    /** Lichtkegel von der Linse bis ins Hologramm, oben unsichtbar. */
    private static void beam(PoseStack.Pose m, com.mojang.blaze3d.vertex.VertexConsumer buf, float y0, float y1, float half) {
        float r = 0.14f;
        int low = 0x58 << 24 | BEAM, high = BEAM;
        for (int i = 0; i < 4; i++) {
            float ax = i == 0 || i == 3 ? -1 : 1, az = i < 2 ? -1 : 1, bx = i < 2 ? 1 : -1, bz = i == 0 || i == 3 ? -1 : 1;
            for (boolean back : new boolean[]{false, true}) {   // von innen und außen zu sehen
                float px = back ? bx : ax, pz = back ? bz : az, qx = back ? ax : bx, qz = back ? az : bz;
                // Dreiecke, so verlangt es HoloLight
                buf.addVertex(m, px * r, y0, pz * r).setColor(low);
                buf.addVertex(m, qx * r, y0, qz * r).setColor(low);
                buf.addVertex(m, qx * half, y1, qz * half).setColor(high);
                buf.addVertex(m, px * r, y0, pz * r).setColor(low);
                buf.addVertex(m, qx * half, y1, qz * half).setColor(high);
                buf.addVertex(m, px * half, y1, pz * half).setColor(high);
            }
        }
    }
}
