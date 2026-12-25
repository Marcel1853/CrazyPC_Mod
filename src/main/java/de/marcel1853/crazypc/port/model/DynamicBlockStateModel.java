package de.marcel1853.crazypc.port.model;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.IDynamicBakedModel;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Blockmodell, das sich je nach Umgebung aus Stücken zusammensetzt. Die Stücke reisen als ModelData bis zu den Flächen. */
public interface DynamicBlockStateModel extends BlockStateModel, IDynamicBakedModel {
    ModelProperty<List<BlockStateModelPart>> PARTS = new ModelProperty<>();

    void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, List<BlockStateModelPart> parts);

    Material.Baked particleMaterial();

    default int materialFlags() {
        return 0;
    }

    @Override
    default ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData data) {
        List<BlockStateModelPart> parts = new ArrayList<>();
        collectParts(level, pos, state, RandomSource.create(state.getSeed(pos)), parts);
        return data.derive().with(PARTS, parts).build();
    }

    private static List<BlockStateModelPart> parts(ModelData data) {
        List<BlockStateModelPart> p = data.get(PARTS);
        return p == null ? List.of() : p;
    }

    @Override
    default List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random, ModelData data, @Nullable RenderType type) {
        List<BakedQuad> out = new ArrayList<>();
        for (BlockStateModelPart p : parts(data)) out.addAll(p.quads(side, random, type));
        return out;
    }

    @Override
    default ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource random, ModelData data) {
        List<ChunkRenderTypeSet> all = new ArrayList<>();
        for (BlockStateModelPart p : parts(data)) all.add(p.types(random));
        return all.isEmpty() ? ChunkRenderTypeSet.none() : ChunkRenderTypeSet.union(all);
    }

    @Override
    default TextureAtlasSprite getParticleIcon() {
        return particleMaterial().sprite();
    }

    @Override
    default boolean useAmbientOcclusion() {
        return true;
    }

    @Override
    default boolean isGui3d() {
        return true;
    }

    @Override
    default boolean usesBlockLight() {
        return true;
    }

    @Override
    default boolean isCustomRenderer() {
        return false;
    }

    @Override
    default ItemOverrides getOverrides() {
        return ItemOverrides.EMPTY;
    }
}
