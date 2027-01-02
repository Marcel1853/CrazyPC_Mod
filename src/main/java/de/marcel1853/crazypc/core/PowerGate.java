package de.marcel1853.crazypc.core;

/**
 * Verhindert, dass ein Gerät bei zu wenig Strom ständig an- und ausgeht: War der Speicher leer, läuft es erst mit Vorrat
 * für {@link #RESERVE} Ticks wieder an (höchstens halb voll).
 */
public final class PowerGate {
    public static final int RESERVE = 100;
    private boolean dry;

    /** Reicht der Strom? have = gespeichert, use = Verbrauch je Tick. */
    public boolean ready(long have, long use, long capacity) {
        if (have < use) dry = true;
        else if (have >= Math.min(capacity / 2, use * RESERVE)) dry = false;
        return !dry;
    }
}
