package de.marcel1853.crazypc.client;

import net.minecraft.resources.Identifier;
import de.marcel1853.crazypc.core.init.ModFluids;
import com.mojang.blaze3d.platform.Transparency;
import com.mojang.math.Quadrant;
import de.marcel1853.crazypc.block.StorageBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.dispatch.ModelState;
import net.minecraft.client.renderer.block.dispatch.Variant;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.SimpleModelWrapper;
import net.minecraft.client.resources.model.cuboid.CuboidFace;
import net.minecraft.client.resources.model.cuboid.FaceBakery;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Flüssigkeit im Tank: nimmt Textur und Farbe von Minecraft bzw. der Mod, aus der sie stammt – Wasser also in der Farbe
 * des Bioms. Kühlflüssigkeit ist Wasser in Türkis. look siehe {@link StorageBlockEntity#LOOK}.
 */
final class TankLiquid {
    private static final int COOLANT = 0xFF2FD3C0;

    private final ModelState still = new Variant.SimpleModelState(Quadrant.R0, Quadrant.R0, Quadrant.R0, false).asModelState();
    private final Map<Integer, BlockStateModelPart> cache = new ConcurrentHashMap<>();

    /** Kühlflüssigkeit in Anzeigen und Tanks anderer Mods: Wasser in Türkis. */
    static void registerFluids(net.neoforged.neoforge.client.event.RegisterFluidModelsEvent e) {
        Material still = new Material(Identifier.withDefaultNamespace("block/water_still")), flow = new Material(Identifier.withDefaultNamespace("block/water_flow"));
        e.register(new FluidModel.Unbaked(still, flow, null, net.neoforged.neoforge.client.fluid.FluidTintSources.constant(COOLANT)), ModFluids.COOLANT, ModFluids.FLOWING_COOLANT);
    }

    private static Fluid fluid(int look) {
        return look >> 8 == 0 ? Fluids.WATER : BuiltInRegistries.FLUID.byId(look >> 8);
    }

    private static FluidModel model(Fluid f) {
        return Minecraft.getInstance().getModelManager().getFluidStateModelSet().get(f.defaultFluidState());
    }

    BlockStateModelPart part(int look) {
        return cache.computeIfAbsent(look & ~32, this::build);   // Kühlflüssigkeit unterscheidet nur die Farbe
    }

    private BlockStateModelPart build(int look) {
        Fluid f = fluid(look);
        Material.Baked mat = model(f).stillMaterial();
        Transparency see = mat.forceTranslucent() ? Transparency.TRANSLUCENT : mat.sprite().transparency();
        var info = BakedQuad.MaterialInfo.of(mat, see, 0, null, f.getFluidType().getLightLevel(), false);
        float h = Math.min(look & 31, 15.99f);
        Vector3f from = new Vector3f(0, 0, 0), to = new Vector3f(16, h, 16);
        QuadCollection.Builder out = new QuadCollection.Builder();
        for (Direction d : Direction.Plane.HORIZONTAL) {   // zum Nachbartank hin entfällt die Wand (StorageBlock.skipRendering)
            out.addCulledFace(d, FaceBakery.bakeQuad(PLAIN, from, to, new CuboidFace.UVs(0, 16 - h, 16, 16), Quadrant.R0, info, d, still, null));
        }
        if ((look & 31) < 16) {
            out.addUnculledFace(FaceBakery.bakeQuad(PLAIN, from, to, new CuboidFace.UVs(0, 0, 16, 16), Quadrant.R0, info, Direction.UP, still, null));
        }
        return new SimpleModelWrapper(out.build(), false, mat);
    }

    /** Farbe der Flüssigkeit im Tank an dieser Stelle. */
    static final BlockTintSource TINT = new BlockTintSource() {
        @Override
        public int color(BlockState state) {
            return -1;
        }

        @Override
        public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
            Integer look = level.getModelData(pos).get(StorageBlockEntity.LOOK);
            if (look == null) return -1;
            if ((look & 32) != 0) return COOLANT;
            Fluid f = fluid(look);
            var tint = model(f).fluidTintSource();
            return tint == null ? -1 : tint.colorInWorld(f.defaultFluidState(), state, level, pos);
        }
    };

    private static final ModelBaker.Interner PLAIN = new ModelBaker.Interner() {
        @Override
        public Vector3fc vector(Vector3fc v) {
            return v;
        }

        @Override
        public BakedQuad.MaterialInfo materialInfo(BakedQuad.MaterialInfo m) {
            return m;
        }
    };
}
