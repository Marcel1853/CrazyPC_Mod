package de.marcel1853.crazypc.api;

import org.jspecify.annotations.Nullable;

/**
 * Programmiersprache einer anderen Mod, angemeldet mit {@link CrazyPcApi#registerLanguage}. Dateien mit ihrer Endung
 * laufen dann wie Lua-Programme: im Terminal, in der Dateien-App, als Autostart und mit {@code require}.
 */
public interface ProgramLanguage {
    /** Anzeigename, z. B. „Python“. */
    String name();

    /**
     * Führt ein Programm aus und kehrt zurück, wenn es fertig ist. Läuft auf dem Thread des Programms, nicht auf dem
     * Server-Thread: Warten ist erlaubt, Zugriff auf die Welt nicht (dafür {@link ProgramContext#call}).
     * In jeder Schleife {@link ProgramContext#step()} aufrufen, sonst lässt sich das Programm nicht abbrechen.
     * Wer nur nach Lua übersetzt, ruft {@link ProgramContext#runLua}.
     *
     * @return was {@code require} bekommt, sonst null
     * @throws Exception Fehler für den Spieler am besten als {@link LuaApiException} mit Zeilennummer
     */
    @Nullable Object run(ProgramContext program) throws Exception;

    /** Farben im Editor. */
    default CodeStyle style() {
        return CodeStyle.NONE;
    }
}
