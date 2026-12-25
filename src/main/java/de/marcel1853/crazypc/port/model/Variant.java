package de.marcel1853.crazypc.port.model;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.BlockModelRotation;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.client.model.data.ModelData;

/** Ein JSON-Modell, um die Hochachse gedreht. */
public record Variant(ResourceLocation id, Quadrant y) {
    public Variant(ResourceLocation id) {
        this(id, Quadrant.R0);
    }

    public Variant withYRot(Quadrant q) {
        return new Variant(id, q);
    }

    public BlockStateModelPart bake(ModelBaker baker) {
        BakedModel m = baker.bake(id, BlockModelRotation.by(0, y.ordinal() * 90));
        RandomSource r = RandomSource.create(42);
        QuadCollection.Builder out = new QuadCollection.Builder();
        for (Direction d : Direction.values()) for (BakedQuad q : m.getQuads(null, d, r, ModelData.EMPTY, null)) out.addCulledFace(d, shaded(m, q));
        for (BakedQuad q : m.getQuads(null, null, r, ModelData.EMPTY, null)) out.addUnculledFace(shaded(m, q));
        // Die Zeichenart steht in jedem Modell (tools/port/daten.py), der Block dient nur als Platzhalter
        return new SimpleModelWrapper(out.build(), m.getRenderTypes(Blocks.STONE.defaultBlockState(), r, ModelData.EMPTY), new Material.Baked(m.getParticleIcon(ModelData.EMPTY)));
    }

    /** „ambientocclusion“ gilt in 1.21.1 je Modell, hier muss es an die einzelnen Flächen. */
    private static BakedQuad shaded(BakedModel m, BakedQuad q) {
        return m.useAmbientOcclusion() ? q : new BakedQuad(q.getVertices(), q.getTintIndex(), q.getDirection(), q.getSprite(), q.isShade(), false);
    }

    public record SimpleModelState(Quadrant x, Quadrant y, Quadrant z, boolean uvlock) {
        public ModelState asModelState() {
            return BlockModelRotation.by(x.ordinal() * 90, y.ordinal() * 90);
        }
    }
}
