package de.marcel1853.crazypc.port;

import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

import java.io.IOException;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;

/** Liest alle JSON-Dateien eines Ordners aus den Datenpaketen über einen Codec. */
public abstract class SimpleJsonResourceReloadListener<T> extends SimplePreparableReloadListener<Map<ResourceLocation, T>> {
    private final Codec<T> codec;
    private final FileToIdConverter files;

    protected SimpleJsonResourceReloadListener(Codec<T> codec, FileToIdConverter files) {
        this.codec = codec;
        this.files = files;
    }

    @Override
    protected Map<ResourceLocation, T> prepare(ResourceManager manager, ProfilerFiller profiler) {
        Map<ResourceLocation, T> out = new HashMap<>();
        for (Map.Entry<ResourceLocation, Resource> e : files.listMatchingResources(manager).entrySet()) {
            try (Reader r = e.getValue().openAsReader()) {
                codec.parse(JsonOps.INSTANCE, JsonParser.parseReader(r)).ifSuccess(t -> out.put(files.fileToId(e.getKey()), t))
                        .ifError(x -> LogUtils.getLogger().error("{}: {}", e.getKey(), x.message()));
            } catch (IOException | JsonParseException x) {
                LogUtils.getLogger().error("{} ist nicht lesbar", e.getKey(), x);
            }
        }
        return out;
    }
}
