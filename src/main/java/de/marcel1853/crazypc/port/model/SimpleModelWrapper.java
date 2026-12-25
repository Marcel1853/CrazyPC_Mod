package de.marcel1853.crazypc.port.model;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** Fertige Flächen als Modellstück. */
public record SimpleModelWrapper(QuadCollection quads, ChunkRenderTypeSet types, Material.Baked particleMaterial) implements BlockStateModelPart {
    public SimpleModelWrapper(QuadCollection quads, boolean ambientOcclusion, Material.Baked particle) {
        this(quads, ChunkRenderTypeSet.of(RenderType.cutout()), particle);
    }

    @Override
    public List<BakedQuad> quads(@Nullable Direction side, RandomSource random, @Nullable RenderType type) {
        return type == null || types.contains(type) ? quads.get(side) : List.of();
    }

    @Override
    public ChunkRenderTypeSet types(RandomSource random) {
        return types;
    }
}
