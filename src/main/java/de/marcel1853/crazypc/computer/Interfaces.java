package de.marcel1853.crazypc.computer;

import de.marcel1853.crazypc.config.OsSettings.Style;

import java.util.ArrayList;
import java.util.List;

/** Installierte Oberflächen und Apps eines Computers als Bitmaske. „Klassisch“ ist immer dabei und hat kein eigenes Bit. */
public final class Interfaces {
    private Interfaces() {
    }

    public static final int HOME = 1, DESK = 2, COMMAND = 4, ALL = HOME | DESK | COMMAND;
    /** Die App „Baupläne“. Sie zählt nicht zu {@link #ALL}: Auch Computer von früher brauchen dafür den Stick. */
    public static final int PLANS = 8, EVERYTHING = ALL | PLANS;

    public static int bit(Style s) {
        return switch (s) {
            case KLASSISCH -> 0;
            case STARTSEITE -> HOME;
            case SCHREIBTISCH -> DESK;
            case KOMMANDOZENTRALE -> COMMAND;
        };
    }

    public static boolean has(int mask, Style s) {
        return (mask & bit(s)) == bit(s);
    }

    /** Die gewünschte Oberfläche oder, wenn sie hier fehlt, die höchste installierte. */
    public static Style best(int mask, Style wanted) {
        if (has(mask, wanted)) return wanted;
        return (mask & COMMAND) != 0 ? Style.KOMMANDOZENTRALE : (mask & DESK) != 0 ? Style.SCHREIBTISCH
                : (mask & HOME) != 0 ? Style.STARTSEITE : Style.KLASSISCH;
    }

    /** Alle Oberflächen einer Maske in der Reihenfolge der Stufen (ohne „Klassisch“). */
    public static List<Style> list(int mask) {
        List<Style> out = new ArrayList<>();
        for (Style s : new Style[]{Style.STARTSEITE, Style.SCHREIBTISCH, Style.KOMMANDOZENTRALE}) if (has(mask, s)) out.add(s);
        return out;
    }
}
