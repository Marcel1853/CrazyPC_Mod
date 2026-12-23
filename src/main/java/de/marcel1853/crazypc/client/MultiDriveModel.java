package de.marcel1853.crazypc.client;

import com.mojang.math.Quadrant;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.block.MultiDriveBlockEntity;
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

import java.util.List;

/**
 * Modell von Disketten-Array und USB-Hub: Gehäuse plus je Schacht das gesteckte Medium und die LED. Die Belegung kommt
 * als {@link MultiDriveBlockEntity#LOOK} (je Schacht 5 Bit: Medium = Media-Ordinal in Bit 0–2, LED 0 aus, 1 an, 2 Zugriff in Bit 3–4).
 * Teile: &lt;prefix&gt;/base, floppy_i bzw. usb_i_&lt;stufe&gt;, led_i_{off,on,busy} (aus tools/assets/design_drive.py).
 */
public final class MultiDriveModel implements DynamicBlockStateModel {
    private static final String[] LED = {"off", "on", "busy"};

    private final BlockStateModelPart base;
    /** [Schacht][Media-Ordinal] – null, wenn es das Teil nicht gibt. */
    private final BlockStateModelPart[][] media;
    private final BlockStateModelPart[][] leds;

    private MultiDriveModel(ModelBaker baker, String prefix, int slots, Quadrant y) {
        base = part(baker, prefix + "/base", y);
        media = new BlockStateModelPart[slots][5];
        leds = new BlockStateModelPart[slots][3];
        for (int i = 0; i < slots; i++) {
            String[] names = mediaParts(prefix, i);
            // Media-Ordinal: 1 = Diskette, 2–4 = USB-Stick Stufe 1–3
            for (int k = 0; k < names.length; k++) media[i][isHub(prefix) ? 2 + k : 1] = part(baker, names[k], y);
            for (int l = 0; l < 3; l++) leds[i][l] = part(baker, prefix + "/led_" + i + "_" + LED[l], y);
        }
    }

    private static boolean isHub(String prefix) {
        return prefix.startsWith("usb_hub");
    }

    private static String[] mediaParts(String prefix, int i) {
        if (isHub(prefix)) return new String[]{prefix + "/usb_" + i + "_1", prefix + "/usb_" + i + "_2", prefix + "/usb_" + i + "_3"};
        return new String[]{prefix + "/floppy_" + i};
    }

    private static BlockStateModelPart part(ModelBaker baker, String path, Quadrant y) {
        return new Variant(id(path)).withYRot(y).bake(baker);
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(CrazyPC.MODID, "block/" + path);
    }

    @Override
    public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random,
                             List<BlockStateModelPart> parts) {
        Integer look = level.getModelData(pos).get(MultiDriveBlockEntity.LOOK);
        int l = look == null ? 0 : look;
        parts.add(base);
        for (int i = 0; i < media.length; i++) {
            int bits = (l >>> (i * 5)) & 31;
            BlockStateModelPart m = media[i][Math.min(4, bits & 7)];
            if (m != null) parts.add(m);
            parts.add(leds[i][Math.min(2, bits >>> 3)]);
        }
    }

    @Override
    public Material.Baked particleMaterial() {
        return base.particleMaterial();
    }

    @Override
    public int materialFlags() {
        return base.materialFlags();
    }

    /** Im Blockzustand: {"type": "crazypc:multi_drive", "prefix": "floppy_array_v2", "slots": 5, "y": 90}. */
    public record Unbaked(String prefix, int slots, Quadrant y) implements CustomUnbakedBlockStateModel {
        public static final MapCodec<Unbaked> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.STRING.fieldOf("prefix").forGetter(Unbaked::prefix),
                Codec.INT.fieldOf("slots").forGetter(Unbaked::slots),
                Quadrant.CODEC.optionalFieldOf("y", Quadrant.R0).forGetter(Unbaked::y)).apply(i, Unbaked::new));

        @Override
        public BlockStateModel bake(ModelBaker baker) {
            return new MultiDriveModel(baker, prefix, slots, y);
        }

        @Override
        public void resolveDependencies(Resolver resolver) {
            resolver.markDependency(id(prefix + "/base"));
            for (int i = 0; i < slots; i++) {
                for (String n : mediaParts(prefix, i)) resolver.markDependency(id(n));
                for (String l : LED) resolver.markDependency(id(prefix + "/led_" + i + "_" + l));
            }
        }

        @Override
        public MapCodec<? extends CustomUnbakedBlockStateModel> codec() {
            return CODEC;
        }
    }
}
