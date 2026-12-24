package de.marcel1853.crazypc.conduit;

/** Ein Block oder Gerät, das Strom verbraucht und im Verbrauch des Netzwerks auftaucht ({@link PowerReport}). */
public interface PowerUser {
    /** Läuft es gerade? */
    boolean powerOn();

    /** Verbrauch in FE/t, solange es läuft. */
    double powerUse();
}
