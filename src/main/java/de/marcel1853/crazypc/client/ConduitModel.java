package de.marcel1853.crazypc.client;

import com.mojang.serialization.MapCodec;
import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.conduit.ConduitBlockEntity;
import de.marcel1853.crazypc.conduit.ConduitGeometry;
import de.marcel1853.crazypc.conduit.ConduitTypes;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.dispatch.Variant;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.SimpleModelWrapper;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.DynamicBlockStateModel;
import net.neoforged.neoforge.client.model.block.CustomUnbakedBlockStateModel;
import net.neoforged.neoforge.client.model.quad.BakedColors;
import net.neoforged.neoforge.model.data.ModelData;

import java.util.ArrayList;
import java.util.List;

/**
 * Blockmodell der Leitungsbündel: Glasröhren mit leuchtendem Inhalt auf vier festen Plätzen. Die Teile kommen aus den
 * JSON-Modellen unter models/block/conduit_v2/ (erzeugt von tools/assets/design_conduit.py) und werden beim Backen
 * einmal in Flächenlisten umgewandelt; beim Zeichnen werden nur noch die passenden zusammengesteckt. Gerade
 * Durchläufe bekommen ein Röhrenstück, Ecken, Abzweige und Enden einen Glasknoten. Netzwerk wird eingefärbt.
 */
public final class ConduitModel implements DynamicBlockStateModel {
    private static final int NETWORK = 0, WATER = 1, POWER = 2;
    private static final String[] KINDS = {"network", "water", "power"};
    private static final String[] AXES = {"x", "y", "z"};

    /** Glas: [Platz][0 = Knoten, 1–3 = gerades Stück je Achse, 4–9 = Arm je Richtung] */
    private final List<BakedQuad>[][] glass = new List[4][10];
    /** Inhalt: [Art][Platz][wie oben] */
    private final List<BakedQuad>[][][] content = new List[3][4][10];
    private final List<BakedQuad>[][] plates = new List[4][6];
    /** Stahlring an der Blockkante: [Platz][Richtung][Platz derselben Leitung im Nachbarblock] */
    private final List<BakedQuad>[][][] rings = new List[4][6][4];
    private final Material.Baked particle;
    private int flags;

    @SuppressWarnings("unchecked")
    private ConduitModel(ModelBaker baker) {
        BlockStateModelPart first = null;
        for (int slot = 0; slot < 4; slot++) {
            String sp = "slot" + slot;
            glass[slot][0] = quads(baker, sp + "_node");
            for (int a = 0; a < 3; a++) glass[slot][1 + a] = quads(baker, sp + "_glass_core_" + AXES[a]);
            for (Direction d : Direction.values()) {
                glass[slot][4 + d.ordinal()] = quads(baker, sp + "_glass_arm_" + d.getSerializedName());
                plates[slot][d.ordinal()] = quads(baker, sp + "_plate_" + d.getSerializedName());
                for (int j = 0; j < 4; j++) rings[slot][d.ordinal()][j] = quads(baker, sp + "_ring_" + d.getSerializedName() + "_" + j);
            }
            for (int k = 0; k < KINDS.length; k++) {
                String kp = KINDS[k] + "_" + sp;
                content[k][slot][0] = quads(baker, kp + "_node");
                for (int a = 0; a < 3; a++) content[k][slot][1 + a] = quads(baker, kp + "_core_" + AXES[a]);
                for (Direction d : Direction.values()) content[k][slot][4 + d.ordinal()] = quads(baker, kp + "_arm_" + d.getSerializedName());
            }
        }
        particle = new Variant(id("slot0_node")).bake(baker).particleMaterial();
    }

    private static Identifier id(String name) {
        return Identifier.fromNamespaceAndPath(CrazyPC.MODID, "block/conduit_v2/" + name);
    }

    private List<BakedQuad> quads(ModelBaker baker, String name) {
        BlockStateModelPart part = new Variant(id(name)).bake(baker);
        flags |= part.materialFlags();
        List<BakedQuad> out = new ArrayList<>(part.getQuads(null));
        for (Direction d : Direction.values()) out.addAll(part.getQuads(d));
        return List.copyOf(out);
    }

    @Override
    public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, List<BlockStateModelPart> parts) {
        ModelData data = level.getModelData(pos);
        Integer contentBits = data.get(ConduitBlockEntity.CONTENT);
        Integer slotBits = data.get(ConduitBlockEntity.SLOTS);
        if (contentBits == null || slotBits == null || (contentBits & ConduitTypes.MASK) == 0) return;
        int types = contentBits & ConduitTypes.MASK, disabled = contentBits >>> ConduitTypes.COUNT;
        ConduitGeometry.Arms arms = ConduitGeometry.arms(types, disabled, slotBits, new ConduitGeometry.Neighbours() {
            @Override
            public int conduitTypes(Direction d) {
                Integer c = level.getModelData(pos.relative(d)).get(ConduitBlockEntity.CONTENT);
                return c == null ? 0 : c & ConduitTypes.MASK;
            }

            @Override
            public BlockState state(Direction d) {
                return level.getBlockState(pos.relative(d));
            }
        });
        QuadCollection.Builder quads = new QuadCollection.Builder();
        for (int i = 0; i < arms.types().length; i++) {
            int slot = arms.slots()[i];
            if (slot < 0) continue;
            int type = arms.types()[i], mask = arms.masks()[i];
            int kind = type == ConduitTypes.WATER ? WATER : type == ConduitTypes.POWER ? POWER : NETWORK;
            int color = ConduitTypes.color(type);
            int middle = ConduitGeometry.straightAxis(mask);
            add(quads, glass[slot][middle], 0xFFFFFFFF);
            add(quads, content[kind][slot][middle], color);
            for (Direction d : Direction.values()) {
                if ((mask & (1 << d.ordinal())) == 0) continue;
                add(quads, glass[slot][4 + d.ordinal()], 0xFFFFFFFF);
                add(quads, content[kind][slot][4 + d.ordinal()], color);
                if ((arms.plates() & (1 << d.ordinal())) != 0) add(quads, plates[slot][d.ordinal()], 0xFFFFFFFF);
                add(quads, rings[slot][d.ordinal()][partner(level, pos, d, type, slot)], 0xFFFFFFFF);
            }
        }
        parts.add(new SimpleModelWrapper(quads.build(), true, particle));
    }

    /** Platz derselben Leitung im Nachbarblock (anderer Platz = Kupplungsstück über beide Röhren), sonst der eigene. */
    private static int partner(BlockAndTintGetter level, BlockPos pos, Direction d, int type, int own) {
        Integer s = level.getModelData(pos.relative(d)).get(ConduitBlockEntity.SLOTS);
        int other = s == null ? -1 : ConduitGeometry.slotOf(s, type);
        return other < 0 ? own : other;
    }

    private static void add(QuadCollection.Builder out, List<BakedQuad> quads, int color) {
        for (BakedQuad q : quads) {
            if (color != 0xFFFFFFFF) {
                q = new BakedQuad(q.position0(), q.position1(), q.position2(), q.position3(),
                        q.packedUV0(), q.packedUV1(), q.packedUV2(), q.packedUV3(),
                        q.direction(), q.materialInfo(), q.bakedNormals(), BakedColors.of(color));
            }
            out.addUnculledFace(q);
        }
    }

    @Override
    public Material.Baked particleMaterial() {
        return particle;
    }

    @Override
    public int materialFlags() {
        return flags;
    }

    /** Im Blockzustand: {"type": "crazypc:conduit"}. */
    public record Unbaked() implements CustomUnbakedBlockStateModel {
        public static final MapCodec<Unbaked> CODEC = MapCodec.unit(new Unbaked());

        @Override
        public BlockStateModel bake(ModelBaker baker) {
            return new ConduitModel(baker);
        }

        @Override
        public void resolveDependencies(Resolver resolver) {
            for (int slot = 0; slot < 4; slot++) {
                String sp = "slot" + slot;
                resolver.markDependency(id(sp + "_node"));
                for (String a : AXES) resolver.markDependency(id(sp + "_glass_core_" + a));
                for (Direction d : Direction.values()) {
                    resolver.markDependency(id(sp + "_glass_arm_" + d.getSerializedName()));
                    resolver.markDependency(id(sp + "_plate_" + d.getSerializedName()));
                    for (int j = 0; j < 4; j++) resolver.markDependency(id(sp + "_ring_" + d.getSerializedName() + "_" + j));
                }
                for (String k : KINDS) {
                    resolver.markDependency(id(k + "_" + sp + "_node"));
                    for (String a : AXES) resolver.markDependency(id(k + "_" + sp + "_core_" + a));
                    for (Direction d : Direction.values()) resolver.markDependency(id(k + "_" + sp + "_arm_" + d.getSerializedName()));
                }
            }
        }

        @Override
        public MapCodec<? extends CustomUnbakedBlockStateModel> codec() {
            return CODEC;
        }
    }
}
