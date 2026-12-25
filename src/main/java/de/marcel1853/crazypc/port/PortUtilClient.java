package de.marcel1853.crazypc.port;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.util.FastColor;

/** Kleine Helfer für die Anzeige. */
public final class PortUtilClient {
    private PortUtilClient() {
    }

    /** NativeImage erwartet in 1.21.1 ABGR statt ARGB. */
    public static void setPixel(NativeImage img, int x, int y, int argb) {
        img.setPixelRGBA(x, y, FastColor.ABGR32.fromArgb32(argb));
    }
}
