package de.marcel1853.crazypc.port;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;

/** Liest gespeicherte Werte eines Blocks; Gegenstück zu {@link ValueOutput}. */
public final class ValueInput {
    private final CompoundTag tag;
    private final HolderLookup.Provider lookup;

    private ValueInput(CompoundTag tag, HolderLookup.Provider lookup) {
        this.tag = tag;
        this.lookup = lookup;
    }

    public static ValueInput of(CompoundTag tag, HolderLookup.Provider lookup) {
        return new ValueInput(tag, lookup);
    }

    public CompoundTag tag() {
        return tag;
    }

    public HolderLookup.Provider lookup() {
        return lookup;
    }

    private boolean number(String key) {
        return tag.contains(key, Tag.TAG_ANY_NUMERIC);
    }

    public int getIntOr(String key, int other) {
        return number(key) ? tag.getInt(key) : other;
    }

    public Optional<Integer> getInt(String key) {
        return number(key) ? Optional.of(tag.getInt(key)) : Optional.empty();
    }

    public long getLongOr(String key, long other) {
        return number(key) ? tag.getLong(key) : other;
    }

    public Optional<Long> getLong(String key) {
        return number(key) ? Optional.of(tag.getLong(key)) : Optional.empty();
    }

    public double getDoubleOr(String key, double other) {
        return number(key) ? tag.getDouble(key) : other;
    }

    public boolean getBooleanOr(String key, boolean other) {
        return number(key) ? tag.getBoolean(key) : other;
    }

    public String getStringOr(String key, String other) {
        return getString(key).orElse(other);
    }

    public Optional<String> getString(String key) {
        return tag.contains(key, Tag.TAG_STRING) ? Optional.of(tag.getString(key)) : Optional.empty();
    }

    public Optional<int[]> getIntArray(String key) {
        return tag.contains(key, Tag.TAG_INT_ARRAY) ? Optional.of(tag.getIntArray(key)) : Optional.empty();
    }

    public <T> Optional<T> read(String key, Codec<T> codec) {
        Tag t = tag.get(key);
        return t == null ? Optional.empty() : codec.parse(lookup.createSerializationContext(NbtOps.INSTANCE), t).result();
    }

    public Optional<ValueInput> child(String key) {
        return tag.contains(key, Tag.TAG_COMPOUND) ? Optional.of(new ValueInput(tag.getCompound(key), lookup)) : Optional.empty();
    }

    public ValueInput childOrEmpty(String key) {
        return new ValueInput(tag.getCompound(key), lookup);
    }

    public List<ValueInput> childrenListOrEmpty(String key) {
        List<ValueInput> out = new ArrayList<>();
        ListTag l = tag.getList(key, Tag.TAG_COMPOUND);
        for (int i = 0; i < l.size(); i++) out.add(new ValueInput(l.getCompound(i), lookup));
        return out;
    }

    public <T> List<T> listOrEmpty(String key, Codec<T> codec) {
        List<T> out = new ArrayList<>();
        if (tag.get(key) instanceof ListTag l) {
            for (Tag t : l) codec.parse(lookup.createSerializationContext(NbtOps.INSTANCE), t).ifSuccess(out::add);
        }
        return out;
    }
}
