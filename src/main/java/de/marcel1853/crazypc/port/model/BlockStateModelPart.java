package de.marcel1853.crazypc.port.model;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** Ein Stück eines zusammengesetzten Blockmodells. */
public interface BlockStateModelPart {
    List<BakedQuad> quads(@Nullable Direction side, RandomSource random, @Nullable RenderType type);

    ChunkRenderTypeSet types(RandomSource random);

    Material.Baked particleMaterial();

    default int materialFlags() {
        return 0;
    }
}
