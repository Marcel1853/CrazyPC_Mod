package de.marcel1853.crazypc.port.model;

import com.google.gson.JsonParseException;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.model.geometry.IGeometryBakingContext;
import net.neoforged.neoforge.client.model.geometry.IGeometryLoader;
import net.neoforged.neoforge.client.model.geometry.IUnbakedGeometry;

import java.util.function.Function;

/** Eigenes Modell aus einer JSON-Datei. In 1.21.1 steht es als {"loader": "crazypc:…"} in einer Modelldatei (tools/port/daten.py). */
public interface CustomUnbakedBlockStateModel {
    interface Resolver {
        void markDependency(ResourceLocation id);
    }

    BlockStateModel bake(ModelBaker baker);

    void resolveDependencies(Resolver resolver);

    MapCodec<? extends CustomUnbakedBlockStateModel> codec();

    static IGeometryLoader<Geometry> loader(MapCodec<? extends CustomUnbakedBlockStateModel> codec) {
        return (json, context) -> new Geometry(codec.codec().parse(JsonOps.INSTANCE, json).getOrThrow(JsonParseException::new));
    }

    record Geometry(CustomUnbakedBlockStateModel model) implements IUnbakedGeometry<Geometry> {
        @Override
        public BakedModel bake(IGeometryBakingContext context, net.minecraft.client.resources.model.ModelBaker baker, Function<Material, TextureAtlasSprite> sprites,
                               ModelState state, ItemOverrides overrides) {
            return model.bake(new ModelBaker(baker, sprites));
        }

        @Override
        public void resolveParents(Function<ResourceLocation, UnbakedModel> models, IGeometryBakingContext context) {
            model.resolveDependencies(id -> models.apply(id).resolveParents(models));
        }
    }
}
