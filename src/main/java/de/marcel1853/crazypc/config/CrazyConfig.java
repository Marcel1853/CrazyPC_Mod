package de.marcel1853.crazypc.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Einstellungen (Datei: config/crazypc-synced.toml, pro Welt überschreibbar in syncedconfig/). */
public final class CrazyConfig {
    private CrazyConfig() {
    }

    public static final ModConfigSpec SPEC;
    private static final ModConfigSpec.BooleanValue HEAT;
    private static final ModConfigSpec.BooleanValue ENERGY;
    private static final ModConfigSpec.BooleanValue PART_DAMAGE;
    private static final ModConfigSpec.BooleanValue ENET_CHUNKS;
    private static final ModConfigSpec.IntValue ENET_CHUNK_LIMIT;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.comment("CrazyPC-Einstellungen / CrazyPC settings").push("computer");
        HEAT = b.comment("Computer werden bei Last warm und brauchen Kühlung.", "Computers heat up under load and need cooling.").define("heatEnabled", true);
        PART_DAMAGE = b.comment("Bei Überhitzung gehen Teile kaputt (nur wenn heatEnabled = true).", "Parts break when overheated (only if heatEnabled = true).").define("partDamage", true);
        ENERGY = b.comment("Computer brauchen Energie (FE/RF).", "Computers need energy (FE/RF).").define("energyEnabled", true);
        b.pop();
        b.comment("Ender-Netz (Funk) / Ender net (radio)").push("enet");
        ENET_CHUNKS = b.comment("Sendemast und Ender-Sender halten ihren Chunk geladen, solange sie Strom haben.", "Radio masts and ender transmitters keep their chunk loaded while powered.")
                .define("chunkLoading", true);
        ENET_CHUNK_LIMIT = b.comment("Höchstens so viele Funkgeräte pro Spieler halten ihren Chunk geladen.", "At most this many radio devices per player keep their chunk loaded.")
                .defineInRange("chunkLimit", 4, 0, 1000);
        b.pop();
        SPEC = b.build();
    }

    private static boolean get(ModConfigSpec.BooleanValue v, boolean def) {
        try {
            return SPEC.isLoaded() ? v.get() : def;
        } catch (IllegalStateException e) {
            return def;
        }
    }

    public static boolean heatEnabled() {
        return get(HEAT, true);
    }

    public static boolean partDamage() {
        return get(PART_DAMAGE, true);
    }

    public static boolean energyEnabled() {
        return get(ENERGY, true);
    }

    public static boolean enetChunkLoading() {
        return get(ENET_CHUNKS, true);
    }

    public static int enetChunkLimit() {
        try {
            return SPEC.isLoaded() ? ENET_CHUNK_LIMIT.get() : 4;
        } catch (IllegalStateException e) {
            return 4;
        }
    }
}
