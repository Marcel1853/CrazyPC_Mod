package de.marcel1853.crazypc.client;

import de.marcel1853.crazypc.block.StorageBlockEntity;
import de.marcel1853.crazypc.core.init.ModFluids;
import de.marcel1853.crazypc.port.model.BlockStateModelPart;
import de.marcel1853.crazypc.port.model.Cuboids;
import de.marcel1853.crazypc.port.model.Material;
import de.marcel1853.crazypc.port.model.QuadCollection;
import de.marcel1853.crazypc.port.model.SimpleModelWrapper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockColor;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import org.joml.Vector3f;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Flüssigkeit im Tank: nimmt Textur und Farbe von Minecraft bzw. der Mod, aus der sie stammt – Wasser also in der Farbe
 * des Bioms. Kühlflüssigkeit ist Wasser in Türkis. look siehe {@link StorageBlockEntity#LOOK}.
 */
final class TankLiquid {
    private static final int COOLANT = 0xFF2FD3C0;

    private final Map<Integer, BlockStateModelPart> cache = new ConcurrentHashMap<>();

    /** Kühlflüssigkeit in Anzeigen und Tanks anderer Mods: Wasser in Türkis. */
    static void registerFluids(RegisterClientExtensionsEvent e) {
        e.registerFluidType(new IClientFluidTypeExtensions() {
            @Override
            public ResourceLocation getStillTexture() {
                return ResourceLocation.withDefaultNamespace("block/water_still");
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return ResourceLocation.withDefaultNamespace("block/water_flow");
            }

            @Override
            public int getTintColor() {
                return COOLANT;
            }
        }, ModFluids.COOLANT.get().getFluidType());
    }

    private static Fluid fluid(int look) {
        return look >> 8 == 0 ? Fluids.WATER : BuiltInRegistries.FLUID.byId(look >> 8);
    }

    BlockStateModelPart part(int look) {
        return cache.computeIfAbsent(look & ~32, this::build);   // Kühlflüssigkeit unterscheidet nur die Farbe
    }

    private BlockStateModelPart build(int look) {
        Fluid f = fluid(look);
        TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(IClientFluidTypeExtensions.of(f).getStillTexture());
        float h = Math.min(look & 31, 15.99f);
        Vector3f from = new Vector3f(0, 0, 0), to = new Vector3f(16, h, 16);
        QuadCollection.Builder out = new QuadCollection.Builder();
        for (Direction d : Direction.Plane.HORIZONTAL) {   // zum Nachbartank hin entfällt die Wand (StorageBlock.skipRendering)
            out.addCulledFace(d, Cuboids.face(from, to, new float[]{0, 16 - h, 16, 16}, 0, sprite, d, 0, false));
        }
        if ((look & 31) < 16) out.addUnculledFace(Cuboids.face(from, to, new float[]{0, 0, 16, 16}, 0, sprite, Direction.UP, 0, false));
        return new SimpleModelWrapper(out.build(), ChunkRenderTypeSet.of(ItemBlockRenderTypes.getRenderLayer(f.defaultFluidState())), new Material.Baked(sprite));
    }

    /** Farbe der Flüssigkeit im Tank an dieser Stelle. */
    static final BlockColor TINT = (state, level, pos, index) -> {
        Integer look = level == null || pos == null ? null : level.getModelData(pos).get(StorageBlockEntity.LOOK);
        if (look == null) return -1;
        if ((look & 32) != 0) return COOLANT;
        Fluid f = fluid(look);
        return IClientFluidTypeExtensions.of(f).getTintColor(f.defaultFluidState(), level, pos);
    };
}
