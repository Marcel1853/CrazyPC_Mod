package de.marcel1853.crazypc.client;

import com.mojang.blaze3d.vertex.PoseStack;
import de.marcel1853.crazypc.train.Wagon;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Zeichnet einen Waggon; die Kupplungsstangen gehören zur Lok. */
public class WagonRenderer extends EntityRenderer<Wagon> {
    public WagonRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.7f;
    }

    @Override
    public ResourceLocation getTextureLocation(Wagon w) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    @Override
    public void render(Wagon w, float entityYaw, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(w, entityYaw, partialTicks, pose, buffers, light);
        TrainModels.draw(TrainModels.name("wagon", w.look(), false), pose, buffers, light, Mth.rotLerp(partialTicks, w.yRotO, w.getYRot()), Mth.lerp(partialTicks, w.xRotO, w.getXRot()));
    }
}
