package de.marcel1853.crazypc.plan;

/** Eine Bauplan-Datei geht nicht. Die Nachricht ist ein deutscher Text für {@code tr()}, sie wird dem Spieler gezeigt. */
public class PlanException extends Exception {
    public PlanException(String message) {
        super(message);
    }
}
