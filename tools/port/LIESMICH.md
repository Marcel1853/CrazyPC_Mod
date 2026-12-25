# Fassung für Minecraft 1.21.1

Beide Fassungen (26.3 und 1.21.1) haben immer denselben Stand. Entwickelt wird auf `entwicklung`, danach kommt alles hierher:

1. `git merge entwicklung`
2. `python3 tools/port/umschreiben.py` passt den Java-Code an (beliebig oft ausführbar)
3. `./gradlew build runGameTestServer` baut die Mod und führt alle Spieltests aus
4. `./gradlew runData` prüft alle Modelle ohne Fenster (`ModelCheck`)

- `src/main/resources` bleibt im Format von 26.3. `daten.py` übersetzt es beim Bauen nach `build/generated/port`.
- `src/port/resources` enthält, was nur 1.21.1 braucht (Bilder der Schilder).
- Das Paket `de.marcel1853.crazypc.port` baut Klassen nach, die erst neuere Versionen haben.
- Das Regal aus Gummibaumholz fehlt hier, denn Regale gibt es in 1.21.1 nicht.
- `pruefen.py` sucht fehlende Modelle und Bilder ohne Spiel.
