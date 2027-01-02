# CrazyPC – To-do-Liste

Nur, was Claude noch bauen oder prüfen soll. Was Marcel testet, steht in [TESTEN.md](TESTEN.md), große Vorhaben in [IDEEN.md](IDEEN.md),
Fertiges in [ERLEDIGT.md](ERLEDIGT.md).

Stand: 1.1.2027, Version 0.2.0. Minecraft **26.3** (NeoForge 26.3.0.113) und **1.21.1** (NeoForge ab 21.1.80), beide immer auf gleichem Stand.

## Baupläne: Roboter bauen Bauwerke auf (Idee von Marcel, 31.12.2026)

Name auf Englisch „Building plan“, denn „Blueprint“ heißt in der Mod schon das Programmieren mit Bausteinen.

- [x] **1. Kern** (Paket `plan/`): `.litematic`, `.schem` und `.nbt` lesen, Materialliste, Ablage im Weltordner. Keine Kisteninhalte, keine Tiere, Höchstgröße
- [x] **2. Drucken:** Am Computer ein Bauwerk vom eigenen PC auswählen und mit dem Drucker ausdrucken. Jeder Bauplan gilt für genau dieses eine Bauwerk. Die App muss man erst freischalten: App-Stick aus dem Montageautomaten, Rechtsklick auf den Computer. Jeder Druck braucht ein Blatt Blaupausenpapier und Tinte aus allen 15 Farbtanks
- [x] **3. Hologramm:** Bauplan in der Hand zeigt das Bauwerk durchsichtig, verschieben, drehen, festsetzen. Fenster mit Materialliste: gebraucht, da, fehlt
- [x] **4. Abspeichern:** eigenes Bauwerk in der Welt über zwei Ecken aufnehmen: Rechtsklick mit Blaupausenpapier, die Datei landet im Bauplan-Ordner
- [x] **5. Roboter:** Den festgesetzten Bauplan in den Roboter stecken: Platz und Drehung stehen auf dem Blatt, daher weiß er, was wohin gehört. Was er damit macht, sagt man ihm per Code (Lua, auch als Blueprint-Baustein). Dazu ein fertiges Programm, absichtlich einfach und langsam (ein gutes soll man selbst schreiben): baut von unten nach oben, holt Nachschub aus einer Kiste, lässt fehlende Blöcke aus und meldet sie. Neu gestartet holt es sie nach; kommt es an eine Stelle nicht mehr heran, nennt es den Ort. Verbraucht echte Blöcke und Strom. Lua: Blöcke und fehlende Sachen abfragen, damit man das eigene Lager anbinden kann
- [x] **6. Troll-Baupläne:** Scherz-Bauwerke als Fundstücke in den Truhen von Strukturen, wie die Troll-Programme
- [x] Danach: Wiki, Rezepte, Texte Deutsch und Englisch, Ausstellung, beide Versionen

## Hologramme (Idee von Marcel, 2.1.2027)

Erst dran, wenn das Beispiel „CrazyPC live“ fertig ist. Vorher mit Marcel klären, welche Form es wird.

- [ ] Gerät, das Hologramme in die Luft zeichnet: Hologrammtisch oder Hologramm-Beamer, vielleicht beides
- [ ] Per Programm steuerbar (Lua und Blueprint): Formen, Text, Farben, drehen
- [ ] Danach auch im Beispiel „CrazyPC live“ zeigen

## Wartet auf andere

- [ ] KubeJS für 26.3 testen, sobald es das gibt

## Bekannte Grenzen

- Eine Schallplatte im Empfangsmodus startet beim Mitspieler von vorn, Minecraft kennt dort keinen Einstiegspunkt
- Ohne Voice-Chat hört ein Spieler höchstens die 4 nächsten Boxen und 2 Subwoofer (Minecraft: 8 Ströme)
- Mouckivile Voice ersetzt Simple Voice Chat, nicht beide gleichzeitig aktivieren
- Modrinth geht nicht: verbietet Projekte überwiegend aus KI-Inhalten

## Merken

- Serverwerkzeuge (`tools/server/`) bleiben nur auf Marcels PC, nie auf GitHub
- Nur EIN Minecraft gleichzeitig auf Marcels PC (RAM)
- Neuer Stand auf Testserver, Testprofile und Modpack immer zusammen
