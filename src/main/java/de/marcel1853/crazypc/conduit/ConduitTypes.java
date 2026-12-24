package de.marcel1853.crazypc.conduit;

import net.minecraft.world.item.DyeColor;

/**
 * Leitungsarten im Bündel: 0–15 = Netzwerkkabel in den 16 Farben (gleiche Farbe = gleiches Netz),
 * 16 = Wasserleitung für die Wasserkühlung, 17 = Stromkabel (FE), 18 = Item-Pipe, 19 = Redstone. Ein Bündel speichert sie als Bitmaske.
 */
public final class ConduitTypes {
    private ConduitTypes() {
    }

    public static final int WATER = 16, POWER = 17, ITEMS = 18, REDSTONE = 19;
    public static final int COUNT = 20;
    /** Alle Arten als Bitmaske. */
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
        if (type == ITEMS) return "item_pipe";
        if (type == REDSTONE) return "redstone_conduit";
        return type == WATER ? "water_pipe" : "network_cable_" + dye(type).getSerializedName();
    }

    /** Die vorhandenen Arten in fester Reihenfolge (Wasser, Redstone, Strom, Items, dann die Farben). */
    public static int[] ordered(int types) {
        int[] out = new int[Integer.bitCount(types & ((1 << COUNT) - 1))];
        int i = 0;
        if ((types & (1 << WATER)) != 0) out[i++] = WATER;
        if ((types & (1 << REDSTONE)) != 0) out[i++] = REDSTONE;
        if ((types & (1 << POWER)) != 0) out[i++] = POWER;
        if ((types & (1 << ITEMS)) != 0) out[i++] = ITEMS;
        for (int t = 0; t < 16; t++) if ((types & (1 << t)) != 0) out[i++] = t;
        return out;
    }

    /** Farbe eines Netzwerkkabels (ARGB) für Fenster. */
    public static int color(int type) {
        return 0xFF000000 | dye(type).getTextureDiffuseColor();
    }
}
