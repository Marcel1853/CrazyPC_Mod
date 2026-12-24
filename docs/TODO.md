# CrazyPC – To-do-Liste

Nur Offenes. Was fertig ist, steht in [ERLEDIGT.md](ERLEDIGT.md). Ist hier etwas erledigt, wandert es dorthin.

Stand: 24.12.2026. Ziel: programmierbare Computer für Minecraft **26.3** mit **NeoForge 26.3.0.113**,
im Stil von CC:Tweaked und OpenComputers, aber sparsam bei der Leistung.

## Neue Ideen (Marcel, 24.12.)

- [ ] **Redstone-Leitung** wie bei Ender IO: eigene Leitung im Bündel, die ein Redstone-Signal weiterleitet
- [ ] **Oberflächen von CrazyOS freispielen:** Am Anfang gibt es nur „Klassisch“, die anderen stellt man erst her
  - Gedachte Reihenfolge: Klassisch → Startseite → Schreibtisch → Kommandozentrale (darf auch anders sein)
  - Jede Oberfläche steckt auf einem Datenträger, z. B. einem USB-Stick, den man zur nächsten Stufe weiterbaut
  - Man soll sie miteinander kombinieren können, bis man alle zusammen hat
  - Möglich: Jede Oberfläche bringt eigene Funktionen mit, die erst mit ihrem Datenträger freigeschaltet werden
  - Noch zu klären: Gilt das Freischalten je Computer oder je Spieler? Welche Funktionen gehören zu welcher Oberfläche?
    Was passiert mit Computern, die heute schon eine andere Oberfläche zeigen?
- [ ] **Programme aus dem Internet laden** wie bei CC:Tweaked: Code von anderen über Pastebin und GitHub holen
  - Herunterladen (Import) ist das Ziel; Hochladen ist nicht nötig
  - Noch zu klären: nur Pastebin und GitHub erlauben oder jede Adresse; in der Konfiguration abschaltbar; Größe begrenzen,
    keine Zugriffe ins Heimnetz des Servers
- [ ] **Netzwerke absichern:** Die Funkbrücke verbindet heute jeden, der ihren vierstelligen Code kennt oder errät
  - Weg 1: Neu gesetzt ist sie öffentlich, Rechtsklick mit z. B. einem Diamanten macht sie privat
  - Weg 2: eigener **Sicherheitsblock**, der das ganze Netz regelt: Spieler hinzufügen, sperren und wieder hinauswerfen
  - Beides lässt sich verbinden (Diamant = nur Besitzer, Sicherheitsblock = Liste mit Rechten)
  - Noch zu klären: Schützt der Block nur Funkverbindungen oder auch Kabel, Computer und Fenster im Netz? Was gilt, wenn
    jemand den Block abbaut, ihm der Strom fehlt oder zwei davon in einem Netz stehen?
- [ ] **Eigene Maschinen und Erze** (Erze werden in der Welt erzeugt) – Grundlage für die Rezepte unten

## Rezepte (Marcels Ideen, erst nach den Maschinen und Erzen)

- [ ] Wandmonitor und Erweiterter Wandmonitor
- [ ] Musik-Radio, Soundkarten I–III
- [ ] Switch, Router, Funkbrücke, Netzwerkspeicher
- [ ] Server-Konsole und Holo-Steuertisch
- [ ] Adapter
- [ ] Schraubenschlüssel, Itemleitung, Leitungs-Upgrades I–III, Farbadapter
- [ ] Kohlegenerator (Rezept vorläufig)

## Im Spiel ansehen

- [ ] Marcels Urteil: neue Leitungen, Leitungs-Items, Itemleitung, Schraubenschlüssel und Anschlussfenster
- [ ] Marcels Urteil: Farbadapter, Switch und Router mit Strom, neue Namen, englische Fassung (von Claude am 24.12. angesehen)
- [ ] Radio: Einstieg mitten im Lied; eigene Lieder über Simple Voice Chat
- [ ] Übriges gründlich durchgehen

## Zu mehreren testen

- [ ] Zu zweit auf dem Testserver
- [ ] Monitore, Touch, Musik, Funk und Blueprint-Programme müssen bei allen gleich ankommen, auch bei Spielern, die später
      dazukommen; mit und ohne Simple Voice Chat
- [ ] Mit einer echten fremden Mod ausprobieren (Blöcke auslesen, Itemleitung)

## Bekannte Grenzen und offene Fragen

- [ ] Funkbrücke und Netzwerkspeicher laufen noch ohne Strom – sollen sie welchen brauchen?
- [ ] Schallplatte im Empfangsmodus startet beim Mitspieler von vorn (Vanilla-Platten kennen keinen Einstiegspunkt)
- [ ] Ohne Voice-Chat hört ein Spieler höchstens die 4 nächsten Boxen + 2 Subwoofer (Minecraft: 8 Ströme)
- [ ] Mouckivile Voice ersetzt Simple Voice Chat – nicht beide gleichzeitig aktivieren

## Später

- [ ] Wiki auf GitHub

## Merken

- Nur EIN Minecraft gleichzeitig auf Marcels PC (RAM)
- Neuer Stand auf Testserver, Prism-Instanz und `.mrpack` immer zusammen
