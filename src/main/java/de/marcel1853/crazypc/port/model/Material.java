package de.marcel1853.crazypc.port.model;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;

/** Textur aus dem Block-Atlas. */
public record Material(ResourceLocation sprite) {
    public record Baked(TextureAtlasSprite sprite) {
    }
}
