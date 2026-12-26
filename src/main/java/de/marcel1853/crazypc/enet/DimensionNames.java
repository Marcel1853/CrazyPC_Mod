package de.marcel1853.crazypc.enet;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.Locale;

/** Lesbare Namen für Welten, auch für solche aus anderen Mods. */
public final class DimensionNames {
    private DimensionNames() {
    }

    public static ResourceKey<Level> key(String id) {
        return ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(id));
    }

    /** Übersetzung {@code dimension.<mod>.<name>}, sonst der Name aus der Kennung: „twilight_forest“ → „Twilight Forest“. */
    public static Component name(ResourceKey<Level> dim) {
        if (dim == Level.OVERWORLD) return Component.translatable("dimension.crazypc.overworld");
        if (dim == Level.NETHER) return Component.translatable("dimension.crazypc.nether");
        if (dim == Level.END) return Component.translatable("dimension.crazypc.end");
        ResourceLocation id = dim.location();
        return Component.translatableWithFallback(id.toLanguageKey("dimension"), pretty(id.getPath()));
    }

    static String pretty(String path) {
        StringBuilder sb = new StringBuilder();
        for (String w : path.substring(path.lastIndexOf('/') + 1).split("[_.-]+")) {
            if (w.isEmpty()) continue;
            if (!sb.isEmpty()) sb.append(' ');
            sb.append(w.substring(0, 1).toUpperCase(Locale.ROOT)).append(w.substring(1));
        }
        return sb.isEmpty() ? path : sb.toString();
    }
}
