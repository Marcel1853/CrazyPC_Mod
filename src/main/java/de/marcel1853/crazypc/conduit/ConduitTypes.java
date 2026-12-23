package de.marcel1853.crazypc.conduit;

import net.minecraft.world.item.DyeColor;

/**
 * Leitungsarten im Bündel: 0–15 = Netzwerkkabel in den 16 Farben (gleiche Farbe = gleiches Netz),
 * 16 = Wasserleitung für die Wasserkühlung, 17 = Stromkabel (FE). Ein Bündel speichert sie als Bitmaske.
 */
public final class ConduitTypes {
    private ConduitTypes() {
    }

    public static final int WATER = 16, POWER = 17;
    public static final int COUNT = 18;
    /** Alle Arten als Bitmaske (für das Modell: Arten in Bit 0–17, abgeklemmte Seiten ab Bit 18). */
    public static final int MASK = (1 << COUNT) - 1;
    /** So viele Leitungen passen in einen Block – vier feste Plätze wie bei Ender IO. */
    public static final int MAX_PER_BLOCK = 4;

    public static boolean isNetwork(int type) {
        return type >= 0 && type < 16;
    }

    public static DyeColor dye(int type) {
        return DyeColor.byId(type);
    }

    /** Name im Spiel, z. B. "network_cable_red" oder "water_pipe". */
    public static String itemName(int type) {
        if (type == POWER) return "power_cable";
        return type == WATER ? "water_pipe" : "network_cable_" + dye(type).getSerializedName();
    }

    /** Farbe der Leitung (ARGB) für das Modell. */
    public static int color(int type) {
        if (type == WATER || type == POWER) return 0xFFFFFFFF; // eigene, schon farbige Textur
        return 0xFF000000 | dye(type).getTextureDiffuseColor();
    }

    /** Die vorhandenen Arten in fester Reihenfolge (Wasser, Strom, dann die Farben). */
    public static int[] ordered(int types) {
        int[] out = new int[Integer.bitCount(types & ((1 << COUNT) - 1))];
        int i = 0;
        if ((types & (1 << WATER)) != 0) out[i++] = WATER;
        if ((types & (1 << POWER)) != 0) out[i++] = POWER;
        for (int t = 0; t < 16; t++) if ((types & (1 << t)) != 0) out[i++] = t;
        return out;
    }
}
