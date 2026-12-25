package de.marcel1853.crazypc.port;

import com.mojang.serialization.Codec;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import org.jspecify.annotations.Nullable;

/** Speichert Werte eines Blocks; bildet die gleichnamige Klasse neuerer Minecraft-Versionen auf {@link CompoundTag} ab. */
public final class ValueOutput {
    private final CompoundTag tag;
    private final HolderLookup.Provider lookup;

    private ValueOutput(CompoundTag tag, HolderLookup.Provider lookup) {
        this.tag = tag;
        this.lookup = lookup;
    }

    public static ValueOutput of(CompoundTag tag, HolderLookup.Provider lookup) {
        return new ValueOutput(tag, lookup);
    }

    public CompoundTag tag() {
        return tag;
    }

    public HolderLookup.Provider lookup() {
        return lookup;
    }

    public void putInt(String key, int v) {
        tag.putInt(key, v);
    }

    public void putLong(String key, long v) {
        tag.putLong(key, v);
    }

    public void putDouble(String key, double v) {
        tag.putDouble(key, v);
    }

    public void putBoolean(String key, boolean v) {
        tag.putBoolean(key, v);
    }

    public void putString(String key, String v) {
        tag.putString(key, v);
    }

    public void putIntArray(String key, int[] v) {
        tag.putIntArray(key, v);
    }

    public <T> void store(String key, Codec<T> codec, T value) {
        codec.encodeStart(lookup.createSerializationContext(NbtOps.INSTANCE), value).ifSuccess(t -> tag.put(key, t));
    }

    public <T> void storeNullable(String key, Codec<T> codec, @Nullable T value) {
        if (value != null) store(key, codec, value);
    }

    public ValueOutput child(String key) {
        CompoundTag t = new CompoundTag();
        tag.put(key, t);
        return new ValueOutput(t, lookup);
    }

    public ValueOutputList childrenList(String key) {
        ListTag l = new ListTag();
        tag.put(key, l);
        return () -> {
            CompoundTag t = new CompoundTag();
            l.add(t);
            return new ValueOutput(t, lookup);
        };
    }

    public <T> TypedOutputList<T> list(String key, Codec<T> codec) {
        ListTag l = new ListTag();
        tag.put(key, l);
        return v -> codec.encodeStart(lookup.createSerializationContext(NbtOps.INSTANCE), v).ifSuccess((Tag t) -> l.add(t));
    }

    public void discard(String key) {
        tag.remove(key);
    }

    public interface ValueOutputList {
        ValueOutput addChild();
    }

    public interface TypedOutputList<T> {
        void add(T value);
    }
}
