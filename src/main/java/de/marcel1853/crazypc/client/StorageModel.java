package de.marcel1853.crazypc.client;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.block.StorageBlockEntity;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.dispatch.Variant;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.DynamicBlockStateModel;
import net.neoforged.neoforge.client.model.block.CustomUnbakedBlockStateModel;

import java.util.List;

/**
 * Modell von Wassertank und Powercell: Außenwand (face_&lt;seite&gt;) nur, wo kein gleicher Block angrenzt, Rahmenkante
 * (edge_&lt;a&gt;_&lt;b&gt;), wo zwei Außenseiten zusammenstoßen. Dazu der Inhalt aus {@link StorageBlockEntity#LOOK}:
 * Tank = water_&lt;höhe&gt; (Bit 32: coolant_&lt;höhe&gt;), Powercell = leuchtende Seitenfenster (face_&lt;seite&gt;_on). Teile aus design_storage.py.
 */
public final class StorageModel implements DynamicBlockStateModel {
    static final Direction[][] EDGES = {
            {Direction.NORTH, Direction.WEST}, {Direction.NORTH, Direction.EAST}, {Direction.SOUTH, Direction.WEST},
            {Direction.SOUTH, Direction.EAST}, {Direction.NORTH, Direction.DOWN}, {Direction.NORTH, Direction.UP},
            {Direction.SOUTH, Direction.DOWN}, {Direction.SOUTH, Direction.UP}, {Direction.WEST, Direction.DOWN},
            {Direction.WEST, Direction.UP}, {Direction.EAST, Direction.DOWN}, {Direction.EAST, Direction.UP}};

    private final boolean tank;
    private final BlockStateModelPart[] faces = new BlockStateModelPart[6], facesOn = new BlockStateModelPart[6];
    private final BlockStateModelPart[] edges = new BlockStateModelPart[EDGES.length];
    /** Tank: Wasser je Höhe 2, 4 … 16 (Index = Höhe / 2). */
    private final BlockStateModelPart[] water = new BlockStateModelPart[9], coolant = new BlockStateModelPart[9];

    private StorageModel(ModelBaker baker, String prefix, boolean tank) {
        this.tank = tank;
        for (Direction d : Direction.values()) {
            faces[d.ordinal()] = part(baker, prefix + "/face_" + d.getSerializedName());
            if (!tank && d.getAxis().isHorizontal()) facesOn[d.ordinal()] = part(baker, prefix + "/face_" + d.getSerializedName() + "_on");
        }
        for (int i = 0; i < EDGES.length; i++) edges[i] = part(baker, edgeName(prefix, i));
        if (tank) for (int h = 2; h <= 16; h += 2) {
            water[h / 2] = part(baker, prefix + "/water_" + h);
            coolant[h / 2] = part(baker, prefix + "/coolant_" + h);
        }
    }

    private static String edgeName(String prefix, int i) {
        return prefix + "/edge_" + EDGES[i][0].getSerializedName() + "_" + EDGES[i][1].getSerializedName();
    }

    private static BlockStateModelPart part(ModelBaker baker, String path) {
        return new Variant(id(path)).bake(baker);
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(CrazyPC.MODID, "block/" + path);
    }

    @Override
    public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random,
                             List<BlockStateModelPart> parts) {
        int outer = 0;
        for (Direction d : Direction.values()) {
            if (level.getBlockState(pos.relative(d)).getBlock() != state.getBlock()) outer |= 1 << d.ordinal();
        }
        Integer lookData = level.getModelData(pos).get(StorageBlockEntity.LOOK);
        int look = lookData == null ? 0 : lookData;
        for (Direction d : Direction.values()) {
            if ((outer & (1 << d.ordinal())) == 0) continue;
            BlockStateModelPart on = facesOn[d.ordinal()];
            parts.add(look == 1 && on != null ? on : faces[d.ordinal()]);
        }
        for (int i = 0; i < EDGES.length; i++) {
            if ((outer & (1 << EDGES[i][0].ordinal())) != 0 && (outer & (1 << EDGES[i][1].ordinal())) != 0) parts.add(edges[i]);
        }
        if (tank && (look & 31) >= 2) parts.add(((look & 32) != 0 ? coolant : water)[Math.min(8, (look & 31) / 2)]);
    }

    @Override
    public Material.Baked particleMaterial() {
        return edges[0].particleMaterial();
    }

    @Override
    public int materialFlags() {
        int f = 0;
        for (BlockStateModelPart p : faces) f |= p.materialFlags();
        if (tank) f |= water[8].materialFlags();
        return f;
    }

    /** Im Blockzustand: {"type": "crazypc:storage", "prefix": "tank_v2", "tank": true}. */
    public record Unbaked(String prefix, boolean tank) implements CustomUnbakedBlockStateModel {
        public static final MapCodec<Unbaked> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.STRING.fieldOf("prefix").forGetter(Unbaked::prefix),
                Codec.BOOL.optionalFieldOf("tank", false).forGetter(Unbaked::tank)).apply(i, Unbaked::new));

        @Override
        public BlockStateModel bake(ModelBaker baker) {
            return new StorageModel(baker, prefix, tank);
        }

        @Override
        public void resolveDependencies(Resolver resolver) {
            for (Direction d : Direction.values()) {
                resolver.markDependency(id(prefix + "/face_" + d.getSerializedName()));
                if (!tank && d.getAxis().isHorizontal()) resolver.markDependency(id(prefix + "/face_" + d.getSerializedName() + "_on"));
            }
            for (int i = 0; i < EDGES.length; i++) resolver.markDependency(id(edgeName(prefix, i)));
            if (tank) for (int h = 2; h <= 16; h += 2) {
                resolver.markDependency(id(prefix + "/water_" + h));
                resolver.markDependency(id(prefix + "/coolant_" + h));
            }
        }

        @Override
        public MapCodec<? extends CustomUnbakedBlockStateModel> codec() {
            return CODEC;
        }
    }
}
