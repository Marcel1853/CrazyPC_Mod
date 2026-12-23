package de.marcel1853.crazypc.enet;

/**
 * Die vier Funkgeräte des Ender-Netzes. Die Reichweite zählt beim Sender: Ein Gerät erreicht alle anderen Geräte
 * in dieser Entfernung. Geräte mit {@link #relay} leiten Nachrichten von selbst weiter.
 */
public enum RadioKind {
    /** Kleines Funkmodul: nur Senden und Empfangen, leitet nichts weiter. */
    MODEM("radio_modem", 64, 5, 4_096, false, false),
    /** Funkantenne mit Yagi: größere Reichweite und Relais. */
    ANTENNA("radio_antenna", 256, 20, 16_384, true, false),
    /** Sendemast (Sockel): Reichweite wächst mit jedem Gitterteil, hält seinen Chunk geladen. */
    MAST("radio_mast", 384, 40, 32_768, true, true),
    /** Ender-Sender: erreicht alle Ender-Sender (auch in anderen Dimensionen), vor Ort 128 Blöcke. */
    ENDER("ender_transmitter", 128, 200, 65_536, true, true);

    /** Zusätzliche Reichweite und Strom je Gitterteil des Sendemasts. */
    public static final int MAST_RANGE_PER_SEGMENT = 128, MAST_DRAIN_PER_SEGMENT = 10, MAST_MAX_SEGMENTS = 16;
    /** Zusätzlicher Strom, solange ein Gerät seinen Chunk geladen hält. */
    public static final int CHUNK_DRAIN = 25;
    /** Senden auf einer Frequenz (Musik, Daten) kostet zusätzlich 1 FE/t je so viele Blöcke Reichweite. */
    public static final int AIR_BLOCKS_PER_FE = 16;

    public final String type;
    public final int range, drain;
    /** Bytes pro Sekunde für die Lua-API broadcast. */
    public final int bandwidth;
    public final boolean relay, chunkLoader;

    RadioKind(String type, int range, int drain, int bandwidth, boolean relay, boolean chunkLoader) {
        this.type = type;
        this.range = range;
        this.drain = drain;
        this.bandwidth = bandwidth;
        this.relay = relay;
        this.chunkLoader = chunkLoader;
    }

    /** Puffer: reicht für 20 Sekunden Betrieb. */
    public int capacity() {
        return Math.max(2_000, (drain + MAST_DRAIN_PER_SEGMENT * (this == MAST ? MAST_MAX_SEGMENTS : 0) + CHUNK_DRAIN) * 400);
    }

    public static int mastRange(int segments) {
        return MAST.range + MAST_RANGE_PER_SEGMENT * segments;
    }
}
