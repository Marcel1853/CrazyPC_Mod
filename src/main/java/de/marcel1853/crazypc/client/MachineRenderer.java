package de.marcel1853.crazypc.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.machine.MachineBlock;
import de.marcel1853.crazypc.machine.MachineBlockEntity;
import de.marcel1853.crazypc.machine.MachineKind;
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
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.standalone.SimpleUnbakedStandaloneModel;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Bewegte Teile der Maschinen: Walzen, Stempel, Greifarm und Spindel samt Werkstück. Gezeichnet wird nur, solange die
 * Maschine läuft – sonst stecken die Teile im normalen Blockmodell. Bei 0 und 1 stehen alle Teile in Ruhestellung.
 */
public class MachineRenderer implements BlockEntityRenderer<MachineBlockEntity, MachineRenderer.State> {
    private static final Map<MachineKind, List<String>> PARTS = Map.of(
            MachineKind.CRUSHER, List.of("roller_front", "roller_back"), MachineKind.PRESS, List.of("stamp"),
            MachineKind.ASSEMBLER, List.of("carriage", "needle"), MachineKind.EXTRACTOR, List.of("log", "plate", "screw", "resin"));
    private static final Map<String, StandaloneModelKey<BlockStateModelPart>> KEYS = new HashMap<>();
    private static final int[] NO_TINT = new int[0];

    public static class State extends BlockEntityRenderState {
        boolean on;
        MachineKind kind = MachineKind.CRUSHER;
        float angle, progress, ticks;
        int time = 1;
        final ItemStackRenderState input = new ItemStackRenderState(), result = new ItemStackRenderState();
    }

    private final ItemModelResolver items;

    public MachineRenderer(BlockEntityRendererProvider.Context context) {
        items = context.itemModelResolver();
    }

    public static void registerModels(ModelEvent.RegisterStandalone event) {
        PARTS.forEach((kind, parts) -> parts.forEach(part -> {
            String name = kind.getSerializedName() + "_" + part;
            StandaloneModelKey<BlockStateModelPart> key = KEYS.computeIfAbsent(name, n -> new StandaloneModelKey<>(() -> "crazypc " + n));
            event.register(key, SimpleUnbakedStandaloneModel.simpleModelWrapper(Identifier.fromNamespaceAndPath(CrazyPC.MODID, "block/machines_v1/" + name)));
        }));
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public boolean shouldRender(MachineBlockEntity be, Vec3 camera) {
        return be.getBlockState().getValue(MachineBlock.ON) && BlockEntityRenderer.super.shouldRender(be, camera);
    }

    @Override
    public void extractRenderState(MachineBlockEntity be, State s, float partialTicks, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(be, s, partialTicks, camera, breaking);
        s.on = be.getBlockState().getValue(MachineBlock.ON);
        s.kind = be.kind();
        s.angle = 180 - be.getBlockState().getValue(MachineBlock.FACING).toYRot();
        s.progress = be.motion(partialTicks);
        s.time = be.motionTime();
        s.ticks = s.progress * s.time;
        item(be, s.input, be.showInput);
        item(be, s.result, be.showResult);
    }

    private void item(MachineBlockEntity be, ItemStackRenderState out, ItemStack stack) {
        items.updateForTopItem(out, stack, ItemDisplayContext.FIXED, be.getLevel(), null, 0);
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        if (!s.on) return;
        pose.pushPose();
        pose.translate(0.5f, 0, 0.5f);
        pose.rotateDegrees(Axis.YP, s.angle);
        pose.translate(-0.5f, 0, -0.5f);
        pose.scale(1 / 16f, 1 / 16f, 1 / 16f);                 // ab hier in Modellpixeln
        switch (s.kind) {
            case CRUSHER -> crusher(s, pose, out);
            case PRESS -> press(s, pose, out);
            case ASSEMBLER -> assembler(s, pose, out);
            case EXTRACTOR -> extractor(s, pose, out);
        }
        pose.popPose();
    }

    /** Gegenläufige Walzen (ganze Umdrehungen je Durchgang), das Erz sinkt zitternd hinein. */
    private static void crusher(State s, PoseStack pose, SubmitNodeCollector out) {
        float turn = s.progress * 360 * Math.max(1, Math.round(s.time / 30f));
        roller(s, pose, out, "roller_front", 5.5f, turn);
        roller(s, pose, out, "roller_back", 10, -turn);
        float shake = Mth.sin(s.ticks * 2.3f) * 0.25f;
        flat(s, s.input, pose, out, 8 + shake, 14.5f - 4.5f * s.progress, 7.75f - shake, 6 * (1 - s.progress * 0.5f), 0, s.ticks * 3);
    }

    private static void roller(State s, PoseStack pose, SubmitNodeCollector out, String part, float z, float turn) {
        pose.pushPose();
        pose.translate(0, 9.5f, z);
        pose.rotateDegrees(Axis.XP, turn);
        pose.translate(0, -9.5f, -z);
        part(s, pose, out, part);
        pose.popPose();
    }

    /** Stempel fährt langsam an, schlägt zu, hält kurz und fährt hoch; darunter wird aus dem Werkstück das Ergebnis. */
    private static void press(State s, PoseStack pose, SubmitNodeCollector out) {
        float p = s.progress, low = 1.85f;
        float down = p < 0.25f ? 0 : p < 0.5f ? cube((p - 0.25f) * 4) : p < 0.62f ? 1 : p < 0.9f ? 1 - smooth((p - 0.62f) / 0.28f) : 0;
        moved(s, pose, out, "stamp", 0, -low * down, 0);
        flat(s, p < 0.5f ? s.input : s.result, pose, out, 8, 8.4f, 8, 7, 90, 0);
    }

    /** Greifarm pendelt zwischen drei Stellen und setzt jedes Mal auf; das Ergebnis wächst auf der Platine. */
    private static void assembler(State s, PoseStack pose, SubmitNodeCollector out) {
        int steps = Math.max(1, Math.round(s.time / 60f)) * 3;
        float[] stops = {0, -4.5f, -2};
        float at = s.progress * steps;
        int i = Math.min(steps - 1, (int) at);
        float f = at - i, from = stops[i % 3], to = stops[(i + 1) % 3];
        float x = Mth.lerp(smooth(Math.min(1, f / 0.55f)), from, to);
        float dip = f < 0.6f ? 0 : Mth.sin((f - 0.6f) / 0.4f * Mth.PI) * 1.2f;
        moved(s, pose, out, "carriage", x, 0, 0);
        moved(s, pose, out, "needle", x, -dip, 0);
        flat(s, s.result, pose, out, 8, 8.65f, 6.5f, 1 + 4 * s.progress, 90, 0);
    }

    /** Die Spindel dreht die Platte nach unten und quetscht den Stamm zusammen, dabei füllt sich die Wanne mit Harz. */
    private static void extractor(State s, PoseStack pose, SubmitNodeCollector out) {
        float p = s.progress, travel = 3.4f;
        float down = p < 0.8f ? smooth(p / 0.8f) : 1 - smooth((p - 0.8f) / 0.2f);
        moved(s, pose, out, "plate", 0, -travel * down, 0);
        pose.pushPose();
        pose.translate(8, -travel * down, 8);
        pose.rotateDegrees(Axis.YP, -down * 720);
        pose.translate(-8, 0, -8);
        part(s, pose, out, "screw");
        pose.popPose();
        pose.pushPose();
        pose.translate(0, 7.5f, 0);
        pose.scale(1, (5 - travel * down) / 5, 1);
        pose.translate(0, -7.5f, 0);
        part(s, pose, out, "log");
        pose.popPose();
        moved(s, pose, out, "resin", 0, -0.75f * (p < 0.8f ? 1 - p / 0.8f : 0), 0);
    }

    private static float smooth(float t) {
        return t * t * (3 - 2 * t);
    }

    private static float cube(float t) {
        return t * t * t;
    }

    private static void moved(State s, PoseStack pose, SubmitNodeCollector out, String part, float x, float y, float z) {
        pose.pushPose();
        pose.translate(x, y, z);
        part(s, pose, out, part);
        pose.popPose();
    }

    private static void part(State s, PoseStack pose, SubmitNodeCollector out, String part) {
        BlockStateModelPart model = Minecraft.getInstance().getModelManager().getStandaloneModel(KEYS.get(s.kind.getSerializedName() + "_" + part));
        if (model == null) return;
        pose.pushPose();
        pose.scale(16, 16, 16);
        out.submitBlockModel(pose, Sheets.cutoutBlockItemSheet(), List.of(model), NO_TINT, s.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
    }

    /** Gegenstand an einer Stelle (Mitte), size in Pixeln; tilt 90 = liegend. */
    private static void flat(State s, ItemStackRenderState item, PoseStack pose, SubmitNodeCollector out, float x, float y, float z, float size, float tilt, float turn) {
        if (item.isEmpty()) return;
        pose.pushPose();
        pose.translate(x, y, z);
        pose.rotateDegrees(Axis.YP, turn);
        pose.rotateDegrees(Axis.XP, tilt);
        pose.scale(size, size, size);
        item.submit(pose, out, s.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
    }
}
