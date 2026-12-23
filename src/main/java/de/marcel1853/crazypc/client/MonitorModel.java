package de.marcel1853.crazypc.client;

import com.mojang.math.Quadrant;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.block.MonitorBlockEntity;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.dispatch.Variant;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.DynamicBlockStateModel;
import net.neoforged.neoforge.client.model.block.CustomUnbakedBlockStateModel;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Blockmodell der Monitore: Ein einzelner Monitor ist ein Stück (single). Im Verbund setzt jeder Block sich aus
 * Teilen zusammen (models/block/&lt;prefix&gt;/ext/…): Glas in der Mitte und Rückseite immer, an Außenkanten Rahmen
 * (bar) und Rückenkante (rim), innen Glasstreifen bis an den Rand – so entsteht ein durchgehender Bildschirm.
 * Welche Kanten außen liegen, kommt als Bitmaske aus {@link MonitorBlockEntity#EDGES}.
 */
public final class MonitorModel implements DynamicBlockStateModel {
    private static final String[] SIDES = {"top", "bottom", "left", "right"};
    private static final String[] PARTS = {"back", "glass_center", "led",
            "bar_top", "bar_bottom", "bar_left", "bar_right", "rim_top", "rim_bottom", "rim_left", "rim_right",
            "glass_top", "glass_bottom", "glass_left", "glass_right",
            "cap_left_top", "cap_left_bottom", "cap_right_top", "cap_right_bottom",
            "glass_left_top", "glass_left_bottom", "glass_right_top", "glass_right_bottom"};

    private final BlockStateModelPart single, stand, extStand;
    private final Map<String, BlockStateModelPart> ext = new HashMap<>();

    private MonitorModel(ModelBaker baker, String prefix, Quadrant y) {
        single = new Variant(id(prefix + "/single")).withYRot(y).bake(baker);
        stand = new Variant(id(prefix + "/stand")).withYRot(y).bake(baker);
        extStand = new Variant(id(prefix + "/ext/stand")).withYRot(y).bake(baker);
        for (String p : PARTS) ext.put(p, new Variant(id(prefix + "/ext/" + p)).withYRot(y).bake(baker));
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(CrazyPC.MODID, "block/" + path);
    }

    @Override
    public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random,
                             List<BlockStateModelPart> parts) {
        var data = level.getModelData(pos);
        Integer edges = data.get(MonitorBlockEntity.EDGES);
        int e = edges == null ? MonitorBlockEntity.ALL_EDGES : edges;
        boolean hasStand = Boolean.TRUE.equals(data.get(MonitorBlockEntity.STAND));
        if (e == MonitorBlockEntity.ALL_EDGES) {
            parts.add(single);
            if (hasStand) parts.add(stand);
            return;
        }
        if (hasStand) parts.add(extStand);
        boolean[] out = new boolean[4];
        for (int i = 0; i < 4; i++) out[i] = (e & (1 << i)) != 0;
        parts.add(ext.get("back"));
        parts.add(ext.get("glass_center"));
        for (int i = 0; i < 4; i++) {
            if (out[i]) {
                parts.add(ext.get("bar_" + SIDES[i]));
                parts.add(ext.get("rim_" + SIDES[i]));
            } else {
                parts.add(ext.get("glass_" + SIDES[i]));
            }
        }
        for (int s = 2; s < 4; s++) {
            for (int v = 0; v < 2; v++) {
                String name = SIDES[s] + "_" + SIDES[v];
                if (out[s] && !out[v]) parts.add(ext.get("cap_" + name));
                else if (!out[s] && !out[v]) parts.add(ext.get("glass_" + name));
            }
        }
        if (out[1] && out[3]) parts.add(ext.get("led"));
    }

    @Override
    public Material.Baked particleMaterial() {
        return single.particleMaterial();
    }

    @Override
    public int materialFlags() {
        return single.materialFlags();
    }

    /** Im Blockzustand: {"type": "crazypc:monitor", "prefix": "monitor_v2", "y": 90}. */
    public record Unbaked(String prefix, Quadrant y) implements CustomUnbakedBlockStateModel {
        public static final MapCodec<Unbaked> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                com.mojang.serialization.Codec.STRING.fieldOf("prefix").forGetter(Unbaked::prefix),
                Quadrant.CODEC.optionalFieldOf("y", Quadrant.R0).forGetter(Unbaked::y)).apply(i, Unbaked::new));

        @Override
        public BlockStateModel bake(ModelBaker baker) {
            return new MonitorModel(baker, prefix, y);
        }

        @Override
        public void resolveDependencies(Resolver resolver) {
            resolver.markDependency(id(prefix + "/single"));
            resolver.markDependency(id(prefix + "/stand"));
            resolver.markDependency(id(prefix + "/ext/stand"));
            for (String p : PARTS) resolver.markDependency(id(prefix + "/ext/" + p));
        }

        @Override
        public MapCodec<? extends CustomUnbakedBlockStateModel> codec() {
            return CODEC;
        }
    }
}
