package de.marcel1853.crazypc.client;

import com.mojang.blaze3d.platform.NativeImage;
import de.marcel1853.crazypc.CrazyPC;
import de.marcel1853.crazypc.computer.PixelBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

import java.lang.ref.Reference;
import java.lang.ref.ReferenceQueue;
import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Lädt die Pixelebenen der Bildschirme als Texturen hoch (wie Karten). Neu hochgeladen wird nur,
 * wenn sich die Pixel geändert haben; nicht mehr benutzte Texturen werden wieder freigegeben.
 * Nur im Render-Thread benutzen.
 */
public final class PixelTextures {
    private PixelTextures() {
    }

    private static final class Entry {
        final DynamicTexture texture;
        final ResourceLocation id;
        final int width, height;
        int version = -1;
        boolean color;

        Entry(int width, int height, int n) {
            this.width = width;
            this.height = height;
            this.texture = new DynamicTexture(width, height, true);
            this.id = ResourceLocation.fromNamespaceAndPath(CrazyPC.MODID, "pixels/" + n);
            Minecraft.getInstance().getTextureManager().register(id, texture);
        }
    }

    private static final Map<PixelBuffer, Entry> ENTRIES = new WeakHashMap<>();
    /** Für das Aufräumen: weggeworfene Puffer → Textur freigeben. */
    private static final ReferenceQueue<PixelBuffer> GONE = new ReferenceQueue<>();
    private static final Map<Reference<? extends PixelBuffer>, ResourceLocation> REFS = new HashMap<>();
    private static int counter;

    /** Textur für die Pixelebene (bei Bedarf neu erstellt/hochgeladen). */
    public static ResourceLocation get(PixelBuffer p, boolean color) {
        cleanup();
        int w = p.width(), h = p.height();
        Entry e = ENTRIES.get(p);
        if (e == null || e.width != w || e.height != h) {
            if (e != null) Minecraft.getInstance().getTextureManager().release(e.id);
            e = new Entry(w, h, counter++);
            ENTRIES.put(p, e);
            REFS.put(new WeakReference<>(p, GONE), e.id);
        }
        int version = p.version();
        if (e.version != version || e.color != color) {
            NativeImage img = e.texture.getPixels();
            if (img != null) {
                int[] row = new int[w], rows = p.pollRows();
                boolean all = e.version == -1 || e.color != color;   // sonst nur die neuen Zeilen umrechnen
                for (int y = all ? 0 : rows[0]; y < (all ? h : rows[1]); y++) {
                    p.argbRow(y, row, color);
                    for (int x = 0; x < w; x++) de.marcel1853.crazypc.port.PortUtilClient.setPixel(img, x, y, row[x]);
                }
                e.texture.upload();
            }
            e.version = version;
            e.color = color;
        }
        return e.id;
    }

    private static void cleanup() {
        Reference<? extends PixelBuffer> r;
        while ((r = GONE.poll()) != null) {
            ResourceLocation id = REFS.remove(r);
            if (id != null) Minecraft.getInstance().getTextureManager().release(id);
        }
    }
}
