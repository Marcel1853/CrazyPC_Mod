package de.marcel1853.crazypc.port.model;

import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.resources.model.BakedModel;

import java.util.function.Function;
import java.util.function.Supplier;

/** Hüllt den Modellbäcker von 1.21.1 ein. */
public record ModelBaker(net.minecraft.client.resources.model.ModelBaker real, Function<net.minecraft.client.resources.model.Material, TextureAtlasSprite> sprites) {
    public ModelBaker materials() {
        return this;
    }

    public Material.Baked get(Material m, Supplier<String> name) {
        return new Material.Baked(sprites.apply(new net.minecraft.client.resources.model.Material(TextureAtlas.LOCATION_BLOCKS, m.sprite())));
    }

    BakedModel bake(ResourceLocation id, ModelState state) {
        return real.bake(id, state, sprites);
    }
}
