package de.marcel1853.crazypc.client;

import com.mojang.math.Quadrant;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.block.BladeState;
import de.marcel1853.crazypc.block.RackLook;
import de.marcel1853.crazypc.block.ServerRackBlock;
import de.marcel1853.crazypc.block.ServerRackBlockEntity;
import de.marcel1853.crazypc.netdev.NetDeviceKind;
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
import net.neoforged.neoforge.client.model.quad.BakedColors;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Blockmodell des Server-Racks: Rahmen und Einschübe kommen aus den JSON-Modellen, dazu zeichnet es die
 * eingebauten Teile jedes Einschubs – CPU mit Kühler, RAM-Riegel, Grafikkarte und Speicher. CPU, RAM und
 * Grafikkarte leuchten in ihrer Stufenfarbe. Alle Teile werden beim Backen einmal vorberechnet.
 */
public final class ServerRackModel implements DynamicBlockStateModel {
    /** Stufenfarben wie bei den Item-Texturen: blau, violett, orange. */
    private static final int[] TIER_COLORS = {0xFFFFFFFF, 0xFF3DA9FC, 0xFF8B6CFF, 0xFFFFB84D};

    // UV-Bereiche in der Sammeltextur server_parts (0–16)
    private static final float[] UV_RAM = {0, 0, 8, 2.5f}, UV_GPU_FRONT = {0, 3, 8, 5}, UV_GPU = {0, 5, 8, 7},
            UV_CPU = {8, 0, 11, 3}, UV_FINS = {11, 0, 16, 3}, UV_FAN = {8, 3, 12, 7}, UV_WATER = {12, 3, 16, 7},
            UV_HDD = {0, 7, 4, 10}, UV_SSD = {4, 7, 8, 10}, UV_NVME = {8, 7, 12, 9};

    private final BlockStateModelPart frame, single;
    /** Rahmenteile je nach Nachbarn: [0 = außen, 1 = innen] für links (West), rechts (Ost), oben, unten. */
    private final BlockStateModelPart[][] sides = new BlockStateModelPart[4][2];
    private final BlockStateModelPart ports;
    private static final String[][] SIDE_PARTS = {{"side_west", "joint_west"}, {"side_east", "joint_east"},
            {"cap_top", "joint_top"}, {"cap_bottom", "joint_bottom"}};
    private final BlockStateModelPart[][] blades = new BlockStateModelPart[ServerRackBlockEntity.BAYS][2];
    /** Netzwerkgeräte im Schacht: [Art][Schacht][aus/an]. */
    private final BlockStateModelPart[][][] devices = new BlockStateModelPart[NetDeviceKind.values().length][ServerRackBlockEntity.BAYS][2];
    /** Teile je Schacht: [Schacht][Teil][Variante] → Flächen. */
    private final List<BakedQuad>[][][] pieces;
    private final Material.Baked particle;

    private static final int CPU = 0, RAM = 1, GPU = 5, STORAGE = 6, COOL1 = 7, COOL2 = 8, PIECES = 9;

    @SuppressWarnings("unchecked")
    private ServerRackModel(ModelBaker baker, Quadrant y) {
        ModelState rot = new Variant.SimpleModelState(Quadrant.R0, y, Quadrant.R0, false).asModelState();
        single = new Variant(id("block/server_rack_v2/single")).withYRot(y).bake(baker);
        frame = new Variant(id("block/server_rack_v2/frame")).withYRot(y).bake(baker);
        for (int i = 0; i < 4; i++) {
            for (int j = 0; j < 2; j++) sides[i][j] = new Variant(id("block/server_rack_v2/" + SIDE_PARTS[i][j])).withYRot(y).bake(baker);
        }
        ports = new Variant(id("block/server_rack_v2/ports")).withYRot(y).bake(baker);
        for (int bay = 0; bay < ServerRackBlockEntity.BAYS; bay++) {
            blades[bay][0] = new Variant(id("block/server_rack_v2/blade_" + bay)).withYRot(y).bake(baker);
            blades[bay][1] = new Variant(id("block/server_rack_v2/blade_" + bay + "_on")).withYRot(y).bake(baker);
        }
        for (NetDeviceKind k : NetDeviceKind.values()) {
            for (int bay = 0; bay < ServerRackBlockEntity.BAYS; bay++) {
                for (int on = 0; on < 2; on++) devices[k.ordinal()][bay][on] = new Variant(id(deviceModel(k, bay, on))).withYRot(y).bake(baker);
            }
        }
        Material.Baked mat = baker.materials().get(new Material(id("block/server_parts")), () -> "crazypc:server_rack");
        particle = frame.particleMaterial();
        pieces = new List[ServerRackBlockEntity.BAYS][PIECES][];
        for (int bay = 0; bay < ServerRackBlockEntity.BAYS; bay++) {
            float b = 15 - 3.5f * (bay + 1) + 0.5f;   // Oberkante der Platine
            Baking k = new Baking(baker, rot, mat);
            List<BakedQuad>[][] p = pieces[bay];
            p[CPU] = new List[]{null, k.box(9.3f, b, 3.5f, 11.9f, b + 0.3f, 6.5f, UV_CPU, UV_CPU)};
            for (int i = 0; i < 4; i++) {
                float x = 8.4f - i * 0.55f;
                p[RAM + i] = new List[]{null, k.box(x, b, 2.5f, x + 0.35f, b + 2.5f, 9f, UV_RAM, UV_RAM)};
            }
            p[GPU] = new List[]{null, k.box(3.9f, b + 0.2f, 1.8f, 6.6f, b + 1.9f, 11.5f, UV_GPU_FRONT, UV_GPU)};
            p[STORAGE] = new List[]{null,
                    k.box(9.3f, b, 10.8f, 11.9f, b + 1.6f, 13.2f, UV_HDD, UV_HDD),
                    k.box(9.4f, b, 11f, 11.8f, b + 0.5f, 13f, UV_SSD, UV_SSD),
                    k.box(9.6f, b, 11.2f, 11.6f, b + 0.2f, 13f, UV_NVME, UV_NVME)};
            p[COOL1] = coolers(k, b + 0.3f, 3.6f);
            p[COOL2] = coolers(k, b, 7.2f);
        }
    }

    private static String deviceModel(NetDeviceKind k, int bay, int on) {
        return "block/netdev/" + k.type + "_bay" + bay + (on == 1 ? "_on" : "");
    }

    /** Kühler-Varianten an einer Stelle: 1 = Lüfter, 2 = Kühlkörper, 3 = Wasserkühler. */
    @SuppressWarnings("unchecked")
    private static List<BakedQuad>[] coolers(Baking k, float y, float z) {
        List<BakedQuad> fan = new ArrayList<>(k.box(9.4f, y, z + 0.1f, 11.8f, y + 2.3f, z + 2.8f, UV_FINS, UV_FINS));
        fan.addAll(k.box(9.35f, y, z, 11.85f, y + 2.3f, z + 0.1f, UV_FAN, UV_FINS));
        return new List[]{null, List.copyOf(fan),
                k.box(9.4f, y, z, 11.8f, y + 1.8f, z + 2.8f, UV_FINS, UV_FINS),
                k.box(9.4f, y, z, 11.8f, y + 0.9f, z + 2.8f, UV_WATER, UV_WATER)};
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(CrazyPC.MODID, path);
    }

    /** Backt Quader mit festen UV-Bereichen (Vorderseite eigens). */
    private record Baking(ModelBaker baker, ModelState rot, Material.Baked mat) {
        List<BakedQuad> box(float x0, float y0, float z0, float x1, float y1, float z1, float[] front, float[] rest) {
            Vector3f from = new Vector3f(x0, y0, z0), to = new Vector3f(x1, y1, z1);
            List<BakedQuad> out = new ArrayList<>(6);
            for (Direction d : Direction.values()) {
                float[] uv = d == Direction.NORTH ? front : rest;
                CuboidFace face = new CuboidFace(null, CuboidFace.NO_TINT, "#all",
                        new CuboidFace.UVs(uv[0], uv[1], uv[2], uv[3]), Quadrant.R0);
                out.add(FaceBakery.bakeQuad(baker, from, to, face, mat, d, rot, null, null, 0));
            }
            return List.copyOf(out);
        }
    }

    @Override
    public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, List<BlockStateModelPart> parts) {
        if (!state.hasProperty(ServerRackBlock.BAYS[0])) {
            parts.add(single);
            return;
        }
        // Nachbar-Racks mit gleicher Richtung: dort dünnes Blech statt Seitenwand/Deckel
        Direction facing = state.getValue(ServerRackBlock.FACING);
        Direction[] dirs = {facing.getCounterClockWise(), facing.getClockWise(), Direction.UP, Direction.DOWN};
        boolean alone = true;
        boolean[] inner = new boolean[4];
        for (int i = 0; i < 4; i++) {
            inner[i] = ServerRackBlock.joins(state, level.getBlockState(pos.relative(dirs[i])));
            alone &= !inner[i];
        }
        if (alone) {
            parts.add(single);
        } else {
            parts.add(frame);
            for (int i = 0; i < 4; i++) parts.add(sides[i][inner[i] ? 1 : 0]);
            if (!inner[2]) parts.add(ports);
        }
        int[] look = level.getModelData(pos).get(ServerRackBlockEntity.LOOK);
        QuadCollection.Builder quads = null;
        for (int bay = 0; bay < ServerRackBlockEntity.BAYS; bay++) {
            BladeState s = state.getValue(ServerRackBlock.BAYS[bay]);
            if (s == BladeState.EMPTY) continue;
            int net = look == null || look.length <= bay ? -1 : RackLook.netKind(look[bay]);
            if (net >= 0) {
                parts.add(devices[net][bay][s == BladeState.ON ? 1 : 0]);
                continue;
            }
            parts.add(blades[bay][s == BladeState.ON ? 1 : 0]);
            if (look == null || look.length <= bay || look[bay] == 0) continue;
            if (quads == null) quads = new QuadCollection.Builder();
            int l = look[bay];
            List<BakedQuad>[][] p = pieces[bay];
            add(quads, p[CPU], RackLook.cpu(l), true);
            for (int i = 0; i < 4; i++) add(quads, p[RAM + i], RackLook.ram(l, i), true);
            add(quads, p[GPU], RackLook.gpu(l), true);
            add(quads, p[STORAGE], RackLook.storage(l), false);
            add(quads, p[COOL1], RackLook.cool1(l), false);
            add(quads, p[COOL2], RackLook.cool2(l), false);
        }
        if (quads != null) parts.add(new SimpleModelWrapper(quads.build(), true, particle));
    }

    private static void add(QuadCollection.Builder out, List<BakedQuad>[] variants, int v, boolean tierColor) {
        // eingefärbte Teile haben nur eine Form (Variante 1), die Stufe steckt in der Farbe
        if (v <= 0 || v >= (tierColor ? TIER_COLORS.length : variants.length)) return;
        int color = tierColor ? TIER_COLORS[v] : 0xFFFFFFFF;
        for (BakedQuad q : variants[tierColor ? 1 : v]) {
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
        return frame.materialFlags();
    }

    /** Im Blockzustand: {"type": "crazypc:server_rack", "y": 90}. */
    public record Unbaked(Quadrant y) implements CustomUnbakedBlockStateModel {
        public static final MapCodec<Unbaked> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Quadrant.CODEC.optionalFieldOf("y", Quadrant.R0).forGetter(Unbaked::y)).apply(i, Unbaked::new));

        @Override
        public BlockStateModel bake(ModelBaker baker) {
            return new ServerRackModel(baker, y);
        }

        @Override
        public void resolveDependencies(Resolver resolver) {
            resolver.markDependency(id("block/server_rack_v2/single"));
            resolver.markDependency(id("block/server_rack_v2/frame"));
            resolver.markDependency(id("block/server_rack_v2/ports"));
            for (String[] pair : SIDE_PARTS) for (String n : pair) resolver.markDependency(id("block/server_rack_v2/" + n));
            for (int bay = 0; bay < ServerRackBlockEntity.BAYS; bay++) {
                resolver.markDependency(id("block/server_rack_v2/blade_" + bay));
                resolver.markDependency(id("block/server_rack_v2/blade_" + bay + "_on"));
                for (NetDeviceKind k : NetDeviceKind.values()) {
                    for (int on = 0; on < 2; on++) resolver.markDependency(id(deviceModel(k, bay, on)));
                }
            }
        }

        @Override
        public MapCodec<? extends CustomUnbakedBlockStateModel> codec() {
            return CODEC;
        }
    }
}
