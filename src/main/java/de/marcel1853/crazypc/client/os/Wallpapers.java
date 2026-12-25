package de.marcel1853.crazypc.client.os;

import com.mojang.blaze3d.platform.NativeImage;
import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.client.Theme;
import de.marcel1853.crazypc.config.OsSettings.Wallpaper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

import java.util.EnumMap;
import java.util.Map;

/** Hintergrundbilder des Schreibtischs: einmal berechnet, danach eine gewöhnliche Textur (kostet beim Zeichnen nichts). */
final class Wallpapers {
    private static final int W = 640, H = 360;
    private static final Map<Wallpaper, ResourceLocation> TEXTURES = new EnumMap<>(Wallpaper.class);

    private Wallpapers() {
    }

    static ResourceLocation get(Wallpaper w) {
        return TEXTURES.computeIfAbsent(w, k -> {
            DynamicTexture t = new DynamicTexture(W, H, false);
            NativeImage img = t.getPixels();
            for (int x = 0; x < W; x++) for (int y = 0; y < H; y++) de.marcel1853.crazypc.port.PortUtilClient.setPixel(img, x, y, color(k, x, y));
            t.upload();
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(CrazyPC.MODID, "wallpaper/" + k.ordinal());
            Minecraft.getInstance().getTextureManager().register(id, t);
            return id;
        });
    }

    private static int color(Wallpaper w, int x, int y) {
        if (y >= hill(x, 2, 300, 10)) return w.near;
        if (y >= hill(x, 1, 262, 14)) return w.middle;
        if (y >= hill(x, 0, 225, 18)) return w.far;
        int dx = x - 537, dy = y - 61;
        if (dx * dx + dy * dy <= 17 * 17) return w.sun;
        return Theme.mix(w.skyTop, w.skyBottom, y / (double) H);
    }

    private static double hill(int x, int k, int base, int height) {
        return base + height * Math.sin(x / (70.0 - k * 9) + k * 2) + height * 0.5 * Math.sin(x / 23.0 + k);
    }
}
