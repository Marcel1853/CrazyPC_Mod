package de.marcel1853.crazypc.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.block.FacingEntityBlock;
import de.marcel1853.crazypc.box.BoxBlockEntity;
import de.marcel1853.crazypc.box.PanelBoxBlock;
import de.marcel1853.crazypc.box.StackBoxBlock;
import de.marcel1853.crazypc.client.music.BoxPulse;
import de.marcel1853.crazypc.config.SoundSettings;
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
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.standalone.SimpleUnbakedStandaloneModel;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Membranen, die sich zur Musik bewegen. Gezeichnet wird nur, solange die Box spielt und jemand nah genug steht; sonst
 * ist die Box ein ganz normales Blockmodell und kostet nichts.
 */
public class BoxRenderer<T extends BoxBlockEntity> implements BlockEntityRenderer<T, BoxRenderer.State> {
    /** Bewegliches Teil: größter Hub in Pixeln (nie weiter als bis zur Front) und wie stark es Bass, Mitten und Höhen folgt. */
    private record Cone(float travel, float... mix) {
    }

    /** Modell unter boxen/bewegt. Tieftöner folgen dem Bass, kleine Membranen eher den Stimmen, Hochtöner (_hoch) zittern nur. */
    private static final Map<String, Cone> PARTS = Map.ofEntries(Map.entry("lautsprecher", new Cone(0.9f, 0.7f, 0.35f, 0)),
            Map.entry("regalbox", new Cone(0.85f, 0.5f, 0.55f, 0)), Map.entry("studiomonitor", new Cone(0.9f, 0.55f, 0.5f, 0)),
            Map.entry("einbau", new Cone(0.8f, 0.4f, 0.65f, 0)), Map.entry("horn", new Cone(1.2f, 0, 0.8f, 0.2f)),
            Map.entry("verstaerker", new Cone(1.1f, 0.25f, 0.8f, 0)), Map.entry("soundbar_kern", new Cone(0.5f, 0.2f, 0.7f, 0.2f)),
            Map.entry("standbox_einzeln", new Cone(0.95f, 0.65f, 0.4f, 0)), Map.entry("standbox_unten", new Cone(0.95f, 1, 0, 0)),
            Map.entry("standbox_mitte", new Cone(0.95f, 1, 0, 0)), Map.entry("standbox_oben", new Cone(0.8f, 0.1f, 0.9f, 0)),
            Map.entry("array_kern", new Cone(0.85f, 0.3f, 0.75f, 0)), Map.entry("buehnenbox_kern", new Cone(1, 0.55f, 0.5f, 0)),
            Map.entry("buehnensub_kern", new Cone(1.5f, 1, 0, 0)), Map.entry("subwoofer", new Cone(1.3f, 1, 0, 0)),
            Map.entry("lautsprecher_hoch", new Cone(0.4f, 0, 0, 1)), Map.entry("regalbox_hoch", new Cone(0.35f, 0, 0, 1)),
            Map.entry("studiomonitor_hoch", new Cone(0.35f, 0, 0, 1)), Map.entry("standbox_einzeln_hoch", new Cone(0.4f, 0, 0, 1)),
            Map.entry("standbox_oben_hoch", new Cone(0.4f, 0, 0, 1)), Map.entry("buehnenbox_kern_hoch", new Cone(0.4f, 0, 0, 1)));
    private static final Map<String, StandaloneModelKey<BlockStateModelPart>> KEYS = new HashMap<>();
    private static final int[] NO_TINT = new int[0];
    /** Das Zittern der Hochtöner ist von weiter weg nicht zu sehen. */
    private static final int TWEETER = 24;

    public static class State extends BlockEntityRenderState {
        String part = "";
        Direction facing = Direction.NORTH;
        float out, high;   // high < 0: Hochtöner nicht zeichnen
    }

    public BoxRenderer(BlockEntityRendererProvider.Context context) {
    }

    public static void registerModels(ModelEvent.RegisterStandalone event) {
        PARTS.keySet().forEach(name -> event.register(KEYS.computeIfAbsent(name, n -> new StandaloneModelKey<>(() -> "crazypc box " + n)),
                SimpleUnbakedStandaloneModel.simpleModelWrapper(Identifier.fromNamespaceAndPath(CrazyPC.MODID, "block/boxen/bewegt/" + name))));
    }

    private static String part(BoxBlockEntity be, BlockState s) {
        return switch (be.kind()) {
            case SPEAKER -> "lautsprecher";
            case SHELF -> "regalbox";
            case STUDIO -> "studiomonitor";
            case PANEL -> "einbau";
            case HORN -> "horn";
            case AMP -> "verstaerker";
            case SOUNDBAR -> "soundbar_kern";
            case TOWER -> s.getValue(StackBoxBlock.UP) ? s.getValue(StackBoxBlock.DOWN) ? "standbox_mitte" : "standbox_unten" : s.getValue(StackBoxBlock.DOWN) ? "standbox_oben" : "standbox_einzeln";
            case ARRAY -> "array_kern";
            case STAGE -> "buehnenbox_kern";
            case SUBWOOFER -> "subwoofer";
            case STAGE_SUB -> "buehnensub_kern";
        };
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public boolean shouldRender(T be, Vec3 camera) {
        return SoundSettings.distance() > 0 && BoxPulse.moving(be.getBlockPos()) && BlockEntityRenderer.super.shouldRender(be, camera);
    }

    @Override
    public int getViewDistance() {
        return SoundSettings.distance();
    }

    @Override
    public void extractRenderState(T be, State s, float partialTicks, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(be, s, partialTicks, camera, breaking);
        BlockState state = be.getBlockState();
        s.part = part(be, state);
        s.facing = state.getValue(state.getBlock() instanceof PanelBoxBlock ? PanelBoxBlock.FACING : FacingEntityBlock.FACING);
        s.out = out(be, PARTS.get(s.part));
        Cone small = PARTS.get(s.part + "_hoch");
        s.high = small != null && Vec3.atCenterOf(be.getBlockPos()).closerThan(camera, TWEETER) ? out(be, small) : -1;
    }

    private static float out(BoxBlockEntity be, Cone c) {
        return 0.02f + BoxPulse.level(be.getBlockPos(), c.mix()) * c.travel();
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        if (s.part.isEmpty()) return;
        draw(s.part, s.out, s, pose, out);
        if (s.high >= 0) draw(s.part + "_hoch", s.high, s, pose, out);
    }

    private static void draw(String part, float travel, State s, PoseStack pose, SubmitNodeCollector out) {
        BlockStateModelPart model = Minecraft.getInstance().getModelManager().getStandaloneModel(KEYS.get(part));
        if (model == null) return;
        pose.pushPose();
        pose.translate(0.5f, 0.5f, 0.5f);
        if (s.facing.getAxis().isVertical()) pose.rotateDegrees(Axis.XP, s.facing == Direction.UP ? 90 : -90);
        else pose.rotateDegrees(Axis.YP, 180 - s.facing.toYRot());
        pose.translate(-0.5f, -0.5f, -0.5f - travel / 16);
        out.submitBlockModel(pose, Sheets.cutoutBlockItemSheet(), List.of(model), NO_TINT, s.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
    }
}
