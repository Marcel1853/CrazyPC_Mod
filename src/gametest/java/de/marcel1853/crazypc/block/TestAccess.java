package de.marcel1853.crazypc.block;

/** Nur für die Spieltests: Zugriff auf interne Werte des Computers. */
public final class TestAccess {
    private TestAccess() {
    }

    public static void setTemperature(ComputerBlockEntity be, double celsius) {
        be.unit().setTemperature(celsius);
    }
}
