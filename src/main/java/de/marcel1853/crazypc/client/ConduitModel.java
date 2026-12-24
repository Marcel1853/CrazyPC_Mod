package de.marcel1853.crazypc.client;

import com.mojang.math.Quadrant;
import com.mojang.serialization.MapCodec;
import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.conduit.ConduitBlockEntity;
import de.marcel1853.crazypc.conduit.ConduitGeometry;
import de.marcel1853.crazypc.conduit.ConduitGeometry.Arms;
import de.marcel1853.crazypc.conduit.ConduitGeometry.Part;
import de.marcel1853.crazypc.conduit.ConduitTypes;
import de.marcel1853.crazypc.conduit.Facades;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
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
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.DynamicBlockStateModel;
import net.neoforged.neoforge.client.model.block.CustomUnbakedBlockStateModel;
import net.neoforged.neoforge.model.data.ModelData;
import org.joml.Vector3f;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Blockmodell der Leitungsbündel: baut die Quader aus {@link ConduitGeometry#parts} mit den Texturen unter
 * textures/block/conduit_v3/ (erzeugt von tools/assets/design_conduit_v6.py, eine je Leitungsart). Fertige Bündel
 * werden gemerkt, gleiche Stücke also nur einmal berechnet.
 */
public final class ConduitModel implements DynamicBlockStateModel {
    // UV-Bereiche (0–16) in der Textur einer Leitung (32 × 32) …
    private static final float[] UV_CUBE = {0, 4, 6, 10}, UV_ARROW = {6, 4, 12, 10}, UV_BOTH = {0, 10, 6, 16}, UV_DOT = {6, 10, 12, 16},
            UV_BACK = {12, 4, 15, 7};
    // … und in der gemeinsamen Textur (64 × 64) für Kasten und Platte
    private static final float[] UV_CASE = {0, 0, 5.5f, 5.5f}, UV_PLATE = {8, 0, 16, 8}, UV_RIM = {0, 8, 8, 8.75f};

    /** Was das Aussehen bestimmt. partners: Platz derselben Leitung im Nachbarblock, falls er abweicht. */
    private record Key(List<Integer> types, List<Integer> slots, List<Integer> masks, int plates, long blocked, long adapters, List<Integer> partners) {
    }

    private final Material.Baked[] lines = new Material.Baked[ConduitTypes.COUNT];
    private final Material.Baked shared;
    private final ModelState still = new Variant.SimpleModelState(Quadrant.R0, Quadrant.R0, Quadrant.R0, false).asModelState();
    private final Map<Key, BlockStateModelPart> cache = new ConcurrentHashMap<>();

    private ConduitModel(ModelBaker baker) {
        for (int t = 0; t < lines.length; t++) lines[t] = material(baker, ConduitTypes.itemName(t));
        shared = material(baker, "case");
    }

    private static Material.Baked material(ModelBaker baker, String name) {
        return baker.materials().get(new Material(Identifier.fromNamespaceAndPath(CrazyPC.MODID, "block/conduit_v3/" + name)), () -> "crazypc:conduit");
    }

    @Override
    public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, List<BlockStateModelPart> parts) {
        ModelData data = level.getModelData(pos);
        BlockState facade = data.get(ConduitBlockEntity.FACADE);
        int view = ConduitView.mask;
        if (facade != null && view == 0) {
            Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(facade).collectParts(level, pos, facade, random, parts);
            if (facade.canOcclude()) return;   // hinter Glas bleiben die Leitungen zu sehen
        }
        Integer types = data.get(ConduitBlockEntity.CONTENT), slots = data.get(ConduitBlockEntity.SLOTS);
        Long blocked = data.get(ConduitBlockEntity.BLOCKED);
        if (types == null || slots == null || blocked == null || types == 0) return;
        Arms arms = Facades.only(ConduitGeometry.arms(types, blocked, slots, new ConduitGeometry.Neighbours() {
            @Override
            public int conduitTypes(Direction d) {
                Integer c = level.getModelData(pos.relative(d)).get(ConduitBlockEntity.CONTENT);
                return c == null ? 0 : c;
            }

            @Override
            public BlockState state(Direction d) {
                return level.getBlockState(pos.relative(d));
            }

            @Override
            public int handlerSides() {
                Integer s = data.get(ConduitBlockEntity.HANDLER_SIDES);
                return s == null ? 0 : s;
            }

            @Override
            public long adapters() {
                Long a = data.get(ConduitBlockEntity.ADAPTERS);
                return a == null ? 0 : a;
            }
        }), view);
        if (arms == null) return;
        Integer[] partners = new Integer[arms.types().length * 6];
        for (int i = 0; i < arms.types().length; i++) {
            for (Direction d : Direction.values()) {
                boolean arm = (arms.masks()[i] & 1 << d.ordinal()) != 0;
                partners[i * 6 + d.ordinal()] = arm ? partner(level, pos, d, arms.types()[i], arms.slots()[i]) : -1;
            }
        }
        Key key = new Key(list(arms.types()), list(arms.slots()), list(arms.masks()), arms.plates(), blocked, arms.adapters(), List.of(partners));
        BlockStateModelPart part = cache.get(key);
        if (part == null) {
            part = build(arms, partners);
            if (cache.size() < 4096) cache.put(key, part);
        }
        parts.add(part);
    }

    private static List<Integer> list(int[] a) {
        return Arrays.stream(a).boxed().toList();
    }

    /** Platz derselben Leitung im Nachbarblock, wenn er abweicht (nur in alten Welten), sonst −1. */
    private static int partner(BlockAndTintGetter level, BlockPos pos, Direction d, int type, int own) {
        Integer s = level.getModelData(pos.relative(d)).get(ConduitBlockEntity.SLOTS);
        int other = s == null ? -1 : ConduitGeometry.slotOf(s, type);   // −1 auch am Farbadapter
        return other == own ? -1 : other;
    }

    private BlockStateModelPart build(Arms arms, Integer[] partners) {
        QuadCollection.Builder out = new QuadCollection.Builder();
        for (Part p : ConduitGeometry.parts(arms)) {
            Material.Baked mat = p.line() < 0 ? shared : lines[arms.types()[p.line()]];
            for (Direction f : Direction.values()) {
                boolean end = p.dir() != null && f.getAxis() == p.dir().getAxis();
                switch (p.kind()) {
                    case CASE, ADAPTER -> quad(out, p.box(), f, mat, UV_CASE, 0);
                    case CUBE -> quad(out, p.box(), f, mat, UV_CUBE, 0);
                    case PLATE -> quad(out, p.box(), f, mat, end ? UV_PLATE : UV_RIM, end ? 0 : along(f, p.dir()) % 180 == 0 ? 90 : 0);
                    case PIPE -> {   // von der Blockkante aus gemessen, damit das Muster an der Kante weiterläuft; Enden sind verdeckt
                        float len = p.box()[p.dir().getAxis().ordinal() + 3] - p.box()[p.dir().getAxis().ordinal()];
                        if (!end) quad(out, p.box(), f, mat, new float[]{16 - 2 * len, 0, 16, 4}, along(f, p.dir()));
                    }
                    case CONNECTOR -> {
                        int type = arms.types()[p.line()], off = ConduitGeometry.blocked(arms.blocked(), arms.slots()[p.line()], p.dir());
                        float[] uv = ConduitTypes.isNetwork(type) ? UV_DOT : off == 0 ? UV_BOTH : UV_ARROW;
                        int turn = off == ConduitGeometry.NO_INSERT ? 180 : 0;   // Pfeil zeigt vom Gerät weg
                        quad(out, p.box(), f, mat, end ? UV_BACK : uv, end ? 0 : (along(f, p.dir()) + turn) % 360);
                    }
                }
            }
        }
        for (int i = 0; i < partners.length; i++) if (partners[i] >= 0) coupling(out, arms.slots()[i / 6], partners[i], Direction.values()[i % 6]);
        return new SimpleModelWrapper(out.build(), false, shared);
    }

    /** Kupplungsstück an der Blockkante zwischen zwei verschiedenen Plätzen. */
    private void coupling(QuadCollection.Builder out, int own, int other, Direction d) {
        if (own < 0) return;
        float[] a = ConduitGeometry.along(ConduitGeometry.point(own), d, 1, 0, ConduitGeometry.CUBE);
        float[] b = ConduitGeometry.along(ConduitGeometry.point(other), d, 1, 0, ConduitGeometry.CUBE);
        for (int i = 0; i < 3; i++) {
            a[i] = Math.min(a[i], b[i]);
            a[i + 3] = Math.max(a[i + 3], b[i + 3]);
        }
        for (Direction f : Direction.values()) quad(out, a, f, shared, UV_CASE, 0);
    }

    /** Drehung der Textur auf Seite f, damit ihre x-Achse in Richtung d zeigt. */
    private static int along(Direction f, Direction d) {
        Direction right = switch (f) {
            case NORTH -> Direction.WEST;
            case EAST -> Direction.NORTH;
            case WEST -> Direction.SOUTH;
            default -> Direction.EAST;
        };
        Direction down = f == Direction.UP ? Direction.SOUTH : f == Direction.DOWN ? Direction.NORTH : Direction.DOWN;
        return d == right ? 0 : d == right.getOpposite() ? 180 : d == down ? 90 : 270;
    }

    /** Merkt sich nichts – die fertigen Teile liegen schon im Zwischenspeicher. */
    private static final ModelBaker.Interner PLAIN = new ModelBaker.Interner() {
        @Override
        public org.joml.Vector3fc vector(org.joml.Vector3fc v) {
            return v;
        }

        @Override
        public BakedQuad.MaterialInfo materialInfo(BakedQuad.MaterialInfo m) {
            return m;
        }
    };

    /**
     * Eine Fläche. Ab 180° wird längs gespiegelt statt gedreht: So liegt die helle Kante der Rohre auf beiden Seiten
     * einer Blockkante gleich und die Leitung läuft ohne Sprung durch. Ohne Umgebungsschatten, der je Block Stufen macht.
     */
    private void quad(QuadCollection.Builder out, float[] b, Direction f, Material.Baked mat, float[] uv, int turn) {
        var info = BakedQuad.MaterialInfo.of(mat, com.mojang.blaze3d.platform.Transparency.NONE, CuboidFace.NO_TINT, null, 0, false);
        boolean mirror = turn >= 180;
        out.addUnculledFace(FaceBakery.bakeQuad(PLAIN, new Vector3f(b[0], b[1], b[2]), new Vector3f(b[3], b[4], b[5]),
                new CuboidFace.UVs(mirror ? uv[2] : uv[0], uv[1], mirror ? uv[0] : uv[2], uv[3]), Quadrant.values()[turn % 180 / 90], info, f, still, null));
    }

    @Override
    public Material.Baked particleMaterial() {
        return shared;
    }

    @Override
    public int materialFlags() {
        return 0;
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
            // keine JSON-Modelle nötig
        }

        @Override
        public MapCodec<? extends CustomUnbakedBlockStateModel> codec() {
            return CODEC;
        }
    }
}
