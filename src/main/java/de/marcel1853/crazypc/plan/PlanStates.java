package de.marcel1853.crazypc.plan;

import com.mojang.serialization.Dynamic;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.datafix.fixes.References;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.TreeMap;

/** Blockzustände als Text wie {@code minecraft:oak_stairs[facing=north,half=top]}, auch aus älteren Minecraft-Versionen. */
final class PlanStates {
    private PlanStates() {
    }

    /** Ab dieser Datenversion heißen die Felder „id“ und „properties“ statt „Name“ und „Properties“. */
    private static final int RENAMED = 5006;

    /** Ein Eintrag einer Palette: Name und Eigenschaften, noch nicht nachgeschlagen. */
    record Raw(String name, Map<String, String> properties) {
        static Raw parse(String text) {
            int open = text.indexOf('[');
            Map<String, String> p = new TreeMap<>();
            if (open >= 0 && text.endsWith("]")) {
                for (String part : text.substring(open + 1, text.length() - 1).split(",")) {
                    int eq = part.indexOf('=');
                    if (eq > 0) p.put(part.substring(0, eq).trim(), part.substring(eq + 1).trim());
                }
            }
            return new Raw(open < 0 ? text : text.substring(0, open), p);
        }

        /** Aus einer Palette von Minecraft; neuere Versionen schreiben „id“ statt „Name“. */
        static Raw read(Dynamic<?> d) {
            String name = d.get("Name").asString("");
            if (name.isEmpty()) name = d.get("id").asString("");
            Map<String, String> p = new TreeMap<>();
            for (String key : new String[]{"Properties", "properties"}) p.putAll(d.get(key).asMap(k -> k.asString(""), v -> v.asString("")));
            return new Raw(name, p);
        }

        /** Rechnet Namen und Eigenschaften einer älteren Version um. */
        Raw update(int from, int to) {
            if (from <= 0 || from >= to) return this;
            boolean fresh = from >= RENAMED;
            CompoundTag props = new CompoundTag(), tag = new CompoundTag();
            properties.forEach(props::putString);
            tag.putString(fresh ? "id" : "Name", name);
            if (!properties.isEmpty()) tag.put(fresh ? "properties" : "Properties", props);
            Raw r = read(DataFixers.getDataFixer().update(References.BLOCK_STATE, new Dynamic<Tag>(NbtOps.INSTANCE, tag), from, to));
            return r.name.isEmpty() ? this : r;
        }

        /** Der Blockzustand oder null, wenn es den Block hier nicht gibt. Unbekannte Eigenschaften bleiben auf dem Standard. */
        @Nullable BlockState find() {
            ResourceLocation id = ResourceLocation.tryParse(name);
            if (id == null || !BuiltInRegistries.BLOCK.containsKey(id)) return null;
            BlockState s = BuiltInRegistries.BLOCK.get(id).defaultBlockState();
            for (Map.Entry<String, String> e : properties.entrySet()) {
                Property<?> p = s.getBlock().getStateDefinition().getProperty(e.getKey());
                if (p != null) s = with(s, p, e.getValue());
            }
            return s;
        }
    }

    private static <T extends Comparable<T>> BlockState with(BlockState s, Property<T> p, String value) {
        return p.getValue(value).map(v -> s.setValue(p, v)).orElse(s);
    }

    static String write(BlockState s) {
        StringBuilder b = new StringBuilder(BuiltInRegistries.BLOCK.getKey(s.getBlock()).toString());
        char next = '[';
        for (Property<?> p : s.getProperties()) {
            b.append(next).append(p.getName()).append('=').append(name(s, p));
            next = ',';
        }
        return next == '[' ? b.toString() : b.append(']').toString();
    }

    private static <T extends Comparable<T>> String name(BlockState s, Property<T> p) {
        return p.getName(s.getValue(p));
    }
}
