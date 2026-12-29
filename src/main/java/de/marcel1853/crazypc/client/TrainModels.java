package de.marcel1853.crazypc.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.train.TrainLook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.standalone.SimpleUnbakedStandaloneModel;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Modelle der Loks, Waggons und der Kupplungsstange, nach Dateiname in block/train_v1. */
final class TrainModels {
    private static final Map<String, StandaloneModelKey<BlockStateModelPart>> KEYS = new HashMap<>();
    private static final int[] NO_TINT = new int[0];

    static {
        for (TrainLook l : TrainLook.values()) {
            for (String kind : List.of("auto", "locomotive")) for (boolean lit : new boolean[]{false, true}) add(name(kind, l, lit));
            add(name("wagon", l, false));
        }
        add("bar");
    }

    private TrainModels() {
    }

    private static void add(String name) {
        KEYS.put(name, new StandaloneModelKey<>(() -> "crazypc train " + name));
    }

    static String name(String kind, TrainLook look, boolean lit) {
        return kind + (look == TrainLook.BOX ? "" : "_" + look.getSerializedName()) + (lit ? "_on" : "");
    }

    static void register(ModelEvent.RegisterStandalone event) {
        KEYS.forEach((name, key) -> event.register(key, SimpleUnbakedStandaloneModel.simpleModelWrapper(Identifier.fromNamespaceAndPath(CrazyPC.MODID, "block/train_v1/" + name))));
    }

    /** Die Modelle schauen nach Norden. */
    static void draw(String name, PoseStack pose, SubmitNodeCollector out, int light, float yaw, float pitch) {
        BlockStateModelPart model = Minecraft.getInstance().getModelManager().getStandaloneModel(KEYS.get(name));
        if (model == null) return;
        pose.pushPose();
        pose.rotateDegrees(Axis.YP, 180 - yaw);
        pose.rotateDegrees(Axis.XP, -pitch);
        pose.translate(-0.5f, 0, -0.5f);
        out.submitBlockModel(pose, Sheets.cutoutBlockItemSheet(), List.of(model), NO_TINT, light, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
    }
}
