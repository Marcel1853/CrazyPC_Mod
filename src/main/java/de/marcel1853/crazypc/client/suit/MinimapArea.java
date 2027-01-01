package de.marcel1853.crazypc.client.suit;

import net.minecraft.client.Minecraft;
import net.neoforged.fml.ModList;
import org.jspecify.annotations.Nullable;

import java.lang.reflect.Method;

/** Platz der Karte von Xaero's Minimap, damit die Anzeige im Visier daneben ausweicht. Ohne die Mod passiert nichts. */
final class MinimapArea {
    private static final int GAP = 6;
    private static boolean off = !ModList.get().isLoaded("xaerominimap");
    private static @Nullable Object module;
    private static Method session, active, posX, posY, width, height;

    private MinimapArea() {
    }

    /** Neue x-Stelle für ein Feld der Größe w × h: unverändert, solange es die Karte nicht berührt, sonst neben ihr. */
    static float beside(float x, float y, float w, float h, int screenW, int screenH) {
        if (off) return x;
        try {
            if (module == null) find();
            Object map = session.invoke(module);
            if (map == null || !(boolean) active.invoke(map)) return x;
            double scale = Minecraft.getInstance().getWindow().getGuiScale();
            int mx = (int) posX.invoke(map, screenW, scale), my = (int) posY.invoke(map, screenH, scale);
            int mw = (int) width.invoke(map, scale), mh = (int) height.invoke(map, scale);
            if (x >= mx + mw || x + w <= mx || y >= my + mh || y + h <= my) return x;
            return mx + mw / 2 < screenW / 2 ? mx + mw + GAP : mx - w - GAP;
        } catch (ReflectiveOperationException | LinkageError e) {
            off = true;   // andere Fassung der Karten-Mod: Anzeige bleibt an ihrem Platz
            return x;
        }
    }

    private static void find() throws ReflectiveOperationException {
        Class<?> type = Class.forName("xaero.hud.module.ModuleSession");
        active = type.getMethod("isActive");
        posX = type.getMethod("getEffectiveX", int.class, double.class);
        posY = type.getMethod("getEffectiveY", int.class, double.class);
        width = type.getMethod("getWidth", double.class);
        height = type.getMethod("getHeight", double.class);
        session = Class.forName("xaero.hud.module.HudModule").getMethod("getCurrentSession");
        module = Class.forName("xaero.hud.minimap.BuiltInHudModules").getField("MINIMAP").get(null);
    }
}
