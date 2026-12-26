package de.marcel1853.crazypc.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.block.FacingEntityBlock;
import de.marcel1853.crazypc.box.BoxBlockEntity;
import de.marcel1853.crazypc.box.PanelBoxBlock;
import de.marcel1853.crazypc.box.StackBoxBlock;
import de.marcel1853.crazypc.client.music.BoxPulse;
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
    /** Modell unter boxen/bewegt → größter Hub in Pixeln (nie weiter als bis zur Front). */
    private static final Map<String, Float> PARTS = Map.ofEntries(Map.entry("lautsprecher", 0.9f), Map.entry("regalbox", 0.85f), Map.entry("studiomonitor", 0.9f),
            Map.entry("einbau", 0.8f), Map.entry("horn", 1.2f), Map.entry("verstaerker", 1.1f), Map.entry("soundbar_kern", 0.5f),
            Map.entry("standbox_einzeln", 0.95f), Map.entry("standbox_unten", 0.95f), Map.entry("standbox_mitte", 0.95f), Map.entry("standbox_oben", 0.95f),
            Map.entry("array_kern", 0.85f), Map.entry("buehnenbox_kern", 1.0f), Map.entry("buehnensub_kern", 1.5f), Map.entry("subwoofer", 1.3f));
    private static final Map<String, StandaloneModelKey<BlockStateModelPart>> KEYS = new HashMap<>();
    private static final int[] NO_TINT = new int[0];
    private static final int DISTANCE = 32;

    public static class State extends BlockEntityRenderState {
        String part = "";
        Direction facing = Direction.NORTH;
        float out;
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
        return BoxPulse.moving(be.getBlockPos()) && BlockEntityRenderer.super.shouldRender(be, camera);
    }

    @Override
    public int getViewDistance() {
        return DISTANCE;
    }

    @Override
    public void extractRenderState(T be, State s, float partialTicks, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(be, s, partialTicks, camera, breaking);
        BlockState state = be.getBlockState();
        s.part = part(be, state);
        s.facing = state.getValue(state.getBlock() instanceof PanelBoxBlock ? PanelBoxBlock.FACING : FacingEntityBlock.FACING);
        s.out = 0.02f + BoxPulse.level(be.getBlockPos()) * PARTS.get(s.part);
    }

    @Override
    public void submit(State s, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        BlockStateModelPart model = s.part.isEmpty() ? null : Minecraft.getInstance().getModelManager().getStandaloneModel(KEYS.get(s.part));
        if (model == null) return;
        pose.pushPose();
        pose.translate(0.5f, 0.5f, 0.5f);
        if (s.facing.getAxis().isVertical()) pose.rotateDegrees(Axis.XP, s.facing == Direction.UP ? 90 : -90);
        else pose.rotateDegrees(Axis.YP, 180 - s.facing.toYRot());
        pose.translate(-0.5f, -0.5f, -0.5f - s.out / 16);
        out.submitBlockModel(pose, Sheets.cutoutBlockItemSheet(), List.of(model), NO_TINT, s.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
    }
}
