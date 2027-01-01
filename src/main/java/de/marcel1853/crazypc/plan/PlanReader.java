package de.marcel1853.crazypc.plan;

import com.mojang.serialization.Dynamic;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Liest Bauwerke anderer Programme: Litematica (.litematic), WorldEdit (.schem, Fassung 1 bis 3) und Konstruktionsblock (.nbt).
 * Welches Format es ist, zeigt der Inhalt. Die Dateien kommen von Spielern, deshalb wird jede Größe geprüft.
 */
public final class PlanReader {
    private PlanReader() {
    }

    public static final int MAX_FILE = 8 << 20;
    private static final long MAX_MEMORY = 128L << 20;

    public static boolean isPlan(String file) {
        String n = file.toLowerCase(Locale.ROOT);
        return n.endsWith(".litematic") || n.endsWith(".schem") || n.endsWith(".nbt");
    }

    public static BuildPlan read(byte[] file) throws PlanException {
        if (file.length > MAX_FILE) throw new PlanException("Die Datei ist zu groß");
        try {
            CompoundTag tag = NbtIo.readCompressed(new ByteArrayInputStream(file), NbtAccounter.create(MAX_MEMORY));
            return read(new Dynamic<>(NbtOps.INSTANCE, tag));
        } catch (IOException | RuntimeException e) {   // Minecraft meldet beschädigte und zu große Daten mit verschiedenen Fehlern
            throw new PlanException("Die Datei ist beschädigt");
        }
    }

    private static BuildPlan read(Dynamic<Tag> d) throws PlanException {
        if (has(d, "Regions")) return litematic(d);
        if (has(d, "Schematic")) d = d.get("Schematic").orElseEmptyMap();   // WorldEdit ab Fassung 3
        if (has(d, "Width")) return schem(d);
        if (has(d, "size")) return structure(d);
        throw new PlanException("Dieses Dateiformat geht nicht");
    }

    private static boolean has(Dynamic<Tag> d, String key) {
        return d.get(key).result().isPresent();
    }

    /** Palette mit fertigen Blockzuständen; was es hier nicht gibt, bleibt leer und wird gezählt. */
    private static final class Palette {
        final @Nullable BlockState[] states;
        final String[] names;

        Palette(int size) throws PlanException {
            if (size < 1 || size > BuildPlan.MAX_STATES) throw new PlanException("Das Bauwerk hat zu viele verschiedene Blöcke");
            states = new BlockState[size];
            names = new String[size];
        }

        void put(int i, PlanStates.Raw raw, int version) throws PlanException {
            if (i < 0 || i >= states.length) throw new PlanException("Die Datei ist beschädigt");
            PlanStates.Raw r = raw.update(version, current());
            names[i] = r.name();
            states[i] = r.find();
        }

        void place(BuildPlan.Builder to, int x, int y, int z, int i) throws PlanException {
            if (i < 0 || i >= states.length || names[i] == null) throw new PlanException("Die Datei ist beschädigt");
            if (states[i] == null) to.unknown(names[i]);
            else to.set(x, y, z, states[i]);
        }

        static Palette of(List<Dynamic<Tag>> list, int version) throws PlanException {
            Palette p = new Palette(list.size());
            for (int i = 0; i < list.size(); i++) p.put(i, PlanStates.Raw.read(list.get(i)), version);
            return p;
        }
    }

    private static int current() {
        return NbtUtils.getDataVersion(NbtUtils.addCurrentDataVersion(new CompoundTag()), 0);
    }

    // ------------------------------------------------------------------ Konstruktionsblock

    private static BuildPlan structure(Dynamic<Tag> d) throws PlanException {
        int[] size = d.get("size").asIntStream().toArray();
        if (size.length != 3) throw new PlanException("Die Datei ist beschädigt");
        BuildPlan.Builder out = new BuildPlan.Builder(size[0], size[1], size[2]);
        List<Dynamic<Tag>> states = list(d, "palette");
        if (states.isEmpty()) {   // mehrere Paletten zur Auswahl (Schiffswracks): die erste
            List<Dynamic<Tag>> all = list(d, "palettes");
            if (!all.isEmpty()) states = all.getFirst().asList(x -> x);
        }
        int version = d.get("DataVersion").asInt(0);
        Palette palette = Palette.of(states, version);
        for (Dynamic<Tag> b : list(d, "blocks")) {
            int[] at = b.get("pos").asIntStream().toArray();
            if (at.length != 3) throw new PlanException("Die Datei ist beschädigt");
            int i = b.get("state").asInt(-1);
            if (i >= 0 && i < palette.states.length && palette.states[i] != null && palette.states[i].is(Blocks.JIGSAW)) {
                // Verbundblock aus Dörfern und Festungen: Hier steht, was Minecraft daraus macht
                String text = b.get("nbt").get("final_state").asString("minecraft:air");
                BlockState s = PlanStates.Raw.parse(text).update(version, current()).find();
                if (s != null) out.set(at[0], at[1], at[2], s);
                continue;
            }
            palette.place(out, at[0], at[1], at[2], i);
        }
        return out.build();
    }

    private static List<Dynamic<Tag>> list(Dynamic<Tag> d, String key) {
        return d.get(key).asList(x -> x);
    }

    // ------------------------------------------------------------------ WorldEdit

    private static BuildPlan schem(Dynamic<Tag> d) throws PlanException {
        int w = d.get("Width").asInt(0) & 0xFFFF, h = d.get("Height").asInt(0) & 0xFFFF, l = d.get("Length").asInt(0) & 0xFFFF;
        BuildPlan.Builder out = new BuildPlan.Builder(w, h, l);
        boolean v3 = has(d, "Blocks");
        Dynamic<Tag> at = v3 ? d.get("Blocks").orElseEmptyMap() : d;
        Map<String, Integer> names = at.get("Palette").asMap(k -> k.asString(""), v -> v.asInt(-1));
        int size = 0;
        for (int i : names.values()) size = Math.max(size, i + 1);
        Palette palette = new Palette(size);
        int version = d.get("DataVersion").asInt(0);
        for (Map.Entry<String, Integer> e : names.entrySet()) palette.put(e.getValue(), PlanStates.Raw.parse(e.getKey()), version);
        ByteBuffer data = at.get(v3 ? "Data" : "BlockData").asByteBuffer();
        for (int y = 0; y < h; y++) for (int z = 0; z < l; z++) for (int x = 0; x < w; x++) palette.place(out, x, y, z, varInt(data));
        return out.build();
    }

    private static int varInt(ByteBuffer in) throws PlanException {
        int value = 0;
        for (int shift = 0; shift < 35; shift += 7) {
            if (!in.hasRemaining()) break;
            byte b = in.get();
            value |= (b & 127) << shift;
            if (b >= 0) return value;
        }
        throw new PlanException("Die Datei ist beschädigt");
    }

    // ------------------------------------------------------------------ Litematica

    /** Ein Teilbereich; Litematica erlaubt negative Maße, dann liegt die Ecke am anderen Ende. */
    private record Region(int x, int y, int z, int w, int h, int l, Dynamic<Tag> data) {
        static Region of(Dynamic<Tag> d) throws PlanException {
            int[] at = new int[3], size = new int[3];
            String[] axes = {"x", "y", "z"};
            for (int i = 0; i < 3; i++) {
                int s = d.get("Size").get(axes[i]).asInt(0), p = d.get("Position").get(axes[i]).asInt(0);
                if (s == 0 || Math.abs((long) s) > BuildPlan.MAX_SIDE || Math.abs((long) p) > 1 << 20) throw new PlanException("Das Bauwerk ist zu groß");
                size[i] = Math.abs(s);
                at[i] = s < 0 ? p + s + 1 : p;
            }
            return new Region(at[0], at[1], at[2], size[0], size[1], size[2], d);
        }
    }

    private static BuildPlan litematic(Dynamic<Tag> d) throws PlanException {
        List<Region> regions = new ArrayList<>();
        for (Dynamic<Tag> r : d.get("Regions").asMap(k -> k, v -> v).values()) regions.add(Region.of(r));
        if (regions.isEmpty() || regions.size() > 64) throw new PlanException("Die Datei enthält kein Bauwerk");
        int x0 = Integer.MAX_VALUE, y0 = x0, z0 = x0, x1 = Integer.MIN_VALUE, y1 = x1, z1 = x1;
        long work = 0;
        for (Region r : regions) {
            x0 = Math.min(x0, r.x);
            y0 = Math.min(y0, r.y);
            z0 = Math.min(z0, r.z);
            x1 = Math.max(x1, r.x + r.w);
            y1 = Math.max(y1, r.y + r.h);
            z1 = Math.max(z1, r.z + r.l);
            work += (long) r.w * r.h * r.l;
        }
        if (work > BuildPlan.MAX_VOLUME) throw new PlanException("Das Bauwerk ist zu groß");
        BuildPlan.Builder out = new BuildPlan.Builder(x1 - x0, y1 - y0, z1 - z0);
        int version = d.get("MinecraftDataVersion").asInt(0);
        for (Region r : regions) {
            List<Dynamic<Tag>> states = list(r.data, "BlockStatePalette");
            Palette palette = Palette.of(states, version);
            int bits = Math.max(2, 32 - Integer.numberOfLeadingZeros(states.size() - 1));
            long[] packed = r.data.get("BlockStates").asLongStream().toArray();
            long n = 0, mask = (1L << bits) - 1;
            if (packed.length < ((long) r.w * r.h * r.l * bits + 63) / 64) throw new PlanException("Die Datei ist beschädigt");
            for (int y = 0; y < r.h; y++) for (int z = 0; z < r.l; z++) for (int x = 0; x < r.w; x++, n += bits) {
                int word = (int) (n >> 6), shift = (int) (n & 63);   // Werte laufen über die Grenze zweier long hinweg
                long v = packed[word] >>> shift;
                if (shift + bits > 64) v |= packed[word + 1] << 64 - shift;
                palette.place(out, r.x - x0 + x, r.y - y0 + y, r.z - z0 + z, (int) (v & mask));
            }
        }
        return out.build();
    }
}
