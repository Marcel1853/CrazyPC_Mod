package de.marcel1853.crazypc.port.model;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** Das Aussehen eines fremden Blocks als Modellstück. */
public record FacadePart(BakedModel model, BlockState state, ModelData data) implements BlockStateModelPart {
    public FacadePart(BakedModel model, BlockState state, BlockAndTintGetter level, BlockPos pos) {
        this(model, state, model.getModelData(level, pos, state, ModelData.EMPTY));
    }

    @Override
    public List<BakedQuad> quads(@Nullable Direction side, RandomSource random, @Nullable RenderType type) {
        return type == null || types(random).contains(type) ? model.getQuads(state, side, random, data, type) : List.of();
    }

    @Override
    public ChunkRenderTypeSet types(RandomSource random) {
        return model.getRenderTypes(state, random, data);
    }

    @Override
    public Material.Baked particleMaterial() {
        return new Material.Baked(model.getParticleIcon(data));
    }
}
