package de.marcel1853.crazypc.client;

import com.mojang.datafixers.util.Pair;
import de.marcel1853.crazypc.CrazyPC;
import net.minecraft.client.model.ListModel;
import net.minecraft.client.renderer.entity.BoatRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.vehicle.Boat;

/** Boot von Minecraft mit der Textur des Gummibaums. */
final class RubberBoatRenderer extends BoatRenderer {
    private final ResourceLocation texture;

    RubberBoatRenderer(EntityRendererProvider.Context context, boolean chest) {
        super(context, chest);
        texture = ResourceLocation.fromNamespaceAndPath(CrazyPC.MODID, "textures/entity/" + (chest ? "chest_boat" : "boat") + "/rubber.png");
    }

    @Override
    public Pair<ResourceLocation, ListModel<Boat>> getModelWithLocation(Boat boat) {
        return Pair.of(texture, super.getModelWithLocation(boat).getSecond());
    }

    @Override
    public ResourceLocation getTextureLocation(Boat boat) {
        return texture;
    }
}
