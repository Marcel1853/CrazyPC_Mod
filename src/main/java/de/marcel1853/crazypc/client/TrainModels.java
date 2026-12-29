package de.marcel1853.crazypc.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.core.init.ModTrains;
import de.marcel1853.crazypc.train.TrainLook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.ModelEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Modelle der Loks, Waggons und der Kupplungsstange, nach Dateiname in block/train_v1. */
final class TrainModels {
    private static final Map<String, ModelResourceLocation> KEYS = new HashMap<>();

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
        KEYS.put(name, ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(CrazyPC.MODID, "block/train_v1/" + name)));
    }

    static String name(String kind, TrainLook look, boolean lit) {
        return kind + (look == TrainLook.BOX ? "" : "_" + look.getSerializedName()) + (lit ? "_on" : "");
    }

    static void register(ModelEvent.RegisterAdditional event) {
        KEYS.values().forEach(event::register);
    }

    /** Das Item sieht aus wie gewählt, siehe „overrides“ in models/item. */
    static void registerItems() {
        for (var item : List.of(ModTrains.LOCOMOTIVE, ModTrains.AUTO_LOCOMOTIVE, ModTrains.WAGON))
            ItemProperties.register(item.get(), ResourceLocation.fromNamespaceAndPath(CrazyPC.MODID, "look"), (stack, level, holder, seed) -> TrainLook.of(stack).ordinal());
    }

    /** Die Modelle schauen nach Norden. */
    static void draw(String name, PoseStack pose, MultiBufferSource buffers, int light, float yaw, float pitch) {
        BakedModel model = Minecraft.getInstance().getModelManager().getModel(KEYS.get(name));
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180 - yaw));
        pose.mulPose(Axis.XP.rotationDegrees(-pitch));
        pose.translate(-0.5f, 0, -0.5f);
        Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(Sheets.cutoutBlockSheet()), null, model, 1, 1, 1, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
